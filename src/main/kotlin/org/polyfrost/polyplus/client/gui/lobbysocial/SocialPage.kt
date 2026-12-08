@file:OptIn(ExperimentalDesignUiApi::class)

package org.polyfrost.polyplus.client.gui.lobbysocial

import androidx.compose.foundation.layout.height
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import net.minecraft.client.resources.language.I18n
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.ControlStyle
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.polyplus.client.gui.SocialToastHost
import org.polyfrost.polyplus.client.gui.lobbyshell.ConsentStep
import org.polyfrost.polyplus.client.gui.lobbyshell.ConsentWidth
import org.polyfrost.polyplus.client.gui.lobbyshell.LobbyIcons
import org.polyfrost.polyplus.client.gui.lobbyshell.LobbyLayout
import org.polyfrost.polyplus.client.gui.lobbyshell.PageScrim
import org.polyfrost.polyplus.client.gui.lobbyshell.centerColumn
import org.polyfrost.polyplus.client.network.http.DiscordLogin
import org.polyfrost.polyplus.client.network.http.LoginKey
import org.polyfrost.polyplus.client.network.http.PolyAuthorization
import org.polyfrost.polyplus.client.network.websocket.PolyConnection
import org.polyfrost.polyplus.privacy.PrivacyConsent
import org.polyfrost.design.ui.components.EmptyState
import org.polyfrost.design.ui.components.LoadState
import org.polyfrost.design.ui.components.ToastDefaults

internal enum class SocialAvailability { Ready, Connecting, SignedOut, Declined }

private const val CONNECT_GRACE_MILLIS = 4000L
private const val POLL_MILLIS = 500L

private fun liveAvailability(deadline: Long): SocialAvailability = when {
    !PrivacyConsent.allowsOnlineServices() -> SocialAvailability.Declined
    PolyConnection.isConnected -> SocialAvailability.Ready
    System.currentTimeMillis() < deadline -> SocialAvailability.Connecting
    else -> SocialAvailability.SignedOut
}

@Composable
internal fun rememberAvailability(): SocialAvailability {
    val availability by produceState(liveAvailability(System.currentTimeMillis() + CONNECT_GRACE_MILLIS)) {
        var deadline = System.currentTimeMillis() + CONNECT_GRACE_MILLIS
        while (true) {
            value = liveAvailability(deadline)
            if (value == SocialAvailability.Ready || value == SocialAvailability.Declined) deadline = System.currentTimeMillis() + CONNECT_GRACE_MILLIS
            delay(POLL_MILLIS)
        }
    }
    return availability
}

@Composable
internal fun rememberSignInPaused(): Boolean {
    val paused by produceState(PolyAuthorization.isMojangLimited()) {
        while (true) {
            value = PolyAuthorization.isMojangLimited()
            delay(POLL_MILLIS)
        }
    }
    return paused
}

@Composable
internal fun rememberSocialPageState(): SocialPageState {
    val source = remember { LiveSocialSource() }
    val state = remember(source) { SocialPageState(source) }
    LaunchedEffect(source) { source.refresh() }
    DisposableEffect(Unit) { onDispose { state.dialog = null } }
    return state
}

@Composable
internal fun SocialDialogHost(state: SocialPageState) {
    state.dialog?.let { dialog -> state.source.Dialog(dialog) { state.dialog = null } }
}

@Composable
internal fun SocialPage(onBack: () -> Unit) {
    val state = rememberSocialPageState()
    val availability = rememberAvailability()
    Box(Modifier.fillMaxSize()) {
        PageScrim()
        if (availability == SocialAvailability.Ready) {
            SocialDirectory(state, state.source.snapshot(), onBack)
        } else {
            BlockedMessage(availability, state.source, onBack, centerColumn())
        }
        SocialToastHost(Modifier.padding(top = LobbyLayout.Top - ToastDefaults.margin, end = LobbyLayout.Margin - ToastDefaults.margin), alignment = Alignment.TopEnd)
        SocialDialogHost(state)
    }
}

