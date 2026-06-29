## ADDED Requirements

### Requirement: Spring Boot application with Azure Key Vault SSL bundle
The application SHALL be a Spring Boot 4.0.7 application written in Kotlin using Maven as the build system. It SHALL include `spring-cloud-azure-starter-keyvault-jca:7.3.0` (managed by the `spring-cloud-azure-dependencies:7.3.0` BOM) and configure an SSL bundle of type `AzureKeyVault` pointing to a Key Vault instance.

#### Scenario: Application starts with all certificates enabled
- **WHEN** the Key Vault contains two enabled certificates (`client-cert-active` and `client-cert-unused`)
- **THEN** the application SHALL start successfully and the SSL bundle SHALL be created

#### Scenario: Application fails with a disabled certificate
- **WHEN** the Key Vault contains one enabled certificate (`client-cert-active`) and one disabled certificate (`client-cert-unused`)
- **THEN** the application SHALL fail to start because the SSL bundle cannot be initialized (this is the bug being reproduced)

### Requirement: SSL bundle configuration
The application SHALL configure an SSL bundle in `application.yml` that uses the `AzureKeyVault` keystore type. The bundle SHALL specify `client-cert-active` as the key alias. The Key Vault URI SHALL be configurable via an environment variable or application property.

#### Scenario: Bundle references specific alias
- **WHEN** the SSL bundle is configured with `key.alias: client-cert-active`
- **THEN** only `client-cert-active` SHOULD be needed for successful bundle initialization (this expectation is what the bug violates)

### Requirement: HttpExchange client interface
The application SHALL define a `@HttpExchange` annotated interface representing a dummy API client. The interface SHALL declare at least one method (e.g., `GET /api/health`). A `RestClient` bean SHALL be configured to use the SSL bundle for mTLS.

#### Scenario: Client bean is wired with SSL bundle
- **WHEN** the application context initializes
- **THEN** a `RestClient` bean SHALL be created using the configured SSL bundle
- **AND** the `@HttpExchange` interface SHALL be backed by this `RestClient` via `HttpServiceProxyFactory`

### Requirement: Azure CLI authentication
The application SHALL use `DefaultAzureCredential` for authenticating to Azure Key Vault. This SHALL work with Azure CLI login (`az login`) without additional service principal configuration.

#### Scenario: Authentication via az login
- **WHEN** the user has run `az login` and has access to the Key Vault
- **THEN** the application SHALL authenticate to Key Vault using the CLI credentials
