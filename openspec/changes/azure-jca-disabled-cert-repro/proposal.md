## Why

The Azure Key Vault JCA provider (`spring-cloud-azure-starter-keyvault-jca`) eagerly loads all certificates from the vault when initializing an SSL bundle's KeyStore. If any certificate in the vault is disabled — even one not referenced by the configured alias — the provider fails with a 403 error, preventing the entire SSL bundle from being created. This blocks the application from starting, despite the needed certificate being perfectly valid and enabled.

We need a minimal reproduction project to attach to a GitHub issue on the `azure-sdk-for-java` repository demonstrating this behavior clearly.

## What Changes

- Create a Spring Boot 4.0.5 Kotlin application with an SSL bundle backed by Azure Key Vault JCA
- Include a `@HttpExchange` annotated interface with `RestClient` wired to the SSL bundle (mTLS client)
- Provide Terraform to provision an Azure Key Vault with 2 self-signed certificates (`client-cert-active`, `client-cert-unused`)
- Provide an Azure CLI script to disable the unused certificate
- Document two scenarios: both certs enabled (works) vs. one disabled (fails)

## Capabilities

### New Capabilities
- `spring-app`: Spring Boot application with SSL bundle configuration, HttpExchange client interface, and RestClient wiring
- `infrastructure`: Terraform provisioning for Azure Key Vault with certificates, plus Azure CLI script for disabling a certificate
- `reproduction-docs`: README documenting the bug, setup steps, and both reproduction scenarios

### Modified Capabilities

## Impact

- New project from scratch — no existing code affected
- Dependencies: Spring Boot 4.0.5, Spring Cloud Azure (latest compatible), Kotlin, Terraform, Azure CLI
- Requires an Azure subscription to run the reproduction
