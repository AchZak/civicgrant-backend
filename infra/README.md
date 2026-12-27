# Infrastructure

Every Azure resource CivicGrant uses is defined here in Bicep, and so are the app registrations in Microsoft Entra ID. Nothing exists only in the portal.

The templates are split by who deploys them, because each deployer holds different rights: an Owner of the subscription, a tenant administrator, or the pipeline.

## Layout

```
infra/
├── shared.bicep                  what every environment shares, deployed by hand
├── shared.bicepparam
├── entra.bicep                   the app registrations, deployed by hand
├── entra.bicepparam
├── demo.bicep                    hosting for the frontend's demo version, deployed by hand
├── demo.bicepparam
├── environment.bicep             one environment, deployed by the pipeline
├── environment.tst.bicepparam    its values for the test environment
├── environment.prd.bicepparam    its values for production
├── modules/
│   ├── shared/                   used by shared.bicep, and three of them by demo.bicep
│   ├── demo/                     used by demo.bicep
│   ├── entra/                    used by entra.bicep
│   └── environment/              used by environment.bicep
├── bootstrap/                    what Bicep can't do, as runbooks
├── workbooks/                    the monitoring workbook, loaded by environment.bicep
└── bicepconfig.json              linter rules and the Microsoft Graph extension
```

A parameter file starts with the name of its template, so `environment.prd.bicepparam` sits next to `environment.tst.bicepparam`. The two differ in their name and in the demo data, which only tst loads; every other value is read from GitHub variables, the repository's shared ones and the environment's own. A module's folder is named after the entry point that uses it, so it also says who deploys it. That's why `modules/shared/` holds `environment-identities.bicep`: an environment's identities are created by the shared deployment, so the pipeline never creates the identity it logs in with.

## Entry points

| Template | Deployed into | By | Creates |
|---|---|---|---|
| `shared.bicep` | the subscription | an Owner, by hand | `rg-civicgrant-shared`, holding the container registry, the pipeline identity, the PostgreSQL server with one database per environment, the documents storage account with one container per environment, the Service Bus namespace with one notification queue per environment, and the alert action group. For each environment: its empty resource group, a deploy identity, an app identity and a notifier identity, and their roles, Communication Services with an Azure-managed e-mail domain, and the Static Web App that hosts the frontend, with the identity the frontend's workflow deploys it with. Also the role that lets the notifier send e-mail, the Azure Policy guardrails and the monthly budget |
| `entra.bicep` | `rg-civicgrant-shared`, which only keeps the deployment record | a tenant administrator, by hand | per environment, the API's registration `civicgrant-api-<env>` with its scope and app roles, the frontend's `civicgrant-spa-<env>`: a single-page app with its redirect URIs, consented for every user to call the API and sign in, and Microsoft Graph's `User.ReadBasic.All` for the notifier identity, so it can read an applicant's e-mail address |
| `demo.bicep` | the subscription | an Owner, by hand | `rg-civicgrant-demo` with everything the frontend's demo version needs: a free Static Web App, the identity the frontend's workflow deploys it with, and the guardrails. The demo has no API, no database and no sign-in |
| `environment.bicep` | `rg-civicgrant-<env>` | the pipeline, as the Deployment Stack `stack-civicgrant-<env>` | Log Analytics, Application Insights, the Container Apps environment, the API's Container App, the notifier's (no ingress, woken by the queue), the alert rules and the monitoring workbook |

The pipeline's deploy identity has rights on its own environment's resource group only. Everything outside it (the shared resources, the identities, the policies, Entra ID) is deployed by hand by someone who holds those rights. The pipeline can't create the identities it signs in with, and keeping policies and identities out of its reach means a compromised pipeline can't give itself more rights or loosen the guardrails.

## Setting up from nothing

1. Register the resource providers the templates use, once per subscription: `az provider register --namespace <name>` for Microsoft.ContainerRegistry, ManagedIdentity, App, OperationalInsights, Insights, DBforPostgreSQL, Storage, Web, ServiceBus and Communication.
2. Deploy `shared.bicep`, with `BUDGET_ALERT_EMAIL` exported in your shell: the address the budget and the alerts write to, kept out of the repository.
3. Deploy `entra.bicep`. It reads the notifier identities, so it comes after `shared.bicep`.
4. Follow the runbooks in `bootstrap/`: [database-role.md](bootstrap/database-role.md) creates each environment's database role, [app-roles.md](bootstrap/app-roles.md) gives users their roles on the API and applicants an e-mail address.
5. Copy the deployments' outputs into GitHub variables: shared values at repository level, each environment's identities, e-mail endpoint and sender address, and API client id on its GitHub Environment. None of them is a secret. The SPA's client id goes into the frontend's `config.json`.
6. Push to `develop`. The pipeline previews the stack's changes, deploys `environment.bicep` with `environment.tst.bicepparam`, and checks that the app is healthy.

