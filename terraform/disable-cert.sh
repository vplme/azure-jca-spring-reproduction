#!/usr/bin/env bash
#
# Disables the `client-cert-unused` certificate in an Azure Key Vault.
#
# This is the action that triggers the bug being reproduced: once this
# certificate is disabled, the Azure Key Vault JCA provider can no longer
# initialize the SSL bundle (it eagerly loads *all* certificates in the vault),
# even though the application only references `client-cert-active`.
#
set -euo pipefail

if [ "$#" -lt 1 ]; then
  echo "Usage: $0 <key-vault-name>" >&2
  exit 1
fi

KEY_VAULT_NAME="$1"
CERT_NAME="client-cert-unused"

echo "Disabling certificate '${CERT_NAME}' in Key Vault '${KEY_VAULT_NAME}'..."

az keyvault certificate set-attributes \
  --vault-name "$KEY_VAULT_NAME" \
  --name "$CERT_NAME" \
  --enabled false

echo "Done. '${CERT_NAME}' is now disabled; 'client-cert-active' remains enabled."
echo "Restart the Spring Boot application to reproduce the failure."
