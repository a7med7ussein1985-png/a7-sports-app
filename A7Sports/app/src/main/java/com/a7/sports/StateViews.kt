package com.a7.sports

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** True when the phone has a network it can reach the internet through right now. */
fun isOnline(ctx: Context): Boolean = try {
    val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val caps = cm.getNetworkCapabilities(cm.activeNetwork)
    caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
} catch (e: Exception) { true }

/** True when the member turned animations off in the system accessibility settings. */
@Composable
fun reducedMotion(): Boolean {
    val ctx = LocalContext.current
    return remember(ctx) {
        try {
            Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        } catch (e: Exception) { false }
    }
}

/** Shown while a screen is waiting for its first data. Never leaves the screen blank. */
@Composable
fun LoadingState(text: String = stringResource(R.string.loading)) {
    val desc = text
    Box(Modifier.fillMaxSize().padding(Space.xl).semantics { contentDescription = desc }, Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(Space.md))
            Text(text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

/** Shown when there is nothing to list. Says why and, when it can help, offers one action. */
@Composable
fun EmptyState(
    title: String,
    body: String,
    icon: ImageVector = Icons.Default.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Box(Modifier.fillMaxSize().padding(Space.xl), Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.sm)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
            Text(body, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(Space.xs))
                OutlinedButton(onClick = onAction) { Text(actionLabel) }
            }
        }
    }
}

/** Shown when loading failed. Always offers a retry, and says plainly when the phone is offline. */
@Composable
fun ErrorState(onRetry: () -> Unit, message: String? = null) {
    val ctx = LocalContext.current
    val offline = !isOnline(ctx)
    val title = if (offline) stringResource(R.string.offline_title) else stringResource(R.string.error_title)
    val body = message ?: if (offline) stringResource(R.string.offline_body) else stringResource(R.string.error_load)
    EmptyState(
        title = title,
        body = body,
        icon = if (offline) Icons.Default.CloudOff else Icons.Default.Refresh,
        actionLabel = stringResource(R.string.retry),
        onAction = onRetry
    )
}

/** Shown when a football-data screen has nothing because this build ships no key. Says where to get one. */
@Composable
fun NeedsKeyState() {
    EmptyState(
        title = stringResource(R.string.no_data),
        body = stringResource(R.string.fd_key_note),
        icon = Icons.Default.Lock
    )
}

/** A thin line under the top bar that says the phone is offline, so cached content is explained rather than hidden. */
@Composable
fun OfflineStrip() {
    val ctx = LocalContext.current
    if (isOnline(ctx)) return
    val text = stringResource(R.string.offline_strip)
    Box(
        Modifier.fillMaxWidth().padding(horizontal = Space.md, vertical = Space.xs).semantics { contentDescription = text }
    ) {
        Text(text, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}