The Bicep deployments can run again at any time: they update what exists instead of duplicating it.

The demo version is optional and stands on its own:

1. Deploy `demo.bicep`: `az deployment sub create --location francecentral --name civicgrant-demo --parameters infra/demo.bicepparam`. It needs the guardrails `shared.bicep` defines.
2. In the frontend's repository, run `bash .github/apply-settings.sh`, which creates the GitHub Environment `demo`. Give it the variables `AZURE_CLIENT_ID`, `RESOURCE_GROUP`, `STATIC_WEB_APP_NAME` and `STATIC_WEB_APP_HOSTNAME` from the deployment's outputs, and the secret `PRIMEUI_LICENSE_KEY`.
3. Start the workflow "Deploy demo" on `develop`.

Deleting `rg-civicgrant-demo` removes all of it.

Each parameter file gives every value its entry point takes. Values that come out of another deployment, such as the registry's login server or the app identity's client id, are read with `readEnvironmentVariable`: from GitHub variables in the pipeline, from your shell on your machine.

## Checking a change

```bash
az bicep lint --file infra/environment.bicep
az deployment sub what-if --location belgiumcentral --name civicgrant-shared --parameters infra/shared.bicepparam
az deployment group what-if --resource-group rg-civicgrant-tst --parameters infra/environment.tst.bicepparam
```

Lint each entry point the same way. The tst what-if needs the variables `environment.tst.bicepparam` reads, exported in your shell. `entra.bicep` has no what-if, because Azure can't preview Microsoft Graph resources: review the diff, deploy, then check the result with `az ad app show`.

## Restoring the database

Azure backs up the PostgreSQL server by itself and can restore it to any moment of the last seven days. A restore never touches the server it comes from. It creates a new one, always with the databases of every environment.

1. Choose a moment just before the damage, in UTC, and restore to a new name:

   ```bash
   server=$(az deployment sub show --name civicgrant-shared --query properties.outputs.postgresServerName.value --output tsv)
   az postgres flexible-server restore \
     --resource-group rg-civicgrant-shared \
     --source-server "$server" \
     --name psql-civicgrant-restore-drill \
     --restore-time 2026-12-25T07:30:00Z \
     --sku-name Standard_D2ds_v5 --tier GeneralPurpose
   ```

2. Admit your own IP address on the new server with `az postgres flexible-server firewall-rule create`, and sign in with an access token, as [database-role.md](bootstrap/database-role.md) shows, but with the new server's host name.
3. Check each database, in its `civicgrant` schema. `flyway_schema_history` holds the migrations of the commit that environment runs, none of them failed. The tables have the rows you expect, and every call's committed budget is what was granted:

   ```sql
   select c.reference, c.committed_amount, sum(d.granted_amount) as granted
   from funding_call c
   left join grant_application a on a.funding_call_id = c.id
   left join decision d on d.grant_application_id = a.id
   group by c.id;
   ```

4. After a drill, delete the temporary server: `az postgres flexible-server delete --resource-group rg-civicgrant-shared --name psql-civicgrant-restore-drill`.

Practised on 25 December 2026, with the server that holds tst and prd. The restore took 7 minutes and 13 seconds, removing the temporary server 1 minute, and the whole drill cost less than 25 cents. Both databases were complete.

What it taught:

- **Restore to a General Purpose size.** That day France Central refused every new burstable server, `Standard_B1ms` and `Standard_B2s`, with `SkuNotAvailable`, although `az postgres flexible-server list-skus` listed them. The size above costs about €4.50 a day, so it's for getting back to work, not for staying.
- **The firewall rules and the delete lock don't come along.** The Entra administrator, the database roles and the ownership of every table do.

