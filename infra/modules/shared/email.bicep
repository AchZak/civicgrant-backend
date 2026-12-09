@description('Globally unique name of the Communication Services resource.')
param communicationServicesName string

@description('Globally unique name of the Email Communication Service.')
param emailServiceName string

@description('Tags applied to both resources.')
param tags object

@description('Where Communication Services keeps its data at rest.')
param dataLocation string = 'Europe'

@description('Resource id of the identity that sends the e-mails. Seeds the role assignment name.')
param senderIdentityId string

@description('Object id of the identity that sends the e-mails.')
param senderPrincipalId string

@description('Resource id of the role that lets an identity send e-mail.')
param senderRoleId string

resource emailService 'Microsoft.Communication/emailServices@2026-03-18' = {
  name: emailServiceName
  location: 'global'
  tags: tags
  properties: {
    dataLocation: dataLocation
  }
}

// Microsoft's own domain, ready without DNS records; it only allows a few e-mails an hour.
resource domain 'Microsoft.Communication/emailServices/domains@2026-03-18' = {
  parent: emailService
  name: 'AzureManagedDomain'
  location: 'global'
  tags: tags
  properties: {
    domainManagement: 'AzureManaged'
    userEngagementTracking: 'Disabled'
  }
}

resource communicationServices 'Microsoft.Communication/communicationServices@2026-03-18' = {
  name: communicationServicesName
  location: 'global'
  tags: tags
  properties: {
    dataLocation: dataLocation
    disableLocalAuth: true
    linkedDomains: [
      domain.id
    ]
  }
}

resource senderRoleAssignment 'Microsoft.Authorization/roleAssignments@2022-04-01' = {
  name: guid(communicationServices.id, senderIdentityId, senderRoleId)
  scope: communicationServices
  properties: {
    roleDefinitionId: senderRoleId
    principalId: senderPrincipalId
    principalType: 'ServicePrincipal'
  }
}

output endpoint string = 'https://${communicationServices.properties.hostName}'
output senderAddress string = 'DoNotReply@${domain.properties.mailFromSenderDomain}'
