targetScope = 'resourceGroup'

@description('Environment name: tst or prd.')
param environmentName string

@description('Azure region of the environment: the region of its database.')
param location string

@description('Login server of the shared container registry: <name>.azurecr.io.')
param registryLoginServer string

@description('Digest of the API image to run, sha256:<64 hex digits>, as CI pushed it.')
@minLength(71)
@maxLength(71)
param appImageDigest string

@description('Digest of the notifier image to run, sha256:<64 hex digits>, as CI pushed it.')
@minLength(71)
@maxLength(71)
param notifierImageDigest string

@description('Host name of the shared PostgreSQL server.')
param postgresHost string

@description('Blob endpoint of the shared documents storage account: https://<name>.blob.core.windows.net/.')
param documentsEndpoint string

@description('Resource id of the identity the application runs with, id-civicgrant-app-<env>.')
param appIdentityId string

@description('Client id of that identity: how the app names it when it asks Entra for tokens.')
param appIdentityClientId string

@description('Object id of that identity: who receives the telemetry role.')
param appIdentityPrincipalId string

@description('Resource id of the identity the notifier runs with, id-civicgrant-notifier-<env>.')
param notifierIdentityId string

@description('Client id of the notifier\'s identity.')
param notifierIdentityClientId string

@description('Object id of the notifier\'s identity: who receives the telemetry role.')
param notifierIdentityPrincipalId string

@description('Resource id of the shared Service Bus namespace, which holds the environment\'s notification queue.')
param serviceBusNamespaceId string

@description('Endpoint of the environment\'s Communication Services resource: https://<name>.<region>.communication.azure.com.')
param emailEndpoint string

@description('Address the notifier sends from: DoNotReply@<the Azure-managed domain>.')
param emailSenderAddress string

@description('Load the demo data after the schema migrations. Never in production.')
param loadDemoData bool

@description('Resource id of the shared action group the alert rules notify, ag-civicgrant-shared.')
param alertActionGroupId string

// Exactly 36 characters: an empty client id would leave the token audience unchecked.
@description('Client id of the environment\'s API registration (infra/entra.bicep): the audience every access token must carry.')
@minLength(36)
@maxLength(36)
param apiClientId string

var tags = {
  project: 'civicgrant'
  environment: environmentName
  managedBy: 'bicep'
}

var databaseName = 'civicgrant_${environmentName}'

var documentsContainer = 'documents-${environmentName}'

var databaseRole = last(split(appIdentityId, '/'))

var tokenIssuer = '${environment().authentication.loginEndpoint}${tenant().tenantId}/v2.0'

// Must match the registration in modules/entra/api-registration.bicep.
var apiScope = 'api://${tenant().tenantId}/civicgrant-api-${environmentName}/access_as_user'

var frontendUrl = 'https://${frontend.properties.defaultHostname}'

var serviceBusNamespace = last(split(serviceBusNamespaceId, '/'))

var serviceBusHost = '${serviceBusNamespace}.servicebus.windows.net'

var notificationQueue = 'applicant-notifications-${environmentName}'

var jdbcOptions = [
  'sslmode=verify-full'

  // The driver's default looks for a root.crt the image doesn't have.
  'sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory'
  'authenticationPluginClassName=com.azure.identity.extensions.jdbc.postgresql.AzurePostgresqlAuthenticationPlugin'
  'azure.managedIdentityEnabled=true'
  'azure.clientId=${appIdentityClientId}'
]

var appSettings = [
  {
    name: 'SPRING_DATASOURCE_URL'
    value: 'jdbc:postgresql://${postgresHost}/${databaseName}?${join(jdbcOptions, '&')}'
  }
  {
    name: 'SPRING_DATASOURCE_USERNAME'
    value: databaseRole
  }
  {
    // The server allows 35 connections for all environments together.
    name: 'SPRING_DATASOURCE_HIKARI_MAXIMUMPOOLSIZE'
    value: '5'
  }
  {
    name: 'SPRING_FLYWAY_LOCATIONS'
    value: loadDemoData ? 'classpath:db/migration,classpath:db/seed' : 'classpath:db/migration'
  }
  {
    name: 'JAVA_TOOL_OPTIONS'
    value: '-javaagent:/application/applicationinsights-agent.jar'
  }
  {
    // Not a secret: Application Insights only accepts Entra-authenticated telemetry.
    name: 'APPLICATIONINSIGHTS_CONNECTION_STRING'
    value: monitoring.outputs.connectionString
  }
  {
    name: 'APPLICATIONINSIGHTS_AUTHENTICATION_STRING'
    value: 'Authorization=AAD;ClientId=${appIdentityClientId}'
  }
  {
    name: 'APPLICATIONINSIGHTS_ROLE_NAME'
    value: 'civicgrant-api'
  }
  {
    // JSON logs on Azure only, so they stay plain text locally and in tests.
    name: 'LOGGING_STRUCTURED_FORMAT_CONSOLE'
    value: 'ecs'
  }
  {
    name: 'SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUERURI'
    value: tokenIssuer
  }
  {
    name: 'SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_AUDIENCES'
    value: apiClientId
  }
  {
    name: 'CIVICGRANT_API_SCOPE'
    value: apiScope
  }
  {
    name: 'CIVICGRANT_CORS_ALLOWEDORIGINS'
    value: frontendUrl
  }
  {
    name: 'CIVICGRANT_DOCUMENTS_ENDPOINT'
    value: documentsEndpoint
  }
  {
    name: 'CIVICGRANT_DOCUMENTS_CONTAINER'
    value: documentsContainer
  }
  {
    name: 'CIVICGRANT_DOCUMENTS_CLIENTID'
    value: appIdentityClientId
  }
  {
    name: 'CIVICGRANT_NOTIFICATIONS_NAMESPACE'
    value: serviceBusHost
  }
  {
    name: 'CIVICGRANT_NOTIFICATIONS_QUEUE'
    value: notificationQueue
  }
  {
    name: 'CIVICGRANT_NOTIFICATIONS_CLIENTID'
    value: appIdentityClientId
  }
]

