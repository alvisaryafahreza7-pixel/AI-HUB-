package com.aihub.app

import java.net.URI

object AndroidFeatureBridge {
    fun normalizeWebUrl(input: String): String {
        val raw = input.trim()
        require(raw.isNotBlank()) { "Enter a web address." }
        val candidate = if (raw.contains("://")) raw else "https://$raw"
        val uri = URI(candidate)
        val scheme = uri.scheme?.lowercase()
        require(scheme == "http" || scheme == "https") { "Only HTTP and HTTPS web addresses are allowed." }
        require(!uri.host.isNullOrBlank() && uri.userInfo == null) { "Enter a valid web address without embedded credentials." }
        return uri.toASCIIString()
    }
}
