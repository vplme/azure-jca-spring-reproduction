package com.example.reproduction

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import java.util.concurrent.TimeUnit

@SpringBootApplication
class AzureJcaSpringReproductionApplication

fun main(args: Array<String>) {
    // The Key Vault JCA provider (azure-security-keyvault-jca) does NOT use the
    // Azure Identity TokenCredential chain. It authenticates with its own minimal
    // HTTP client driven by `azure.keyvault.*` system properties. As of version
    // 2.11.0 it supports a pre-fetched bearer token via `azure.keyvault.access-token`.
    //
    // The SSL bundle backed by this provider initializes very early during context
    // startup, so the property must be set here, before runApplication(), and
    // BEFORE any managed-identity property (which would take priority).
    setAzureKeyVaultAccessTokenFromCli()

    runApplication<AzureJcaSpringReproductionApplication>(*args)
}

/**
 * Fetches an Azure Key Vault access token from the local Azure CLI
 * (`az account get-access-token`) and exposes it to the JCA provider via the
 * `azure.keyvault.access-token` system property.
 *
 * No-op if the property is already set or if the CLI is unavailable/not logged in,
 * so the provider can still fall back to its other authentication branches.
 */
private fun setAzureKeyVaultAccessTokenFromCli() {
    if (!System.getProperty("azure.keyvault.access-token").isNullOrBlank()) {
        return
    }

    try {
        val process = ProcessBuilder(
            "az", "account", "get-access-token",
            "--resource", "https://vault.azure.net",
            "--query", "accessToken",
            "--output", "tsv",
        ).redirectErrorStream(false).start()

        val token = process.inputStream.bufferedReader().readText().trim()
        val finished = process.waitFor(30, TimeUnit.SECONDS)

        if (finished && process.exitValue() == 0 && token.isNotBlank()) {
            System.setProperty("azure.keyvault.access-token", token)
            println("Azure Key Vault access token obtained from Azure CLI.")
        } else {
            val error = process.errorStream.bufferedReader().readText().trim()
            System.err.println(
                "Could not obtain Key Vault access token from Azure CLI " +
                        "(exit=${if (finished) process.exitValue() else "timeout"}): $error",
            )
        }
    } catch (e: Exception) {
        System.err.println("Failed to invoke Azure CLI for Key Vault access token: ${e.message}")
    }
}
