package com.example.ui.apps

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.example.ui.desktop.DesktopUiState
import com.example.ui.desktop.DesktopViewModel
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.SlateBorder

private class BackgroundCapableWebView(context: Context) : WebView(context) {
    var keepPlayingInBackground: Boolean = false

    override fun onWindowVisibilityChanged(visibility: Int) {
        if (keepPlayingInBackground && visibility != View.VISIBLE) {
            super.onWindowVisibilityChanged(View.VISIBLE)
        } else {
            super.onWindowVisibilityChanged(visibility)
        }
    }
}

private const val YOUTUBE_BG_AND_ADSKIP_JS = """
(function() {
  if (window.__wrxBgPatched) return;
  window.__wrxBgPatched = true;
  try {
    Object.defineProperty(document, 'hidden', { get: function() { return false; }, configurable: true });
    Object.defineProperty(document, 'visibilityState', { get: function() { return 'visible'; }, configurable: true });
    document.addEventListener('visibilitychange', function(e) {
      if (window.__wrxKeepBg) e.stopImmediatePropagation();
    }, true);
    document.addEventListener('webkitvisibilitychange', function(e) {
      if (window.__wrxKeepBg) e.stopImmediatePropagation();
    }, true);
  } catch (err) {}

  setInterval(function() {
    if (!window.__wrxAdSkip) return;
    try {
      var skipSelectors = [
        '.ytp-ad-skip-button',
        '.ytp-ad-skip-button-modern',
        '.ytp-skip-ad-button',
        '.ytp-ad-overlay-close-button',
        '.ytp-ad-skip-button-slot button'
      ];
      for (var i = 0; i < skipSelectors.length; i++) {
        var btn = document.querySelector(skipSelectors[i]);
        if (btn) { btn.click(); }
      }
      var player = document.querySelector('.html5-video-player');
      var video = document.querySelector('video');
      if (player && video && (player.classList.contains('ad-showing') || player.classList.contains('ad-interrupting'))) {
        video.muted = true;
        if (isFinite(video.duration) && video.duration > 0 && video.currentTime < video.duration - 0.3) {
          video.currentTime = video.duration - 0.1;
        }
      }
    } catch (e) {}
  }, 600);
})();
"""

