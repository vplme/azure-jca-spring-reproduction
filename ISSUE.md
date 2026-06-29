# [BUG] A single disabled certificate in Key Vault breaks JCA KeyStore initialization for the entire vault, even for unrelated SSL bundles

## Library / package

- `azure-security-keyvault-jca` **2.11.0** (pulled in transitively)
- `spring-cloud-azure-starter-keyvault-jca` / `spring-cloud-azure-dependencies` BOM **7.3.0**
- Spring Boot **4.0.7**, Spring Framework **7.0.8**
- Java **21+** (reproduced on Java 25)

## Describe the bug

When an Azure Key Vault contains multiple certificates and **any one of them is disabled**, the JCA `KeyStore` (`AzureKeyVault` / `DKS`) fails to initialize — even when the disabled certificate is **not** the alias referenced by the application's Spring SSL bundle.

`KeyVaultCertificates.refreshCertificates()` eagerly iterates over **every** alias in the vault and fetches the key, certificate, and certificate chain for each one. There is no per-certificate error handling, so a `403 Forbidden` returned for a single disabled certificate propagates up, aborts `KeyVaultKeyStore.<init>`, and prevents the SSL bundle from being created. The Spring Boot application then fails to start.

The net effect: **one disabled certificate takes down the whole application**, regardless of whether that certificate is actually used.

## To Reproduce

1. Create a Key Vault with two enabled self-signed certificates: `client-cert-active` and `client-cert-unused`.
2. Configure a Spring SSL bundle that references **only** `client-cert-active`:

   ```yaml
   spring:
     cloud:
       azure:
         keyvault:
           jca:
             vaults:
               my-vault:
                 endpoint: ${AZURE_KEY_VAULT_URI}
     ssl:
       bundle:
         keyvault:
           client-bundle:
             for-client-auth: true
             key:
               alias: client-cert-active   # the only alias the app needs
             keystore:
               keyvault-ref: my-vault
   ```

3. Start the app — it starts successfully (**Scenario A**, both certs enabled).
4. Disable the **unused** certificate:

   ```bash
   az keyvault certificate set-attributes --vault-name <vault> --name client-cert-unused --enabled false
   ```

5. Start the app again — it **fails to start** with a `403` (**Scenario B**), even though `client-cert-unused` is never referenced.

A complete, runnable reproduction (Terraform to provision the vault + two certs, a minimal Spring Boot app, and a `disable-cert.sh` helper) is available here: https://github.com/vplme/azure-jca-spring-reproduction

## Expected behavior

The SSL bundle references `client-cert-active` only, so the bundle should initialize successfully as long as that alias resolves to a valid, enabled certificate. A disabled certificate elsewhere in the vault should be **skipped** (and ideally logged at `WARN`), not cause the whole keystore load to fail.

## Actual behavior

KeyStore initialization aborts with a `403` raised while eagerly loading the unrelated, disabled `client-cert-unused`:

```
c.a.s.k.j.implementation.KeyVaultClient  : Getting key for alias: client-cert-active
c.a.s.k.j.implementation.KeyVaultClient  : Getting certificate for alias: client-cert-active
c.a.s.k.j.implementation.KeyVaultClient  : Getting certificate chain for alias: client-cert-active
c.a.s.k.j.implementation.KeyVaultClient  : Getting key for alias: client-cert-unused
ERROR c.a.s.k.j.implementation.utils.HttpUtil : Fail to get response from Key Vault because return http status code is 403. ...
```

### Stack trace (abridged)

```
Factory method 'sslBundleRegistry' threw exception with message:
  Failed to load Key Vault keystore for SSL bundle 'client-bundle'
Caused by: java.security.KeyStoreException: DKS not found
  at com.azure.spring.cloud.autoconfigure.implementation.keyvault.jca.AzureKeyVaultSslBundleRegistrar.initilizeKeyVaultKeyStore(AzureKeyVaultSslBundleRegistrar.java:152)
Caused by: java.security.NoSuchAlgorithmException: Error constructing implementation
  (algorithm: DKS, provider: AzureKeyVault, class: com.azure.security.keyvault.jca.KeyVaultKeyStore)
Caused by: java.lang.RuntimeException: Fail to get response from Key Vault because return http status code is 403. ...
  at com.azure.security.keyvault.jca.implementation.utils.HttpUtil.lambda$createResponseHandler$0(HttpUtil.java:154)
  at com.azure.security.keyvault.jca.implementation.KeyVaultClient.getKey(KeyVaultClient.java:455)
  at com.azure.security.keyvault.jca.implementation.certificates.KeyVaultCertificates.lambda$refreshCertificates$0(KeyVaultCertificates.java:164)
  at java.base/java.util.ArrayList.forEach(ArrayList.java:1604)
  at com.azure.security.keyvault.jca.implementation.certificates.KeyVaultCertificates.refreshCertificates(KeyVaultCertificates.java:163)
  at com.azure.security.keyvault.jca.implementation.certificates.KeyVaultCertificates.refreshCertificatesIfNeeded(KeyVaultCertificates.java:147)
  at com.azure.security.keyvault.jca.implementation.certificates.KeyVaultCertificates.getAliases(KeyVaultCertificates.java:106)
  at com.azure.security.keyvault.jca.KeyVaultKeyStore.<init>(KeyVaultKeyStore.java:151)
```

## Root cause

In `KeyVaultCertificates.refreshCertificates()`, the per-alias load loop has no isolation between certificates:

```java
aliases.forEach(alias -> {
    Key key = keyVaultClient.getKey(alias, null);            // ← throws 403 here for the disabled cert
    if (key != null) certificateKeys.put(alias, key);
    Certificate certificate = keyVaultClient.getCertificate(alias);
    if (certificate != null) certificates.put(alias, certificate);
    Certificate[] chain = keyVaultClient.getCertificateChain(alias);
    if (chain != null) certificateChains.put(alias, chain);
});
```

A failure to load **one** certificate aborts the whole `refreshCertificates()` / `getAliases()` call, and therefore the whole keystore.

(Note: the disabled certificate still appears in the alias list returned by the `certificates` list operation — the Scenario B log shows the provider proceeding to `Getting key for alias: client-cert-unused`. It is the subsequent per-alias *get key* operation that Key Vault rejects with `403` for a disabled certificate, and that single failure aborts the whole `refreshCertificates()` call.)

## Suggested fix

Wrap the per-alias load body in a `try/catch` so that an unreadable/disabled certificate is logged and skipped rather than aborting the entire keystore initialization. Certificates the application actually references would still load normally; a disabled certificate elsewhere in the vault would no longer be a single point of failure.

## Related issues

- #48183 — [BUG] Adding Keyvault-based Spring SSL bundle breaks mTLS — shares the core theme: a Key Vault-backed bundle causes failures even when it isn't the bundle actually being used.
- #44085 — [BUG] jarsigner + jca unable to retrieve certificate chain for signing — different scenario (jarsigner), but exercises the same eager per-alias `getKey` → `getCertificate` → `getCertificateChain` load path in `KeyVaultClient` / `KeyVaultCertificates` where this bug originates.

## Environment

| Component | Version |
|---|---|
| Spring Boot | 4.0.7 |
| Spring Cloud Azure (BOM) | 7.3.0 |
| `spring-cloud-azure-starter-keyvault-jca` | 7.3.0 |
| `azure-security-keyvault-jca` | 2.11.0 |
| Java | 21+ (reproduced on 25) |
| OS | macOS (Darwin) |
