using 'shared.bicep'

param location = 'belgiumcentral'

// The names are part of the subject too: after a rename, copy sub_claim_prefix again from
// gh api repos/AchZak/civicgrant-backend/actions/oidc/customization/sub
param githubSubjectPrefix = 'repo:AchZak@140258958/civicgrant-backend@1422522301'

// Copied the same way, from gh api repos/AchZak/civicgrant-frontend/actions/oidc/customization/sub
param frontendGithubSubjectPrefix = 'repo:AchZak@140258958/civicgrant-frontend@1469912800'

// Static Web Apps aren't offered in Belgium or France Central, and West Europe refused this
// subscription in November 2026. The region only matters for managed Functions: the sites have none.
param frontendLocation = 'eastus2'

param publishBranches = [
  'develop'
]

// Standard is in the 12-month free services, Basic isn't. Switch before they end.
param registrySku = 'Standard'

param budgetAlertEmail = readEnvironmentVariable('BUDGET_ALERT_EMAIL')

// Same major as compose.yaml and the tests.
param postgresVersion = '18'

// Belgium Central had no capacity for PostgreSQL's B1ms in November 2026.
param workloadLocation = 'francecentral'

param environmentNames = [
  'tst'
  'prd'
]

param guardrailsEnforcementMode = 'Default'
