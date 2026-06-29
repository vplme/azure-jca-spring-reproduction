## ADDED Requirements

### Requirement: README documents the bug
The README SHALL describe the bug: Azure Key Vault JCA provider fails to initialize an SSL bundle when any certificate in the vault is disabled, even if that certificate is not referenced by the configured alias.

#### Scenario: Bug description is clear
- **WHEN** a reader opens the README
- **THEN** they SHALL understand the expected behavior (app starts using only the aliased cert) versus the actual behavior (app fails because the JCA provider eagerly loads all certs including disabled ones)

### Requirement: README documents prerequisites
The README SHALL list all prerequisites: Azure subscription, Azure CLI, Terraform, JDK (version compatible with Spring Boot 4.0.7), and Maven.

#### Scenario: Prerequisites are listed
- **WHEN** a reader wants to reproduce the issue
- **THEN** they SHALL find a complete list of required tools and accounts in the README

### Requirement: README documents reproduction steps
The README SHALL provide step-by-step instructions covering:
1. Provisioning infrastructure with Terraform
2. Running the app with both certs enabled (Scenario A — works)
3. Disabling the unused cert with the provided script
4. Running the app again (Scenario B — fails)
5. Cleanup instructions to destroy the Azure resources

#### Scenario: Two scenarios are documented
- **WHEN** a reader follows the steps
- **THEN** they SHALL see Scenario A succeed and Scenario B fail
- **AND** each scenario SHALL clearly state the expected vs actual outcome

### Requirement: README includes environment details
The README SHALL document the specific versions of Spring Boot, Spring Cloud Azure, Kotlin, and the Azure Key Vault JCA library used in the reproduction.

#### Scenario: Versions are documented
- **WHEN** an Azure SDK team member reviews the issue
- **THEN** they SHALL know exactly which library versions exhibit the bug