@Composable
fun ChromeBrowserWindow(
    uiState: DesktopUiState,
    viewModel: DesktopViewModel
) {
    val activeTab = uiState.browserTabs.firstOrNull { it.id == uiState.activeBrowserTabId }
        ?: uiState.browserTabs.first()

    val webViews = remember { mutableStateMapOf<String, WebView>() }
    var addressText by remember(activeTab.id, activeTab.url) { mutableStateOf(activeTab.url) }
    var progress by remember { mutableIntStateOf(100) }
    var desktopMode by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianBase)) {
        // Tab Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0A0E17))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            uiState.browserTabs.forEach { tab ->
                val isSelected = tab.id == activeTab.id
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (isSelected) CarbonPanel else Color(0xFF0E1420))
                        .border(
                            1.dp,
                            if (isSelected) ElectricCyan.copy(alpha = 0.6f) else SlateBorder,
                            RoundedCornerShape(7.dp)
                        )
                        .clickable { viewModel.selectBrowserTab(tab.id) }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tab.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(86.dp)
                    )
                    if (uiState.browserTabs.size > 1) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close tab",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(13.dp)
                                .clickable {
                                    webViews.remove(tab.id)?.destroy()
                                    viewModel.closeBrowserTab(tab.id)
                                }
                        )
                    }
                }
            }
            IconButton(
                onClick = { viewModel.addBrowserTab() },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "New tab", tint = ElectricCyan, modifier = Modifier.size(17.dp))
            }
        }

        // Navigation + Address Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CarbonPanel)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { webViews[activeTab.id]?.goBack() },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(16.dp))
            }
            IconButton(
                onClick = { webViews[activeTab.id]?.goForward() },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward", tint = Color.White, modifier = Modifier.size(16.dp))
            }
            IconButton(
                onClick = { webViews[activeTab.id]?.reload() },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Reload", tint = Color.White, modifier = Modifier.size(16.dp))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ObsidianBase)
                    .border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = addressText,
                    onValueChange = { addressText = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                    cursorBrush = SolidColor(ElectricCyan),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = {
                            val formatted = normalizeUrl(addressText)
                            addressText = formatted
                            webViews[activeTab.id]?.loadUrl(formatted)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("chrome_url_input")
                )
            }

            IconButton(
                onClick = {
                    desktopMode = !desktopMode
                    webViews[activeTab.id]?.let { wv ->
                        applyDesktopUserAgent(wv, desktopMode)
                        wv.reload()
                    }
                    viewModel.showToast(if (desktopMode) "Chrome Desktop Mode ON" else "Chrome Mobile Mode ON")
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Default.DesktopWindows,
                    contentDescription = "Toggle Desktop Mode",
                    tint = if (desktopMode) MintEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }

            IconButton(
                onClick = {
                    viewModel.pinWebApp(
                        title = activeTab.title,
                        url = addressText
                    )
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Default.PushPin, contentDescription = "Pin as Web App", tint = MintEmerald, modifier = Modifier.size(16.dp))
            }
        }

        // Quick Bookmarks Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0A0E17))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Google" to "https://www.google.com",
                "GitHub" to "https://github.com",
                "YouTube" to "https://m.youtube.com",
                "Kick" to "https://kick.com",
                "Play Games" to "https://play.google.com/store/games",
                "Web Games" to "https://poki.com"
            ).forEach { (label, url) ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(ElectricCyan.copy(alpha = 0.12f))
                        .clickable {
                            addressText = url
                            webViews[activeTab.id]?.loadUrl(url)
                        }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = ElectricCyan,
                trackColor = ObsidianBase
            )
        }

        // Multi-Tab WebView Host (inactive tabs stay mounted)
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            uiState.browserTabs.forEach { tab ->
                key(tab.id) {
                    val isCurrent = tab.id == activeTab.id
                    EmbeddedWebView(
                        initialUrl = tab.url,
                        desktopMode = desktopMode,
                        keepPlayingInBackground = false,
                        autoSkipAds = false,
                        modifier = if (isCurrent) {
                            Modifier.fillMaxSize().zIndex(1f)
                        } else {
                            Modifier
                                .fillMaxSize()
                                .zIndex(-1f)
                                .graphicsLayer { alpha = 0f; translationX = -20000f }
                        },
                        onWebViewCreated = { webViews[tab.id] = it },
                        onProgressChanged = { p -> if (isCurrent) progress = p },
                        onPageUpdated = { title, url ->
                            viewModel.updateBrowserTabInfo(tab.id, title, url)
                            if (isCurrent && url != null) addressText = url
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SingleWebAppWindow(
    initialUrl: String,
    accentColor: Color,
    quickLinks: List<Pair<String, String>> = emptyList(),
    isYouTubeMode: Boolean = false,
    backgroundPlayEnabled: Boolean = false,
    adSkipEnabled: Boolean = false,
    onToggleBackgroundPlay: ((Boolean) -> Unit)? = null,
    onToggleAdSkip: ((Boolean) -> Unit)? = null
) {
    var webViewRef by remember { mutableStateOf<BackgroundCapableWebView?>(null) }
    var currentUrl by remember(initialUrl) { mutableStateOf(initialUrl) }
    var progress by remember { mutableIntStateOf(100) }
    var desktopMode by remember { mutableStateOf(false) }

    // Keep flags synchronized onto the mounted WebView
    webViewRef?.let { wv ->
        wv.keepPlayingInBackground = isYouTubeMode && backgroundPlayEnabled
        wv.evaluateJavascript(
            "window.__wrxKeepBg = ${isYouTubeMode && backgroundPlayEnabled}; window.__wrxAdSkip = ${isYouTubeMode && adSkipEnabled};",
            null
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianBase)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CarbonPanel)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { webViewRef?.goBack() }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = { webViewRef?.loadUrl(initialUrl) }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.Home, contentDescription = "Home", tint = accentColor, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = { webViewRef?.reload() }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.Refresh, contentDescription = "Reload", tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Text(
                text = currentUrl,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
            )
            if (isYouTubeMode) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (backgroundPlayEnabled) MintEmerald else ObsidianBase)
                        .clickable { onToggleBackgroundPlay?.invoke(!backgroundPlayEnabled) }
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.MusicNote,
                        contentDescription = "Background Play",
                        tint = if (backgroundPlayEnabled) ObsidianBase else Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = if (backgroundPlayEnabled) "BG Play ON" else "BG Play",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (backgroundPlayEnabled) ObsidianBase else Color.White
                    )
                }
                Spacer(modifier = Modifier.width(5.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (adSkipEnabled) ElectricCyan else ObsidianBase)
                        .clickable { onToggleAdSkip?.invoke(!adSkipEnabled) }
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.SkipNext,
                        contentDescription = "Auto Ad-Skip",
                        tint = if (adSkipEnabled) ObsidianBase else Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = if (adSkipEnabled) "Ad-Skip ON" else "Ad-Skip",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (adSkipEnabled) ObsidianBase else Color.White
                    )
                }
            }
            IconButton(
                onClick = {
                    desktopMode = !desktopMode
                    webViewRef?.let {
                        applyDesktopUserAgent(it, desktopMode)
                        it.reload()
                    }
                },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    Icons.Default.DesktopWindows,
                    contentDescription = "Desktop Mode",
                    tint = if (desktopMode) MintEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        if (quickLinks.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0A0E17))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickLinks.forEach { (label, url) ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accentColor.copy(alpha = 0.14f))
                            .clickable { webViewRef?.loadUrl(url) }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = accentColor,
                trackColor = ObsidianBase
            )
        }

        EmbeddedWebView(
            initialUrl = initialUrl,
            desktopMode = desktopMode,
            keepPlayingInBackground = isYouTubeMode && backgroundPlayEnabled,
            autoSkipAds = isYouTubeMode && adSkipEnabled,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            onWebViewCreated = { webViewRef = it },
            onProgressChanged = { progress = it },
            onPageUpdated = { _, url -> if (url != null) currentUrl = url }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun EmbeddedWebView(
    initialUrl: String,
    desktopMode: Boolean,
    keepPlayingInBackground: Boolean,
    autoSkipAds: Boolean,
    modifier: Modifier,
    onWebViewCreated: (BackgroundCapableWebView) -> Unit,
    onProgressChanged: (Int) -> Unit,
    onPageUpdated: (String?, String?) -> Unit
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            BackgroundCapableWebView(ctx).apply {
                this.keepPlayingInBackground = keepPlayingInBackground
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    builtInZoomControls = true
                    displayZoomControls = false
                    mediaPlaybackRequiresUserGesture = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                }
                applyDesktopUserAgent(this, desktopMode)
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        onPageUpdated(view?.title, url)
                        if (url?.contains("youtube.com") == true) {
                            view?.evaluateJavascript(
                                "window.__wrxKeepBg = $keepPlayingInBackground; window.__wrxAdSkip = $autoSkipAds;\n$YOUTUBE_BG_AND_ADSKIP_JS",
                                null
                            )
                        }
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        onProgressChanged(newProgress)
                    }

                    override fun onReceivedTitle(view: WebView?, title: String?) {
                        onPageUpdated(title, view?.url)
                    }
                }
                loadUrl(initialUrl)
                onWebViewCreated(this)
            }
        }
    )
}

private fun applyDesktopUserAgent(webView: WebView, desktop: Boolean) {
    webView.settings.userAgentString = if (desktop) {
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
    } else {
        null
    }
}

private fun normalizeUrl(raw: String): String {
    val trimmed = raw.trim()
    return when {
        trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
        trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
        else -> "https://www.google.com/search?q=${android.net.Uri.encode(trimmed)}"
    }
}
