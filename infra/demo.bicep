targetScope = 'subscription'

@description('Azure region of the resource group and the deploy identity.')
param location string

@description('Azure region of the Static Web App. It only decides where managed Functions run: the files are served worldwide.')
param frontendLocation string

@description('GitHub OIDC subject prefix of the frontend\'s repository, the same value shared.bicepparam holds.')
param frontendGithubSubjectPrefix string

var tags = {
  project: 'civicgrant'
  environment: 'demo'
  managedBy: 'bicep'
}

var deployIdentityName = 'id-civicgrant-frontend-demo'

// Computed from the name so what-if can preview the role assignment seeded with it.
var deployIdentityId = resourceId(subscription().subscriptionId, demoGroup.name, 'Microsoft.ManagedIdentity/userAssignedIdentities', deployIdentityName)

resource demoGroup 'Microsoft.Resources/resourceGroups@2025-04-01' = {
  name: 'rg-civicgrant-demo'
  location: location
  tags: tags
}

// Created by shared.bicep, which must be deployed first.
resource guardrails 'Microsoft.Authorization/policySetDefinitions@2026-07-01' existing = {
  name: 'civicgrant-guardrails'
}

module guardrailsAssignment 'modules/shared/guardrails-assignment.bicep' = {
  scope: demoGroup
  params: {
    policySetDefinitionId: guardrails.id
    location: location
    enforcementMode: 'Default'
  }
}

module staticWebAppsExemption 'modules/shared/static-web-apps-exemption.bicep' = {
  scope: demoGroup
  dependsOn: [
    guardrailsAssignment
  ]
}

module deployIdentity 'modules/demo/deploy-identity.bicep' = {
  scope: demoGroup
  params: {
    name: deployIdentityName
    location: location
    tags: tags
    githubSubjectPrefix: frontendGithubSubjectPrefix
  }
}

// Policy is checked before a deployment starts, so the exemption must exist by then.
module hosting 'modules/shared/frontend-hosting.bicep' = {
  scope: demoGroup
  params: {
    name: 'stapp-civicgrant-demo'
    location: frontendLocation
    tags: tags
    deployIdentityId: deployIdentityId
    deployPrincipalId: deployIdentity.outputs.principalId
  }
  dependsOn: [
    staticWebAppsExemption
  ]
}

output resourceGroupName string = demoGroup.name
output deployClientId string = deployIdentity.outputs.clientId
output staticWebAppName string = hosting.outputs.name
output staticWebAppHostname string = hosting.outputs.hostname
