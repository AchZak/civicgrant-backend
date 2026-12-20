using 'environment.bicep'

param environmentName = 'prd'

// Next to the PostgreSQL server, so queries never cross regions.
param location = 'francecentral'

param loadDemoData = false

param appImageDigest = readEnvironmentVariable('APP_IMAGE_DIGEST')
param notifierImageDigest = readEnvironmentVariable('NOTIFIER_IMAGE_DIGEST')
param registryLoginServer = readEnvironmentVariable('REGISTRY_LOGIN_SERVER')
param postgresHost = readEnvironmentVariable('POSTGRES_HOST')
param documentsEndpoint = readEnvironmentVariable('DOCUMENTS_ENDPOINT')
param appIdentityId = readEnvironmentVariable('APP_IDENTITY_ID')
param appIdentityClientId = readEnvironmentVariable('APP_IDENTITY_CLIENT_ID')
param appIdentityPrincipalId = readEnvironmentVariable('APP_IDENTITY_PRINCIPAL_ID')
param alertActionGroupId = readEnvironmentVariable('ALERT_ACTION_GROUP_ID')
param serviceBusNamespaceId = readEnvironmentVariable('SERVICE_BUS_NAMESPACE_ID')
param notifierIdentityId = readEnvironmentVariable('NOTIFIER_IDENTITY_ID')
param notifierIdentityClientId = readEnvironmentVariable('NOTIFIER_IDENTITY_CLIENT_ID')
param notifierIdentityPrincipalId = readEnvironmentVariable('NOTIFIER_IDENTITY_PRINCIPAL_ID')
param emailEndpoint = readEnvironmentVariable('EMAIL_ENDPOINT')
param emailSenderAddress = readEnvironmentVariable('EMAIL_SENDER_ADDRESS')

param apiClientId = readEnvironmentVariable('API_CLIENT_ID')
