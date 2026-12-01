package org.polyfrost.polyplus.client.network.http

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import net.minecraft.client.Minecraft
import org.apache.logging.log4j.LogManager
import org.polyfrost.polyplus.client.PolyPlusClient
import org.polyfrost.polyplus.client.PolyPlusConfig
import org.polyfrost.polyplus.client.network.websocket.PolyConnection
import org.polyfrost.polyplus.client.utils.ClientPlatform
import org.polyfrost.polyplus.client.utils.runSuspendCatching
import org.polyfrost.polyplus.libs.ktor.client.plugins.expectSuccess
import org.polyfrost.polyplus.libs.ktor.client.request.post
import org.polyfrost.polyplus.libs.ktor.client.request.setBody
import org.polyfrost.polyplus.libs.ktor.http.ContentType
import org.polyfrost.polyplus.libs.ktor.http.contentType
import org.polyfrost.polyplus.privacy.PrivacyConsent

/**
 * "Sign in with Discord": asks the backend to start a sign-in, opens the browser, polls
 * until the player has approved, then stores the login key and signs the mod in.
 * The GUI only needs to call [start] / [cancel] and show [state].
 */
object DiscordLogin {
    private val LOGGER = LogManager.getLogger()

    private const val POLL_MS = 2_000L
    private const val WAIT_MS = 10 * 60_000L
    private const val DONE_VISIBLE_MS = 10_000L

    enum class Phase { IDLE, WAITING, DONE, FAILED }

    data class State(
        val phase: Phase = Phase.IDLE,
        val message: String? = null,
        val username: String? = null,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    @Volatile
    private var job: Job? = null

    @Serializable
    private class StartRequest(val username: String)

    @Serializable
    private class StartResponse(
        val url: String,
        val state: String,
        @SerialName("poll_token") val pollToken: String,
    )

    @Serializable
    private class PollRequest(
        val state: String,
        @SerialName("poll_token") val pollToken: String,
    )

    @Serializable
    private class PollResponse(
        val status: String,
        val key: String? = null,
        val username: String? = null,
        val error: String? = null,
    )

    fun start() {
        if (_state.value.phase == Phase.WAITING) return

        if (!PrivacyConsent.allowsOnlineServices()) {
            _state.value = State(Phase.FAILED, "Accept the PolyPlus Terms of Service first.")
            return
        }

        val name = runCatching { Minecraft.getInstance().user.name }.getOrNull()
        if (name.isNullOrBlank()) {
            _state.value = State(Phase.FAILED, "Couldn't read your Minecraft name.")
            return
        }

        _state.value = State(Phase.WAITING, "Opening Discord in your browser...", name)
        job = PolyPlusClient.SCOPE.launch { run(name) }
    }

    fun cancel() {
        job?.cancel()
        job = null
        _state.value = State()
    }

    private suspend fun run(name: String) {
        try {
            val base = PolyPlusConfig.apiUrl.toString()

            val begin = PolyPlusClient.HTTP
                .post("$base/account/discord-login") {
                    expectSuccess = true
                    contentType(ContentType.Application.Json)
                    setBody(StartRequest(name))
                }
                .bodyOrThrow<StartResponse>()

            ClientPlatform.openUri(begin.url)
            _state.value = State(Phase.WAITING, "Approve the sign-in in your browser...", name)

            val deadline = System.currentTimeMillis() + WAIT_MS
            while (System.currentTimeMillis() < deadline) {
                delay(POLL_MS)

                val poll = PolyPlusClient.HTTP
                    .post("$base/account/discord-login/poll") {
                        expectSuccess = true
                        contentType(ContentType.Application.Json)
                        setBody(PollRequest(begin.state, begin.pollToken))
                    }
                    .bodyOrThrow<PollResponse>()

                when (poll.status) {
                    "waiting" -> continue

                    "done" -> {
                        val key = poll.key
                        if (key.isNullOrBlank()) {
                            _state.value = State(Phase.FAILED, "The server did not send a key.", name)
                            return
                        }

                        LoginKey.save(key)
                        PolyAuthorization.reset()
                        runSuspendCatching { PolyAuthorization.refresh() }
                            .onFailure { LOGGER.warn("Signed in with Discord, but the first login failed", it) }
                        runCatching { PolyConnection.reconnect() }
                            .onFailure { LOGGER.warn("Couldn't restart the PolyPlus connection", it) }

                        val who = poll.username ?: name
                        _state.value = State(Phase.DONE, "Signed in as $who.", who)

                        // Don't leave "signed in" on screen forever, a later sign-out should read as one
                        delay(DONE_VISIBLE_MS)
                        if (_state.value.phase == Phase.DONE) _state.value = State()
                        return
                    }

                    "failed" -> {
                        _state.value = State(Phase.FAILED, poll.error ?: "Sign-in failed.", name)
                        return
                    }

                    else -> {
                        _state.value = State(Phase.FAILED, "The sign-in link expired. Try again.", name)
                        return
                    }
                }
            }

            _state.value = State(Phase.FAILED, "Timed out waiting for Discord. Try again.", name)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            LOGGER.warn("Discord sign-in failed", e)
            _state.value = State(Phase.FAILED, "Couldn't reach the PolyPlus server.", name)
        }
    }
}