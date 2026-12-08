package com.example.ui.components

import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ResolvedYouTubeVideo
import com.example.data.YouTubeVideoResolver

@Composable
fun InAppYouTubePlayerCard(
    activeVideo: ResolvedYouTubeVideo?,
    isResolving: Boolean,
    onLoadVideo: (ResolvedYouTubeVideo) -> Unit,
    onClearVideo: () -> Unit,
    modifier: Modifier = Modifier,
    headerTitle: String = "In-App YouTube Player"
) {
    var linkInput by remember { mutableStateOf("") }
    var linkError by remember { mutableStateOf<String?>(null) }
    var isPageLoading by remember(activeVideo) { mutableStateOf(activeVideo != null) }
    var playerErrorMessage by remember(activeVideo) { mutableStateOf<String?>(null) }
    var fullscreenCustomView by remember { mutableStateOf<View?>(null) }
    var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    val focusManager = LocalFocusManager.current

    fun submitUrl() {
        val parsed = YouTubeVideoResolver.parseYouTubeLink(linkInput)
        if (parsed == null) {
            linkError = "Enter a valid youtube.com or youtu.be video link."
            return
        }
        linkError = null
        playerErrorMessage = null
        focusManager.clearFocus()
        onLoadVideo(
            ResolvedYouTubeVideo.Embed(
                videoId = parsed.videoId,
                startSeconds = parsed.startSeconds,
                title = "YouTube Video (${parsed.videoId})",
                channel = "Direct Link"
            )
        )
    }

    PaperCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("in_app_youtube_player_card"),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SmartDisplay,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Paste a YouTube link or watch lesson videos inside the app",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (activeVideo != null) {
                    IconButton(
                        onClick = {
                            fullscreenCallback?.onCustomViewHidden()
                            fullscreenCustomView = null
                            fullscreenCallback = null
                            onClearVideo()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("youtube_close_player_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close video player"
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                OutlinedTextField(
                    value = linkInput,
                    onValueChange = {
                        linkInput = it
                        if (linkError != null) linkError = null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("youtube_url_input"),
                    placeholder = {
                        Text(
                            text = "youtube.com/watch?v=... or youtu.be/...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (linkInput.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    linkInput = ""
                                    linkError = null
                                },
                                modifier = Modifier.testTag("youtube_url_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear YouTube link"
                                )
                            }
                        }
                    },
                    isError = linkError != null,
                    supportingText = linkError?.let { err -> { Text(err) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go
                    ),
                    keyboardActions = KeyboardActions(
                        onGo = { submitUrl() }
                    ),
                    shape = MaterialTheme.shapes.medium
                )

                Button(
                    onClick = { submitUrl() },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .heightIn(min = 48.dp)
                        .testTag("youtube_load_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Load")
                }
            }

            if (isResolving) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            Text(
                                text = "Finding playable YouTube video...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (activeVideo != null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeVideo.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("youtube_active_video_title")
                            )
                            Text(
                                text = activeVideo.channel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.scrim)
                            .testTag("youtube_player_viewport")
                    ) {
                        EmbeddedYouTubeWebView(
                            video = activeVideo,
                            onLoadingChanged = { loading -> isPageLoading = loading },
                            onLoadError = { msg -> playerErrorMessage = msg },
                            onUpgradeToEmbed = { videoId, startSec ->
                                onLoadVideo(
                                    ResolvedYouTubeVideo.Embed(
                                        videoId = videoId,
                                        startSeconds = startSec,
                                        title = activeVideo.title,
                                        channel = activeVideo.channel
                                    )
                                )
                            },
                            onEnterFullscreen = { view, callback ->
                                fullscreenCustomView = view
                                fullscreenCallback = callback
                            },
                            onExitFullscreen = {
                                fullscreenCustomView = null
                                fullscreenCallback = null
                            }
                        )

                        if (isPageLoading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }

                    if (playerErrorMessage != null) {
                        ErrorBanner(message = playerErrorMessage!!)
                    }
                }
            } else {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OndemandVideo,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Ready to play: paste any youtube.com or youtu.be link above, or tap Watch in App on any recommended video.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    val activeFullscreenView = fullscreenCustomView
    if (activeFullscreenView != null) {
        Dialog(
            onDismissRequest = {
                fullscreenCallback?.onCustomViewHidden()
                fullscreenCustomView = null
                fullscreenCallback = null
            },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim)
            ) {
                AndroidView(
                    factory = { context ->
                        FrameLayout(context).apply {
                            (activeFullscreenView.parent as? ViewGroup)?.removeView(activeFullscreenView)
                            addView(
                                activeFullscreenView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun EmbeddedYouTubeWebView(
    video: ResolvedYouTubeVideo,
    onLoadingChanged: (Boolean) -> Unit,
    onLoadError: (String?) -> Unit,
    onUpgradeToEmbed: (String, Int) -> Unit,
    onEnterFullscreen: (View, WebChromeClient.CustomViewCallback?) -> Unit,
    onExitFullscreen: () -> Unit
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                loadUrl("about:blank")
                destroy()
            }
            webViewRef = null
        }
    }

    val targetKey = when (video) {
        is ResolvedYouTubeVideo.Embed -> "embed:${video.videoId}:${video.startSeconds}"
        is ResolvedYouTubeVideo.SearchFallback -> "search:${video.searchUrl}"
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    allowFileAccess = false
                    allowContentAccess = false
                    loadsImagesAutomatically = true
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                        if (view != null) {
                            onEnterFullscreen(view, callback)
                        }
                    }

                    override fun onHideCustomView() {
                        onExitFullscreen()
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val urlStr = request?.url?.toString().orEmpty()
                        if (!YouTubeVideoResolver.isAllowedNavigationUrl(urlStr)) {
                            // Block navigating outside allowlisted YouTube origins.
                            return true
                        }
                        val parsed = YouTubeVideoResolver.parseYouTubeLink(urlStr)
                        if (parsed != null && request?.isForMainFrame == true) {
                            onUpgradeToEmbed(parsed.videoId, parsed.startSeconds)
                            return true
                        }
                        return false
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        onLoadingChanged(false)
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        if (request?.isForMainFrame == true) {
                            onLoadingChanged(false)
                            onLoadError("Could not load video (${error?.description ?: "network error"}). Check your connection and try again.")
                        }
                    }
                }
                webViewRef = this
            }
        },
        update = { webView ->
            if (webView.tag != targetKey) {
                webView.tag = targetKey
                onLoadError(null)
                onLoadingChanged(true)
                when (video) {
                    is ResolvedYouTubeVideo.Embed -> {
                        val html = YouTubeVideoResolver.buildEmbedHtml(
                            videoId = video.videoId,
                            startSeconds = video.startSeconds
                        )
                        webView.loadDataWithBaseURL(
                            "https://www.youtube.com",
                            html,
                            "text/html",
                            "UTF-8",
                            null
                        )
                    }
                    is ResolvedYouTubeVideo.SearchFallback -> {
                        webView.loadUrl(video.searchUrl)
                    }
                }
            }
        }
    )
}
