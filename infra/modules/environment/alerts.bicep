@description('Environment name: tst or prd. Part of the rule names.')
param environmentName string

@description('Tags applied to the alert rules.')
param tags object

@description('Resource id of the environment\'s Application Insights: what the rules watch.')
param applicationInsightsId string

@description('Resource id of the shared action group the rules notify.')
param actionGroupId string

@description('Resource id of the shared Service Bus namespace.')
param serviceBusNamespaceId string

@description('The environment\'s notification queue, whose dead letters the rule watches.')
param notificationQueue string

// 5xx only: the agent counts every 4xx as failed, and those are refusals by design.
resource serverErrorsAlert 'Microsoft.Insights/metricAlerts@2026-01-01' = {
  name: 'alert-civicgrant-${environmentName}-server-errors'
  location: 'global'
  tags: tags
  properties: {
    description: 'The app answered at least one request with 500 or 503 in the last 15 minutes.'
    severity: 1
    enabled: true
    scopes: [
      applicationInsightsId
    ]

    evaluationFrequency: 'PT5M'
    windowSize: 'PT15M'
    autoMitigate: true

    criteria: {
      'odata.type': 'Microsoft.Azure.Monitor.SingleResourceMultipleMetricCriteria'
      allOf: [
        {
          criterionType: 'StaticThresholdCriterion'
          name: 'server-errors'
          metricNamespace: 'microsoft.insights/components'
          metricName: 'requests/count'
          timeAggregation: 'Count'
          operator: 'GreaterThan'
          threshold: 0

          // 502 and 504 come from the ingress, never the app. Each code is a billed time series.
          dimensions: [
            {
              name: 'request/resultCode'
              operator: 'Include'
              values: [
                '500'
                '503'
              ]
            }
          ]
        }
      ]
    }

    actions: [
      {
        actionGroupId: actionGroupId
      }
    ]
  }
}

resource deadLettersAlert 'Microsoft.Insights/metricAlerts@2026-01-01' = {
  name: 'alert-civicgrant-${environmentName}-dead-letters'
  location: 'global'
  tags: tags
  properties: {
    description: 'A notification e-mail could not be sent and waits in the dead-letter queue. Resolves once that queue is empty.'
    severity: 2
    enabled: true
    scopes: [
      serviceBusNamespaceId
    ]

    evaluationFrequency: 'PT5M'
    windowSize: 'PT5M'
    autoMitigate: true

    criteria: {
      'odata.type': 'Microsoft.Azure.Monitor.SingleResourceMultipleMetricCriteria'
      allOf: [
        {
          criterionType: 'StaticThresholdCriterion'
          name: 'dead-letters'
          metricNamespace: 'Microsoft.ServiceBus/namespaces'
          metricName: 'DeadletteredMessages'
          timeAggregation: 'Maximum'
          operator: 'GreaterThan'
          threshold: 0

          // The namespace holds every environment's queue.
          dimensions: [
            {
              name: 'EntityName'
              operator: 'Include'
              values: [
                notificationQueue
              ]
            }
          ]
        }
      ]
    }

    actions: [
      {
        actionGroupId: actionGroupId
      }
    ]
  }
}

resource waitingNotificationsAlert 'Microsoft.Insights/metricAlerts@2026-01-01' = {
  name: 'alert-civicgrant-${environmentName}-waiting-notifications'
  location: 'global'
  tags: tags
  properties: {
    description: 'A notification has waited more than 3 minutes to reach Service Bus, although the API retries every minute.'
    severity: 2
    enabled: true
    scopes: [
      applicationInsightsId
    ]

    evaluationFrequency: 'PT1M'
    windowSize: 'PT5M'
    autoMitigate: true

    criteria: {
      'odata.type': 'Microsoft.Azure.Monitor.SingleResourceMultipleMetricCriteria'
      allOf: [
        {
          criterionType: 'StaticThresholdCriterion'
          name: 'waiting-notifications'
          metricNamespace: 'Azure.ApplicationInsights'

          // OutboxMetrics' gauge, in seconds. Azure Monitor turns the dots into underscores.
          metricName: 'civicgrant_notifications_waiting'

          // Minimum: after a cold start the first reading can be high, until the first retry.
          timeAggregation: 'Minimum'
          operator: 'GreaterThan'

          // Under the five minutes a replica outlives its last request: without one nothing is measured.
          threshold: 180

          // Azure forgets a metric that no replica sends for a few days, and then refuses the rule.
          skipMetricValidation: true
        }
      ]
    }

    actions: [
      {
        actionGroupId: actionGroupId
      }
    ]
  }
}