@Composable
internal fun BlockedMessage(availability: SocialAvailability, source: SocialSource, onBack: () -> Unit, modifier: Modifier) {
    val signInPaused = rememberSignInPaused()
    Box(modifier, contentAlignment = Alignment.Center) {
        when (availability) {
            SocialAvailability.Declined -> ConsentStep("Friends, messages and hosted worlds need online services.", Modifier.width(ConsentWidth), onBack) { }
            SocialAvailability.SignedOut -> SignedOutCard(source, onBack, signInPaused)
            else -> EmptyState("Connecting", Modifier.width(ConsentWidth).socialSurface(), state = LoadState.Loading)
        }
    }
}

/**
 * Shown when PolyPlus can't sign in. Without a login key the Discord button is the main
 * action, with one the usual "Try again" stays primary (the key may be revoked or the
 * server down, so signing in again stays available).
 */
@Composable
private fun SignedOutCard(source: SocialSource, onBack: () -> Unit, signInPaused: Boolean) {
    val login by DiscordLogin.state.collectAsState()
    val hasKey = remember(login.phase) { LoginKey.exists() }
    val card = Modifier.width(ConsentWidth).socialSurface()

    // The page loaded its data before signing in, so load it again once the key works
    LaunchedEffect(login.phase) {
        if (login.phase == DiscordLogin.Phase.DONE) source.refresh()
    }

    when (login.phase) {
        DiscordLogin.Phase.WAITING -> EmptyState(
            "Signing in with Discord",
            card,
            text = login.message ?: "Approve the sign-in in your browser.",
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(text = "Cancel", onClick = { DiscordLogin.cancel() }, modifier = Modifier, size = ControlSize.Large)
            }
        }

        DiscordLogin.Phase.DONE -> EmptyState(
            "Signed in",
            card,
            text = "${login.message ?: "Signed in."} Connecting...",
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(text = "Back", onClick = onBack, modifier = Modifier, size = ControlSize.Large)
            }
        }

        DiscordLogin.Phase.FAILED -> EmptyState(
            "Sign-in failed",
            card,
            text = login.message ?: "Something went wrong. Try again.",
        ) {
            SignedOutButtons(signInFirst = true, source = source, onBack = onBack)
        }

        DiscordLogin.Phase.IDLE -> EmptyState(
            if (signInPaused) I18n.get("polyplus.signIn.limited.title") else "Not signed in",
            card,
            text = when {
                signInPaused -> I18n.get("polyplus.signIn.limited")
                hasKey -> "Friends, messages and hosted worlds need a signed-in account and a connection to the server. If this keeps happening, sign in with Discord again."
                else -> "Sign in with Discord to use friends, messages and hosted worlds."
            },
        ) {
            SignedOutButtons(signInFirst = !hasKey, source = source, onBack = onBack)
        }
    }
}

@Composable
private fun SignedOutButtons(signInFirst: Boolean, source: SocialSource, onBack: () -> Unit) {
    val tryAgain = {
        PolyConnection.reconnect()
        source.refresh()
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(text = "Back", onClick = onBack, modifier = Modifier, size = ControlSize.Large)
        if (signInFirst) {
            TextButton(
                text = "Try again",
                icon = LobbyIcons.REFRESH,
                onClick = { tryAgain() },
                modifier = Modifier,
                size = ControlSize.Large,
            )
            TextButton(
                text = "Sign in with Discord",
                onClick = { DiscordLogin.start() },
                modifier = Modifier,
                style = ControlStyle.Primary,
                enabled = true,
                size = ControlSize.Large,
            )
        } else {
            TextButton(
                text = "Sign in with Discord",
                onClick = { DiscordLogin.start() },
                modifier = Modifier,
                size = ControlSize.Large,
            )
            TextButton(
                text = "Try again",
                icon = LobbyIcons.REFRESH,
                onClick = { tryAgain() },
                modifier = Modifier,
                style = ControlStyle.Primary,
                enabled = true,
                size = ControlSize.Large,
            )
        }
    }
}