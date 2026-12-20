extension microsoftGraphV1

@description('Object id of the notifier\'s managed identity.')
param notifierPrincipalId string

var microsoftGraphAppId = '00000003-0000-0000-c000-000000000000'

// Graph's application permission User.ReadBasic.All, the same id in every tenant. It includes mail.
var userReadBasicAllId = '97235f07-e226-4f63-ace3-39588e11d3a1'

resource microsoftGraph 'Microsoft.Graph/servicePrincipals@v1.0' existing = {
  appId: microsoftGraphAppId
}

resource readUsers 'Microsoft.Graph/appRoleAssignedTo@v1.0' = {
  appRoleId: userReadBasicAllId
  principalId: notifierPrincipalId
  resourceId: microsoftGraph.id
}
