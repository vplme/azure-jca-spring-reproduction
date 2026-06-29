## ADDED Requirements

### Requirement: Terraform provisions Azure Key Vault
Terraform SHALL provision an Azure Key Vault in a configurable resource group and location. The Key Vault SHALL grant the current user certificate and secret permissions sufficient for the JCA provider to load certificates and private keys.

#### Scenario: Key Vault is created with correct access
- **WHEN** `terraform apply` is run
- **THEN** an Azure Key Vault SHALL be created with access policies granting the current user get and list permissions for certificates and secrets

### Requirement: Terraform provisions two self-signed certificates
Terraform SHALL create two self-signed certificates in the Key Vault: `client-cert-active` and `client-cert-unused`. Both certificates SHALL be initially enabled.

#### Scenario: Both certificates are created
- **WHEN** `terraform apply` completes
- **THEN** the Key Vault SHALL contain two self-signed certificates named `client-cert-active` and `client-cert-unused`
- **AND** both certificates SHALL be in an enabled state

### Requirement: Azure CLI script disables unused certificate
An Azure CLI script (`disable-cert.sh`) SHALL disable the `client-cert-unused` certificate in the Key Vault. The script SHALL accept the Key Vault name as a parameter.

#### Scenario: Certificate is disabled
- **WHEN** `disable-cert.sh` is run with a valid Key Vault name
- **THEN** the `client-cert-unused` certificate SHALL be set to disabled state
- **AND** the `client-cert-active` certificate SHALL remain enabled

### Requirement: Terraform outputs
Terraform SHALL output the Key Vault URI and name so they can be used to configure the Spring Boot application and the disable script.

#### Scenario: Outputs are available after apply
- **WHEN** `terraform apply` completes
- **THEN** the Key Vault URI and Key Vault name SHALL be available as Terraform outputs

### Requirement: Terraform state is not committed
The `.gitignore` SHALL exclude Terraform state files (`*.tfstate`, `*.tfstate.*`) and the `.terraform` directory.

#### Scenario: State files are ignored by git
- **WHEN** `terraform apply` creates state files
- **THEN** those files SHALL NOT be tracked by git