Putting a restored server into service hasn't been practised. If one environment's data is damaged, `pg_dump` and `pg_restore` can bring back that database alone, and the other environment never notices. If the server itself is lost, the new one needs its firewall rule and its lock, `POSTGRES_HOST` gets the new host name in GitHub, and both environments are deployed again.

## Choices

The guardrails, the identities and scaling to zero are explained in the [main README](../README.md#decisions). These choices only concern the infrastructure.

**Bicep, not Terraform.** Everything here runs on Azure and in its Entra tenant, and Terraform's strength is spanning several platforms. Bicep keeps no state file: Azure Resource Manager is the record of what's deployed, so there's nothing to store, lock or secure. Deployment Stacks add what a template alone can't do: they remove what the templates no longer declare, and in production they stop anyone from changing or deleting a resource outside the pipeline, where Terraform would only notice at its next plan. The Entra registrations come from Bicep too, through the Microsoft Graph extension.

**One subscription for every environment.** A company would usually give production its own. Here that would mostly double the fixed costs: the free services cover one small PostgreSQL server for a year, and a second would cost about 18 dollars a month, more than three times the budget. So the registry, the PostgreSQL server, the storage account and the Service Bus namespace are shared, and each environment gets its own database, container and queue inside them, which only its identities may use. Everything else sits in the environment's own resource group. Production's Deployment Stack also denies every change made outside the pipeline, Owners included.

**A release is a commit.** Nothing here is published for others to install, so a version number for the application would only be a second name for a commit. A release to production is a develop commit merged into main: the pipeline checks that test ran that commit and that CodeQL has no open high or critical alert, then deploys the images its run built, by digest, so production runs the same bytes. The release run writes the commit and both digests into its summary, and each image carries its commit as a label. The API contract is the exception, because the frontend builds against it: each version gets a tag that never moves.

**A deploy only takes images that were scanned and signed.** CI scans both images with Grype and stops on a high or critical vulnerability that has a fix. One without a fix doesn't stop it, because there's nothing to upgrade to yet. An image that passes gets a signed provenance attestation, which says what commit and workflow built it. Every deploy checks that signature before it signs in to Azure: the image must come from `ci.yaml` on `develop`, at exactly the commit being deployed. An image's digest is the hash of its manifest, so CI keeps the manifest next to the digests and the deploy checks that file, without any rights on the registry.

Images from before 25 December 2026 have no attestation, and need no exception. main takes the whole tree of a develop commit, so a release always runs the workflow that belongs to its images: a commit that verifies them also attested them. Running an old release again uses that release's own workflow, from before the check.

**The Application Insights Java agent, so no native image.** A GraalVM native image would start in well under a second, but Application Insights only accepts an Entra sign-in here, and Microsoft doesn't offer that for telemetry from native images. The agent has a cost too: it adds itself to the JVM's boot class path, so the JDK's AOT cache can't hold the application's classes. OpenTelemetry 2.32 avoids that, so the cache gets its try once an agent is built on it.

## Conventions

- Names follow the Cloud Adoption Framework abbreviations: `rg-civicgrant-tst`, `ca-civicgrant-tst`. Names that must be globally unique get a `uniqueString` suffix.
- Every resource carries the tags `project`, `environment` and `managedBy`. The guardrails copy them from the resource group when one is missing.
- No keys, passwords or connection strings. The apps sign in to PostgreSQL, Blob Storage, Service Bus, Communication Services and Application Insights with their managed identities, and the pipeline signs in to Azure with GitHub's OIDC token. Azure Policy refuses a resource that turns shared keys, admin users, local authentication or anonymous access back on ([Decisions](../README.md#decisions)).
- The environments, PostgreSQL, the documents storage and Service Bus are in France Central; the registry and the pipeline's identity are in Belgium Central. That split wasn't the plan: in November 2026 Belgium Central refused the small PostgreSQL size three times, for lack of capacity. So the database went to France Central, with everything the apps use while they run next to it. The registry stayed, because an image is only pulled when a replica starts, and that takes about 5 seconds. Communication Services is a global resource that keeps its data in Europe.
- Static Web Apps exist in neither region, and West Europe, the only European one that has them, refused this subscription. So the frontend's sites are in East US 2, under a policy exemption. The region only decides where managed Functions run, and the sites have none: their files are served worldwide and hold no personal data.
- Costs stay at a few euros a month: one PostgreSQL server for every environment, Container Apps that scale to zero, and a €5 budget that alerts from the first euro.
