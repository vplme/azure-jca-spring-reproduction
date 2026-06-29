## 1. Project Setup

- [x] 1.1 Update `pom.xml`: Spring Boot 4.0.7 parent, import `spring-cloud-azure-dependencies:7.3.0` BOM, add `spring-cloud-azure-starter-keyvault-jca` dependency, remove the `kotlin.version` property override
- [x] 1.2 Verify `.gitignore` covers Kotlin/Maven (`target/`), Terraform state, and IDE files
- [x] 1.3 Verify `pom.xml` defines `artifactId` and Spring Boot 4.0.7 parent

## 2. Spring Boot Application

- [x] 2.1 Create `Application.kt` main class
- [x] 2.2 Create `SomeApiClient.kt` with `@HttpExchange` annotated interface (GET /api/health)
- [x] 2.3 Create `ClientConfig.kt` with `RestClient` bean wired to the SSL bundle and `HttpServiceProxyFactory` setup for the HttpExchange interface
- [x] 2.4 Create `application.yml` with SSL bundle configuration (type AzureKeyVault, alias `client-cert-active`, Key Vault URI as a placeholder)

## 3. Infrastructure

- [x] 3.1 Create `terraform/variables.tf` with variables for resource group name, location, and Key Vault name
- [x] 3.2 Create `terraform/main.tf` with Azure provider, resource group, Key Vault (with access policies for current user), and two self-signed certificates (`client-cert-active`, `client-cert-unused`)
- [x] 3.3 Create `terraform/outputs.tf` with Key Vault URI and name outputs
- [x] 3.4 Create `terraform/disable-cert.sh` script that disables `client-cert-unused` using Azure CLI

## 4. Documentation

- [x] 4.1 Create `README.md` documenting the bug, prerequisites, reproduction steps (both scenarios), environment versions, and cleanup instructions
