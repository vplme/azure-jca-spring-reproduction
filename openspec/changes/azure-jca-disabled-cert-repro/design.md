## Context

We're building a minimal reproduction project for a bug in the Azure Key Vault JCA provider. The bug: when a Key Vault contains multiple certificates and one is disabled, the JCA KeyStore initialization fails entirely — even if the disabled certificate isn't the one referenced by the app's configured alias. This prevents SSL bundles from being created and blocks the app from starting.

The project needs to be self-contained enough that an Azure SDK team member can clone it, provision infrastructure, and reproduce the issue.

## Goals / Non-Goals

**Goals:**
- Demonstrate the bug with minimal code and clear reproduction steps
- Automate infrastructure provisioning (Terraform + Azure CLI)
- Show both the working and broken scenarios side by side
- Be suitable as an attachment to a GitHub issue on `azure-sdk-for-java`

**Non-Goals:**
- Building a workaround or fix for the bug
- Testing actual mTLS handshakes (the failure happens before any connection)
- Supporting multiple cloud providers or local development without Azure

## Decisions

### 1. Spring Boot 4.0.7 with Kotlin and Maven
**Rationale**: Matches the reporter's production environment. Using the latest versions ensures the bug is demonstrated on current releases. Spring Cloud Azure 7.3.0 targets Spring Boot 4.0.x (per `azure-sdk-for-java`'s `docs/spring/Spring-Versions-Mapping.md`), so the BOM resolves cleanly against the Spring Boot 4.0.7 parent. Maven is used because the scaffold is already Maven-based; `kotlin-maven-plugin` with the `spring` compiler plugin handles open classes.

### 2. SSL Bundles (not legacy `server.ssl.*`)
**Rationale**: SSL bundles are the modern Spring Boot approach. The bug manifests during bundle initialization, so this is the right integration point.
**Alternative**: Using `server.ssl.key-store-type=AzureKeyVault` directly — rejected because SSL bundles are the recommended approach for client-side mTLS.

### 3. `@HttpExchange` interface with `RestClient`
**Rationale**: Demonstrates a realistic mTLS client setup. The target endpoint doesn't need to exist — the app fails at bundle init before any request is made. Including the client code makes the repro mirror real-world usage.
**Alternative**: Bare `RestClient` bean without `@HttpExchange` — rejected because the interface pattern is more realistic and no more complex.

### 4. Terraform for infrastructure + Azure CLI script for disabling
**Rationale**: Terraform handles Key Vault and certificate provisioning cleanly. The `azurerm_key_vault_certificate` resource doesn't support the `enabled` attribute toggle, so we use an `az` CLI script to disable the certificate after provisioning.
**Alternative**: Bicep — rejected because Terraform is more widely used and understood.

### 5. Azure CLI authentication (`DefaultAzureCredential`)
**Rationale**: Simplest for someone cloning and running the repro. No service principal setup required — just `az login`.
**Alternative**: Managed identity — rejected because it requires Azure hosting (AKS, App Service, etc.) which adds setup complexity.

### 6. Self-signed certificates
**Rationale**: No need for real CA-signed certs. Self-signed certs are sufficient to trigger the bug since it manifests during KeyStore loading, not during TLS handshake validation.

## Risks / Trade-offs

- [Spring Cloud Azure compatibility] ~~The latest Spring Cloud Azure BOM may not yet fully support Spring Boot 4.0.5.~~ **Resolved**: Spring Cloud Azure 7.3.0 (GA, 2026-05-27) targets Spring Boot 4.0.x. The BOM transitively pulls in `spring-boot-starter:4.0.6`, which the 4.0.7 parent overrides.
- [Azure subscription required] Reproducing requires an active Azure subscription with permissions to create Key Vault resources. → Mitigation: Document this clearly in README, provide cleanup instructions.
- [Terraform state] Running Terraform creates state files that shouldn't be committed. → Mitigation: Add `*.tfstate*` to `.gitignore`.
