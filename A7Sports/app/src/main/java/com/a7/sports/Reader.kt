package com.a7.sports

import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/** The article open inside the app. Null means the reader is closed. */
object Reader {
    var url by mutableStateOf<String?>(null)
    var title by mutableStateOf("")
    fun open(u: String, t: String = "") { title = t; url = u }
    fun close() { url = null }
}

/**
 * Reads an article without leaving the app. JavaScript stays off, so the page cannot run scripts on the phone.
 * The top bar keeps a way out to the browser for the rare page that refuses to render.
 */
@Composable
fun ReaderScreen(onClose: () -> Unit) {
    val url = Reader.url ?: return
    val ctx = LocalContext.current
    BackHandler { onClose() }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Space.xs, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) { Icon(Icons.Default.ArrowBack, stringResource(R.string.back)) }
            Text(
                Reader.title.ifBlank { stringResource(R.string.news) },
                Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.SemiBold
            )
            IconButton(onClick = { openLink(ctx, url) }) { Icon(Icons.Default.OpenInNew, stringResource(R.string.reader_browser)) }
        }
        HorizontalDivider()
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { c ->
                WebView(c).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    settings.javaScriptEnabled = false
                    settings.domStorageEnabled = false
                    settings.loadsImagesAutomatically = !S.saver(c) && !S.hideImages(c)
                    webViewClient = WebViewClient()
                    loadUrl(url)
                }
            }
        )
    }
}