var notifierSettings = [
  {
    name: 'CIVICGRANT_NOTIFIER_FRONTENDURL'
    value: frontendUrl
  }
  {
    name: 'CIVICGRANT_NOTIFIER_IDENTITY_CLIENTID'
    value: notifierIdentityClientId
  }
  {
    name: 'CIVICGRANT_NOTIFIER_SERVICEBUS_NAMESPACE'
    value: serviceBusHost
  }
  {
    name: 'CIVICGRANT_NOTIFIER_SERVICEBUS_QUEUE'
    value: notificationQueue
  }
  {
    name: 'CIVICGRANT_NOTIFIER_EMAIL_ENDPOINT'
    value: emailEndpoint
  }
  {
    name: 'CIVICGRANT_NOTIFIER_EMAIL_SENDERADDRESS'
    value: emailSenderAddress
  }
  {
    name: 'JAVA_TOOL_OPTIONS'
    value: '-javaagent:/application/applicationinsights-agent.jar'
  }
  {
    name: 'APPLICATIONINSIGHTS_CONNECTION_STRING'
    value: monitoring.outputs.connectionString
  }
  {
    name: 'APPLICATIONINSIGHTS_AUTHENTICATION_STRING'
    value: 'Authorization=AAD;ClientId=${notifierIdentityClientId}'
  }
  {
    name: 'APPLICATIONINSIGHTS_ROLE_NAME'
    value: 'civicgrant-notifier'
  }
  {
    name: 'LOGGING_STRUCTURED_FORMAT_CONSOLE'
    value: 'ecs'
  }
]

resource frontend 'Microsoft.Web/staticSites@2025-03-01' existing = {
  name: 'stapp-civicgrant-${environmentName}'
}

module monitoring 'modules/environment/monitoring.bicep' = {
  params: {
    workspaceName: 'log-civicgrant-${environmentName}'
    applicationInsightsName: 'appi-civicgrant-${environmentName}'
    location: location
    tags: tags
    publishers: [
      {
        identityId: appIdentityId
        principalId: appIdentityPrincipalId
      }
      {
        identityId: notifierIdentityId
        principalId: notifierIdentityPrincipalId
      }
    ]
  }
}

module containerAppEnvironment 'modules/environment/container-app-environment.bicep' = {
  params: {
    name: 'cae-civicgrant-${environmentName}'
    location: location
    tags: tags
    workspaceId: monitoring.outputs.workspaceId
  }
}

module containerApp 'modules/environment/container-app.bicep' = {
  params: {
    name: 'ca-civicgrant-${environmentName}'
    location: location
    tags: tags
    environmentId: containerAppEnvironment.outputs.id
    containerName: 'civicgrant'
    image: '${registryLoginServer}/civicgrant@${appImageDigest}'
    registryLoginServer: registryLoginServer
    identityId: appIdentityId
    environmentVariables: appSettings
    scaleRules: [
      {
        name: 'http-requests'
        http: {
          metadata: {
            concurrentRequests: '10'
          }
        }
      }
    ]
  }
}

module notifierApp 'modules/environment/container-app.bicep' = {
  params: {
    name: 'ca-civicgrant-notifier-${environmentName}'
    location: location
    tags: tags
    environmentId: containerAppEnvironment.outputs.id
    containerName: 'notifier'
    image: '${registryLoginServer}/civicgrant-notifier@${notifierImageDigest}'
    registryLoginServer: registryLoginServer
    identityId: notifierIdentityId
    externalIngress: false
    environmentVariables: notifierSettings
    scaleRules: [
      {
        name: 'notification-queue'
        custom: {
          type: 'azure-servicebus'
          // KEDA takes the namespace's bare name here, not its host name.
          metadata: {
            namespace: serviceBusNamespace
            queueName: notificationQueue
            messageCount: '1'
          }
          identity: notifierIdentityId
        }
      }
    ]
  }
}

module alerts 'modules/environment/alerts.bicep' = {
  params: {
    environmentName: environmentName
    tags: tags
    applicationInsightsId: monitoring.outputs.applicationInsightsId
    actionGroupId: alertActionGroupId
    serviceBusNamespaceId: serviceBusNamespaceId
    notificationQueue: notificationQueue
  }
}

module workbook 'modules/environment/workbook.bicep' = {
  params: {
    environmentName: environmentName
    location: location
    tags: tags
    workspaceId: monitoring.outputs.workspaceId
  }
}

output appName string = containerApp.outputs.name
output appUrl string = 'https://${containerApp.outputs.fqdn}'
