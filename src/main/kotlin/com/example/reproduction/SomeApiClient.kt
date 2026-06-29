package com.example.reproduction

import org.springframework.web.service.annotation.GetExchange
import org.springframework.web.service.annotation.HttpExchange

/**
 * Dummy mTLS API client. The target endpoint does not need to exist: the bug
 * being reproduced manifests during SSL bundle initialization, before any
 * request is made.
 */
@HttpExchange
interface SomeApiClient {

    @GetExchange("/api/health")
    fun health(): String
}
