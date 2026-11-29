package org.polyfrost.polyplus

enum class BackendUrl(private val defaultUrl: String) {
    PRODUCTION("https://plus.polyfrost.org"),
    STAGING("https://plus-staging.polyfrost.org"),

    // Fork: LOCAL is our self-hosted backend. PolyAuthorization skips the Mojang session
    // join for LOCAL and sends the profile UUID directly, which is what offline accounts need.
    LOCAL("https://plus.kubabin.dev");

    val url: String get() = OVERRIDE ?: defaultUrl

    override fun toString(): String {
        return url
    }

    companion object {
        private val OVERRIDE: String? =
            System.getProperty("polyplus.apiUrl")?.trim()?.takeIf { it.isNotEmpty() }?.trimEnd('/')
    }
}