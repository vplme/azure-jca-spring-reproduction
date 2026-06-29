variable "resource_group_name" {
  type        = string
  description = "Name of the Azure resource group in which to provision the Key Vault."

  default = "rg-azure-jca-repro"
}

variable "location" {
  type        = string
  description = "Azure region into which resources are deployed."

  default = "eastus"
}

variable "key_vault_name_prefix" {
  type        = string
  description = "Prefix for the Azure Key Vault name. A random suffix is appended to keep the final name globally unique. Must keep the final name within Azure's 3-24 character limit."

  default = "kv-azure-jca"

  validation {
    condition     = can(regex("^[a-z0-9]([a-z0-9-]{0,13}[a-z0-9])?$", var.key_vault_name_prefix))
    error_message = "key_vault_name_prefix must be 1-15 characters, contain only lowercase letters, numbers, and hyphens, and start/end with a letter or number."
  }
}
