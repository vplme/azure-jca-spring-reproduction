output "key_vault_name" {
  description = "Name of the provisioned Azure Key Vault."
  value       = azurerm_key_vault.main.name
}

output "key_vault_uri" {
  description = "URI of the provisioned Azure Key Vault. Set this as AZURE_KEY_VAULT_URI when running the Spring Boot application."
  value       = azurerm_key_vault.main.vault_uri
}

output "resource_group_name" {
  description = "Name of the resource group containing the Key Vault."
  value       = azurerm_resource_group.main.name
}
