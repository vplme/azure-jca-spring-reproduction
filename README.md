# Azure Key Vault JCA — Disabled Certificate Reproduction

A minimal reproduction of a bug in the Azure Key Vault JCA provider
(`spring-cloud-azure-starter-keyvault-jca`): when a Key Vault contains multiple
certificates and **any** of them is disabled, the JCA `KeyStore` initialization
fails — even when the disabled certificate is **not** the alias referenced by
the application's SSL bundle. This prevents the SSL bundle from being created
and blocks the Spring Boot application from starting.

## The Bug

### Expected behavior

When an SSL bundle is configured with `key.alias: client-cert-active`, the
bundle should initialize successfully as long as that alias resolves to a
valid, enabled certificate. Other certificates in the vault should be
irrelevant.

### Actual behavior

The Azure Key Vault JCA provider **eagerly loads every certificate** in the
vault while initializing the `KeyStore` backing the SSL bundle. If any
certificate is disabled, loading it fails with a `403` from Key Vault, which
propagates up and aborts SSL bundle creation. The application therefore fails
to start with an error resembling:

```
java.lang.RuntimeException: ... 403 Forbidden ...
... KeyStore "AzureKeyVault" ... failed to load ...
```

This means a single disabled certificate in the vault takes down the entire
application, regardless of which alias it actually uses.

## Reproduction

The project ships two scenarios:

- **Scenario A — both certificates enabled:** the application starts. This
  confirms the configuration is otherwise correct.
- **Scenario B — `client-cert-unused` disabled:** the application fails to
  start, reproducing the bug.

### Prerequisites

- An active **Azure subscription** with permission to create resource groups
  and Key Vaults.
- [Azure CLI](https://learn.microsoft.com/cli/azure/) (`az`) — used for login
  and disabling the certificate.
- [Terraform](https://developer.hashicorp.com/terraform/downloads) `>= 1.5.0`.
- **JDK 21+** (compatible with Spring Boot 4.0.7; the captured logs were
  produced on Java 25.0.1).
- [Maven](https://maven.apache.org/) (the wrapper `./mvnw` is included, so a
  local install is optional).

### Environment versions

| Component                                    | Version |
|----------------------------------------------|---------|
| Spring Boot                                  | 4.0.7   |
| Spring Cloud Azure (`spring-cloud-azure-dependencies` BOM) | 7.3.0 |
| `spring-cloud-azure-starter-keyvault-jca`    | 7.3.0   |
| Kotlin                                       | managed by Spring Boot 4.0.7 |
| Azure Key Vault JCA provider                 | managed by Spring Cloud Azure 7.3.0 |
| Java                                         | 21+ (logs captured on 25.0.1) |

### 1. Provision infrastructure

```bash
az login

cd terraform
terraform init
terraform apply
```

`terraform apply` creates:

- A resource group (`rg-azure-jca-repro` by default).
- An Azure Key Vault named from the `key_vault_name_prefix` variable plus a
  random suffix, for example `kv-azure-jca-a1b2c3d4`, with an access policy
  granting the current user certificate/secret/key permissions.
- Two self-signed certificates: `client-cert-active` and `client-cert-unused`,
  both initially enabled.

Take note of the outputs:

```bash
terraform output key_vault_uri   # e.g. https://kv-azure-jca-a1b2c3d4.vault.azure.net/
terraform output key_vault_name
```

### 2. Scenario A — both certificates enabled (works)

From the project root:

```bash
export AZURE_KEY_VAULT_URI="$(cd terraform && terraform output -raw key_vault_uri)"
./mvnw spring-boot:run
```

**Expected and actual outcome:** the application starts successfully. The SSL bundle
`client-bundle` is created, and the `SomeApiClient` `@HttpExchange` bean is
wired to a `RestClient` that uses the bundle for mTLS. Stop the app with
`Ctrl-C`.

See [Scenario A logging of startup](./scenario-a-logging.txt)

> **Note:** the committed logs were captured with an earlier iteration of this
> setup (vault named `kv-azure-jca-repro`, before the random name suffix was
> added), so vault names and source line numbers may differ slightly from a
> fresh run. The behavior is unchanged.

### 3. Disable the unused certificate

```bash
./terraform/disable-cert.sh "$(cd terraform && terraform output -raw key_vault_name)"
```

This disables `client-cert-unused` while leaving `client-cert-active` enabled.

### 4. Scenario B — one certificate disabled (fails)

Run the application again:

```bash
./mvnw spring-boot:run
```

**Expected outcome:** 
Application starts since the disabled `client-cert-unused` certificate is not used by the application. 

**Actual outcome:** 
The application fails to start during SSL bundle
initialization with a `403` error from Key Vault, because the JCA provider
attempts to load the disabled `client-cert-unused` certificate even though the
bundle only references `client-cert-active`. This is the bug.

See [Scenario B logging of startup](./scenario-b-logging.txt)

### 5. Cleanup

```bash
cd terraform
terraform destroy
```

This deletes the resource group, Key Vault, and certificates. Note: Key Vault
soft-deletes resources; the provider configuration above purges them on
destroy. If a purge fails, wait for the soft-delete retention period
(`7` days) to elapse, or purge manually via the Azure CLI / portal.

## Project layout

```
.
├── pom.xml                                  # Spring Boot 4.0.7 + Spring Cloud Azure 7.3.0 BOM
├── src/main/kotlin/com/example/reproduction/
│   ├── AzureJcaSpringReproductionApplication.kt
│   ├── SomeApiClient.kt                      # @HttpExchange interface (GET /api/health)
│   └── ClientConfig.kt                      # RestClient wired to the AzureKeyVault SSL bundle
├── src/main/resources/application.yml        # SSL bundle + Key Vault JCA configuration
└── terraform/
    ├── variables.tf
    ├── main.tf                               # Resource group, randomly named Key Vault, 2 self-signed certs
    ├── outputs.tf                            # Key Vault URI + name
    └── disable-cert.sh                       # Disables client-cert-unused via Azure CLI
```

## Configuration reference

The relevant bits of `application.yml`:

```yaml
spring:
  cloud:
    azure:
      keyvault:
        jca:
          vaults:
            my-vault:
              endpoint: ${AZURE_KEY_VAULT_URI:https://your-key-vault-name.vault.azure.net/}
  ssl:
    bundle:
      keyvault:
        client-bundle:
          for-client-auth: true
          key:
            alias: client-cert-active          # the only alias the app needs
          keystore:
            keyvault-ref: my-vault             # references the vault above
```

The bundle only references `client-cert-active`, yet disabling
`client-cert-unused` breaks it — that is the bug.
