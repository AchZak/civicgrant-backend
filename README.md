# CivicGrant

[![CI](https://github.com/AchZak/civicgrant-backend/actions/workflows/ci.yaml/badge.svg?branch=develop)](https://github.com/AchZak/civicgrant-backend/actions/workflows/ci.yaml?query=branch%3Adevelop)
[![Quality gate](https://sonarcloud.io/api/project_badges/measure?project=AchZak_civicgrant-backend&metric=alert_status)](https://sonarcloud.io/summary/overall?id=AchZak_civicgrant-backend)

A grant application portal for a (fictional) Belgian public administration, built with Java 25 and Spring Boot 4 and running on Azure. Non-profit organisations apply for funding through a call for projects, a civil servant assesses each application, and a separate decision maker approves or rejects it with a written motivation.

I built this to get hands-on with Azure on a project that looks like the applications I work on day to day: a real workflow, real rules, three languages, and more than one kind of user.

- **Backend:** Java 25, Spring Boot 4, Spring Security (OAuth2 resource server), Spring Data JPA, Flyway, PostgreSQL, JSpecify with NullAway, in a hexagonal architecture
- **Azure:** Container Apps, Service Bus, Blob Storage, Database for PostgreSQL, Entra ID, managed identities and Azure Policy, all defined in Bicep
- **Delivery:** GitHub Actions deploys every push to `develop` to a test environment, and promotes the same images to production after a manual approval. Images are scanned for known vulnerabilities, and a deploy only takes one with a signed record of its build. A failed SonarQube Cloud quality gate stops the build, an open high or critical CodeQL alert stops a release, and Renovate proposes the updates
- **Testing:** JUnit, Testcontainers, ArchUnit, and Playwright in the frontend. The build fails when a branch in the domain isn't covered or an adapter class has no test of its own
- **Frontend:** Angular 22 with signals and PrimeNG, in Dutch, French and English

**[Try the demo](https://brave-flower-0010efc0f.6.azurestaticapps.net)**, no account needed. It's the real frontend on made-up data: it runs in your browser only and doesn't call this backend.

This repository holds the backend and its Azure infrastructure. The frontend lives in [civicgrant-frontend](https://github.com/AchZak/civicgrant-frontend). If you only have a few minutes, start with [Where to look first](#where-to-look-first).

One application from start to finish, in the frontend: the applicant submits it, an assessor asks for a missing document and assesses the application once the applicant has answered, a decision maker approves it, and the applicant reads the decision. The history on the right comes from the audit trail and the outbox, so it shows the e-mails too. The app runs against a mocked API here, and the captions were added for the recording. The frontend's README has more screenshots.

![A walkthrough in English: an applicant submits a draft, an assessor asks a question, the applicant answers it with a PDF, the assessor records an assessment, a decision maker approves it, and the applicant sees the decision and a history ending with the decision e-mail](https://raw.githubusercontent.com/AchZak/civicgrant-frontend/develop/docs/walkthrough.gif)

## How it works

A programme manager launches a funding call, for example "Neighbourhood Projects 2026", with a budget of 50,000 euros, a maximum of 15,000 euros per application and a closing date. The call says what the money is for and lists the conditions an application must meet.

1. An organisation creates an application in Dutch or French, attaches a PDF and submits it before the deadline.
2. A civil servant checks each of the call's conditions, writes an assessment and proposes an amount. When something is missing, they first ask the applicant for it and give a date to reply by.
3. A decision maker approves or rejects. Every approval is taken from the call's budget.
4. The applicant follows the status of their application and sees the outcome with its motivation. An e-mail tells them when the application is received, when an assessor has a question and when a decision is available; the question and the outcome are only shown after signing in.

Applications are evaluated one by one as they come in (rolling evaluation). Good projects are funded until the budget runs out, and from then on the call takes no more applications. It's a common model for smaller grants, and it keeps the project about the workflow: no scoring criteria, no ranking step, no bulk decisions.

### Roles

| Role | Can do |
|---|---|
| Applicant | Create, edit and submit their own applications, upload documents, answer an assessor's question, follow progress |
| Assessor | See submitted applications, ask the applicant for missing information, record an assessment |
| Decision maker | Approve or reject assessed applications |
| Programme manager | Launch funding calls, with their purpose, conditions, dates and budget, correct them until they open, and follow them before, during and after their submission period |

Everyone signs in with Microsoft Entra ID, which is the only user store. CivicGrant keeps no accounts and no passwords, only each user's Entra object id next to the data they own, so there's no registration step. Staff get an account in the administration's tenant and a role from an administrator, which is how workforce applications usually work, and a user without a role gets no token at all. Applicants are a deliberate simplification: here they're users of the same tenant, given the Applicant role by an administrator. A real portal would let citizens sign in on their own, through the Federal Authentication Service (eID, itsme) or a Microsoft Entra External ID tenant with self-service sign-up, where every signed-in citizen is an applicant and only staff need a role.

## Business rules

- A funding call has a unique reference of capitals, digits and hyphens. It closes after it opens and can't be launched once its closing date has passed. Its cap per application is above zero and at most its total budget.
- A funding call says what it's for and has one to ten conditions an application must meet, all in Dutch and French. Conditions are sentences rather than an enum, because it takes a person to tell whether one is met and every call brings its own.
- A funding call can be corrected until it opens, except for its reference. From then on people apply on its terms, so they no longer change.
- The enterprise number (KBO/BCE) must be valid, including its mod-97 checksum.
- Only non-profits can apply: associations (vzw/asbl), international associations (ivzw/aisbl) and foundations.
- An application can't be submitted after the call has closed.
- Once nothing is left of a call's budget, nobody can start, change or submit an application to it any more, even before its closing date. Drafts stay readable. Applications submitted before that are still assessed, and get a motivated rejection on the ground that the budget is exhausted.
- Applications are handled in the order they were submitted, and one that waits for the applicant's answer keeps its place. The assessors' and decision makers' lists start with the longest waiting, but nothing blocks a later one: otherwise one question could hold up the whole call for 30 days. So a later application can be approved first, and take the last of the budget.
- The requested amount can't exceed the call's per-application cap, or the total cost of the project.
- An application needs one to ten supporting documents before it can be submitted, each a PDF of at most 10 MB with a file name of its own.
- An assessor can ask the applicant for missing information once per application: one question, with 7 to 30 days to reply.
- The applicant replies with an answer and can add up to ten more documents, even after the call has closed. The project proposal and the documents already submitted stay as they were: a corrected version comes next to the original, and can have the same name.
- Once the reply date has passed, the application can be assessed without an answer. A late reply still counts as long as there's no assessment.
- Applicants only see their own applications.
- Status changes follow a fixed path: `DRAFT -> SUBMITTED -> ASSESSED -> APPROVED | REJECTED`. A question takes a submitted application to `INFORMATION_REQUESTED`, and the reply takes it back.
- The person who assessed an application can't also decide on it, and applicants can't question, assess or decide on their own application. Asking for information isn't assessing, so whoever asked can still decide.
- An assessment says for each of the call's conditions whether the application meets it. The application is eligible when it meets them all, and an ineligible one can only be rejected.
- The assessment is advice: a decision maker can reject an application the assessor recommended, also as ineligible, or approve an eligible one the assessor advised against. The motivation is what explains the decision to the applicant.
- The proposed and granted amounts can't exceed the requested amount.
- An approval can't exceed what is left of the call's budget, even when two decision makers approve at the same time.
- Every decision needs a motivation, and a rejection needs one of the formal grounds (ineligible, budget exhausted, incomplete, insufficient quality). Belgian administrative law requires public decisions to be motivated, so this isn't optional.
- Every relevant action is written to an audit trail, which can only be added to.

The rules live in the domain model and are covered by unit tests named after the rule. The database repeats the most important ones as constraints, as a safety net.

## Architecture

Hexagonal architecture, split into Maven modules so the dependency direction is enforced by the build and not just by convention: the core, one module per adapter, and the application that wires them.

```
civicgrant-backend/
├── core/              the hexagon: a plain Java domain and an application layer per aggregate
├── api/               inbound adapter: OpenAPI contract, generated interfaces, REST controllers
├── persistence/       outbound adapter for PostgreSQL: JPA, Flyway migrations
├── blobstorage/       outbound adapter for Blob Storage: the supporting documents' files
├── servicebus/        outbound adapter for Service Bus: publishes the applicant notifications
├── app/               Spring Boot application, configuration and wiring
├── notifier/          a second Spring Boot application: reads the queue and e-mails the applicant
└── infra/             Bicep templates for the Azure infrastructure
```

```mermaid
flowchart LR
    client["Angular app"] -->|"HTTPS, Entra token"| api
    subgraph app["app: one Spring Boot application"]
        api["api<br/>contract, controllers,<br/>security, errors"]
        subgraph core["core"]
            application["application<br/>use cases, ports, services<br/>@Service, @Transactional"]
            domain["domain<br/>aggregates, rules, events<br/>plain Java"]
            application -->|"runs"| domain
        end
        persistence["persistence<br/>JPA, Flyway"]
        blobstorage["blobstorage<br/>Blob Storage client"]
        servicebus["servicebus<br/>Service Bus client"]
        api -->|"calls a use case"| application
        persistence -->|"implements outbound ports,<br/>the outbox included"| application
        blobstorage -->|"implements DocumentStorage"| application
        servicebus -->|"implements NotificationPublisher"| application
    end
    persistence --> db[("PostgreSQL")]
    blobstorage --> blob[("Blob Storage")]
    servicebus --> queue[["Service Bus queue"]]
    queue -->|"message contract:<br/>asyncapi.yaml"| notifier["notifier<br/>second Spring Boot application"]
    notifier -->|"looks up the address"| msgraph["Microsoft Graph"]
    notifier -->|"sends"| email["Communication Services<br/>Email"]
```

Each adapter depends on `core`, never on another adapter, and brings only its own technology: `persistence` has no Azure Storage client, `blobstorage` no JPA. `app` puts everything together. The `notifier` shares no code with the rest: its only link to the API is the message on the queue. Inside `core`, each aggregate has a domain layer (the aggregate, its rules and events) and an application layer (the use cases, the ports and the services that run them), and the domain never depends on the application. ArchUnit tests fail the build when code crosses one of these boundaries or breaks one of the hexagon's conventions, such as a controller calling anything but a use case.

The API is contract-first: `api/src/main/openapi/openapi.yaml` is written by hand and is the single source of truth. It follows Belgif, the REST guidelines shared by Belgian public institutions, including their problem format for error responses. Every expected failure has a stable code, which the frontend translates; the API never returns text for users. The Spring interfaces and the frontend's TypeScript types are generated from it, and the pipeline lints it with Redocly on every change. Each version of the contract is tagged `api-v` plus its `info.version`, such as `api-v0.2.0`, and never moved afterwards: the frontend generates its types from one of those tags, so it moves to a new contract on purpose, in a pull request of its own. The application serves the API only, not its documentation. The message the API puts on the queue has its own hand-written contract next to it, `asyncapi.yaml`, linted the same way, and the tests on both sides of the queue check its example.

### Where to look first

These files show how the pieces fit:

- [GrantApplication](core/src/main/java/be/achzak/civicgrant/core/grantapplication/domain/GrantApplication.java): the aggregate. Every step of the workflow is a method named after it, and each one checks who acts, the status and the data, or throws.
- [ApproveApplicationService](core/src/main/java/be/achzak/civicgrant/core/grantapplication/application/service/ApproveApplicationService.java): a use case from start to end. It checks the role, changes two aggregates in one transaction so the budget can't be overspent, saves, then publishes the events.
- [ArchitectureTest](app/src/test/java/be/achzak/civicgrant/ArchitectureTest.java): the conventions above as rules that fail the build, including that every use case checks the actor's role.
- [GrantApplicationLifecycleTest](core/src/test/java/be/achzak/civicgrant/core/grantapplication/domain/GrantApplicationLifecycleTest.java): the workflow as one test. Every action is tried in every status: it moves the application on where the lifecycle allows it and is refused everywhere else.
- [GrantApplicationPersistenceAdapter](persistence/src/main/java/be/achzak/civicgrant/persistence/grantapplication/GrantApplicationPersistenceAdapter.java): optimistic locking that turns a lost race into a 409.
- [ApplicationSearchPersistenceAdapter](persistence/src/main/java/be/achzak/civicgrant/persistence/grantapplication/ApplicationSearchPersistenceAdapter.java) and [FundingCallSearchPersistenceAdapter](persistence/src/main/java/be/achzak/civicgrant/persistence/fundingcall/FundingCallSearchPersistenceAdapter.java): lists filtered, sorted and paged in PostgreSQL, behind ports of their own.
- [DomainProblemHandler](api/src/main/java/be/achzak/civicgrant/api/error/DomainProblemHandler.java): how domain exceptions become Belgif problems, in one exhaustive switch.
- [openapi.yaml](api/src/main/openapi/openapi.yaml): the contract the controllers implement.

## Azure

| Service | Used for |
|---|---|
| Container Registry | The API and notifier images, shared by all environments |
| Container Apps | Hosting the API, and the notifier, which scales from zero when a message waits |
| Static Web Apps | Hosting the Angular frontend |
| Database for PostgreSQL (Flexible Server) | Application data |
| Blob Storage | Uploaded PDFs, in a private container |
| Service Bus | The queue between the API and the notifier, Basic tier |
| Communication Services | Sending the applicant's e-mails, from an Azure-managed domain |
| Entra ID | Sign-in for applicants and staff, and app roles |
| Managed Identity | Passwordless access to PostgreSQL, Blob Storage, Service Bus and Communication Services |
| Application Insights | Logs with trace ids, request tracing and business metrics |
| Azure Policy | Refusing any resource that breaks the project's security and region rules |
| Azure Monitor | Email alerts on server errors, on notifications that can't leave and on dead-lettered ones, and a monitoring workbook per environment |

```mermaid
flowchart LR
    browser["Browser"] -->|"signs in"| entra["Entra ID"]
    browser -->|"loads the app"| swa["Static Web Apps<br/>Angular"]
    browser -->|"API calls with a token"| aca["Container Apps<br/>CivicGrant API"]
    aca -->|"managed identity"| pg[("PostgreSQL<br/>Flexible Server")]
    aca -->|"managed identity"| blob[("Blob Storage")]
    aca -->|"managed identity"| appi["Application Insights"]
    aca -->|"managed identity"| sb[["Service Bus<br/>queue"]]
    sb -->|"scales from zero"| notifier["Container Apps<br/>notifier"]
    notifier -->|"managed identity:<br/>the applicant's address"| entra
    notifier -->|"managed identity"| acs["Communication Services<br/>Email"]
    notifier -->|"managed identity"| appi
    acs -->|"e-mail"| mailbox["Applicant's mailbox"]
    acr["Container Registry"] -->|"images"| aca
    acr -->|"images"| notifier
    gha["GitHub Actions"] -->|"pushes the images"| acr
    gha -->|"deploys a Deployment Stack"| aca
```

All infrastructure is defined in Bicep: [infra/README.md](infra/README.md) shows what each template creates, who deploys it and why it's set up this way. GitHub Actions builds the API's and the notifier's images once, for each commit on `develop`, and promotes them:

| Stage (OTAP) | Where | How it gets there |
|---|---|---|
| Ontwikkeling | Local: Docker Compose and Testcontainers; the frontend against a mocked API, with the Playwright journeys | Every change, before a push |
| Test | `tst` | Every push to `develop`, after the checks |
| Acceptatie | None, on purpose | |
| Productie | `prd` | Merging `develop` into `main`, then a manual approval; the same images that ran on `tst`, never rebuilt |

There's no acceptance environment. It would run the same images on the same infrastructure as test, and there's nobody but me to accept anything, so it would add a deploy to every change and tell me nothing new. What matters is that production only gets what test already ran.

The pipeline authenticates to Azure with workload identity federation, so no Azure credentials are stored anywhere. The only secret the workflows use is SonarQube's token.

## Decisions

The choices that shape the code and the Azure setup most.

**The domain is plain Java; the application layer is ordinary Spring.** Each aggregate package in `core` has two layers. The domain holds the aggregate, its value objects, its rules and its events, and uses nothing but the JDK, so every rule is tested without a framework. The application layer holds the use cases, the ports and the services that load an aggregate, call it, save it and publish its events. It takes two annotations from Spring, `@Service` and `@Transactional`. ArchUnit fails the build if the domain uses the application, or if a service uses anything else from Spring.

**Roles are checked in the use cases, and the build fails if one forgets.** Every use case starts by checking the caller's role, before it loads anything, so a caller without the role learns nothing about what exists. The endpoints have no role rules of their own. A use case lists every role it accepts, never "any role", so a role added later gets nothing until someone decides it should.

**The audit trail is built from domain events, and holds no free text.** Every state change records an event, and a listener writes its audit entry in the same transaction, so there's never a change without its history, nor history of a change that was rolled back. PostgreSQL refuses to change or delete an entry afterwards. That's also why entries hold ids, codes and amounts, never what people typed: personal data in them could never be erased on request, as the GDPR requires. The same trail gives each application its history.

**Notifications leave through an outbox, written in the same transaction as the change.** After the commit a relay puts the outbox row on a Service Bus queue, and a sweep every minute picks up whatever a crash left behind. So no e-mail goes out for a change that was rolled back, and none is lost while Service Bus can't be reached. A metric shows how long the oldest one has been waiting. Delivery is at least once: the row's id travels along to Communication Services, which refuses to use it twice, so nobody gets the same e-mail twice. The e-mail only says that something happened and links to the portal, and the address is looked up in Entra when it's sent, never stored.

**The budget can't be overspent, even by two decision makers at once.** A funding call keeps the amount already committed, and it has a version. An approval checks the application's own rules first, then takes the grant from what's left, and saves both in one transaction. When two approvals read the call at the same moment, the second finds the version changed, answers 409 `concurrentUpdate` and changes nothing. Locking the call's row would also work, but every other decision on that call would have to wait.

**Each environment has four identities, each allowed one job.** The backend's deploy identity, trusted only by GitHub jobs running in that environment, may deploy into the environment's resource group and nowhere else. The frontend's deploy identity trusts the frontend's repository in the same way and reaches only the environment's Static Web App. The app identity runs the API and reaches only its own database, documents and queue. The notifier's receives from that queue, looks up an e-mail address and sends the e-mail. An Owner deploys all four by hand, so a compromised pipeline can't give itself more rights.

**Azure refuses what breaks the project's rules, through Azure Policy.** The templates keep resources in the chosen regions, turn off shared keys, admin users and anonymous access, and allow only Entra sign-ins. But a template can't stop a change made from the CLI or the portal. So one policy initiative, built from Microsoft's own definitions and assigned to each CivicGrant resource group, refuses anything that breaks these rules, wherever the request comes from.

**The API scales to zero, and the first request after a quiet spell waits for it.** Five minutes after the last request no replica runs and the API costs nothing. The next request waits about 38 seconds (the median of three cold starts in December 2026): about 18 for Azure to place the replica and pull the image, about 17 for the JVM, the monitoring agent and Spring, and a few more before it takes traffic. Keeping one replica warm would cost 6 to 9 euros a month, more than the project's whole budget of 5, so the frontend tells the user the service is starting instead.

## Running it locally

Requirements: JDK 25 and Docker.

```bash
./mvnw clean install
./mvnw -pl app spring-boot:run -Dspring-boot.run.profiles=local
```

The first command also runs every test. They need Docker but no Azure or Entra account: Testcontainers starts a throwaway PostgreSQL, Azurite and Service Bus emulator, with the SQL Server the emulator needs.

The second starts the API on port 8080. The `local` profile starts the same four containers through `compose.yaml`, which accepts Microsoft's licences for the emulator and SQL Server. It keeps the database and the documents between runs and loads demo data from `db/seed`: five funding calls and eighteen applications, from newly submitted to decided. When that script changes, the next start empties the local database and loads it again. Their documents are all the same sample PDF, which the application stores as soon as that script has run.

Every call under `/api` needs an access token from the project's own Entra tenant, so without an account there the API starts but answers 401. The walkthrough at the top shows it in use, and the frontend's Playwright journeys run against a mocked API, without an account.

## Status

Everything described here is built and runs on Azure. Test follows `develop`; production only changes when I release it, so it can be behind.

## Out of scope

Things a real system would need, left out to keep the project finishable:

- Citizen and organisation login through the Federal Authentication Service (eID, itsme), and verification that the applicant may represent the organisation.
- Private networking (VNet integration, private endpoints) and API Management.
- Payments of approved grants.
- Appeals against a decision.
- Withdrawing an application, or deleting a draft.
- Scanning uploaded documents for malware.
- Retention periods, and erasing someone's personal data on request.
- Rate limiting.

## Licence

[MIT](LICENSE). The vendored Belgif schema in `api/src/main/openapi/belgif` keeps its own licence, Apache 2.0.
