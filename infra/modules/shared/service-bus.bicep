@description('Globally unique namespace name.')
param name string

@description('Azure region of the namespace: next to the apps.')
param location string

@description('Tags applied to the namespace.')
param tags object

@description('One entry per queue: name; the resource id and object id of the identity that sends to it (senderIdentityId, senderPrincipalId), of the one that receives from it (receiverIdentityId, receiverPrincipalId), and of the deploy identity that creates its alert (deployIdentityId, deployPrincipalId).')
param queues array

@description('Deliveries of a message before Service Bus moves it to the dead-letter queue.')
param maxDeliveryCount int = 10

var dataSenderRoleId = '69a216fc-b8fb-44d8-bc22-1f3c2cd27a39'
var dataOwnerRoleId = '090c5cfd-751d-490a-894a-3ce6f1109419'
var readerRoleId = 'acdd72a7-3385-48ef-bd42-f606fba81ae7'

resource namespace 'Microsoft.ServiceBus/namespaces@2026-01-01' = {
  name: name
  location: location
  tags: tags
  sku: {
    name: 'Basic'
    tier: 'Basic'
  }
  properties: {
    disableLocalAuth: true
    minimumTlsVersion: '1.2'
    publicNetworkAccess: 'Enabled'
  }
}

resource queueResources 'Microsoft.ServiceBus/namespaces/queues@2026-01-01' = [
  for queue in queues: {
    parent: namespace
    name: queue.name
    properties: {
      lockDuration: 'PT1M'
      maxDeliveryCount: maxDeliveryCount
    }
  }
]

resource senderRoleAssignments 'Microsoft.Authorization/roleAssignments@2022-04-01' = [
  for (queue, i) in queues: {
    name: guid(queueResources[i].id, queue.senderIdentityId, dataSenderRoleId)
    scope: queueResources[i]
    properties: {
      roleDefinitionId: subscriptionResourceId('Microsoft.Authorization/roleDefinitions', dataSenderRoleId)
      principalId: queue.senderPrincipalId
      principalType: 'ServicePrincipal'
      description: 'Send to one queue.'
    }
  }
]

// Not Data Receiver: the KEDA scaler, which runs as this identity, reads the queue's length
// through the management API, and only Data Owner allows that.
resource receiverRoleAssignments 'Microsoft.Authorization/roleAssignments@2022-04-01' = [
  for (queue, i) in queues: {
    name: guid(queueResources[i].id, queue.receiverIdentityId, dataOwnerRoleId)
    scope: queueResources[i]
    properties: {
      roleDefinitionId: subscriptionResourceId('Microsoft.Authorization/roleDefinitions', dataOwnerRoleId)
      principalId: queue.receiverPrincipalId
      principalType: 'ServicePrincipal'
      description: 'Receive from one queue and read its length.'
    }
  }
]

// An alert rule can only watch a resource its creator can read.
resource deployReadsNamespace 'Microsoft.Authorization/roleAssignments@2022-04-01' = [
  for queue in queues: {
    name: guid(namespace.id, queue.deployIdentityId, readerRoleId)
    scope: namespace
    properties: {
      roleDefinitionId: subscriptionResourceId('Microsoft.Authorization/roleDefinitions', readerRoleId)
      principalId: queue.deployPrincipalId
      principalType: 'ServicePrincipal'
    }
  }
]

output id string = namespace.id
