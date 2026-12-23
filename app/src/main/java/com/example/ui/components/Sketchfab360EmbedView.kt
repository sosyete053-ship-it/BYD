package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.MotionEvent
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.CockpitColors

const val SKETCHFAB_SEAL_U_MODEL_ID = "e3a2ef09dcc547ccafe1687328ec05f0"
const val SKETCHFAB_SEAL_U_PAGE_URL =
    "https://sketchfab.com/3d-models/2024-byd-seal-u-dm-i-$SKETCHFAB_SEAL_U_MODEL_ID"

fun buildSketchfabEmbedUrl(
    autoRotate: Boolean,
    isDark: Boolean,
    compact: Boolean
): String {
    val spin = if (autoRotate) "0.28" else "0"
    val theme = if (isDark) "dark" else "default"
    val controls = if (compact) "0" else "1"
    return "https://sketchfab.com/models/$SKETCHFAB_SEAL_U_MODEL_ID/embed" +
        "?autostart=1" +
        "&autospin=$spin" +
        "&ui_theme=$theme" +
        "&ui_controls=$controls" +
        "&ui_infos=0" +
        "&ui_inspector=0" +
        "&ui_annotations=0" +
        "&ui_watermark=1" +
        "&ui_watermark_link=1" +
        "&preload=1" +
        "&transparent=1"
}

/**
 * Official Sketchfab interactive 360° WebGL embed viewer for "2024 BYD Seal U DM-i" by Ddiaz Design.
 * Hardened against arbitrary navigation (allows only Sketchfab HTTPS embed resources),
 * disables file/content access, preserves attribution & watermark per Sketchfab Terms,
 * and falls back gracefully to the local procedural 3D engine if offline or WebGL fails.
 */
@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun Sketchfab360EmbedView(
    autoRotate: Boolean,
    isDark: Boolean,
    compact: Boolean = false,
    onFallbackToLocal3D: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = CockpitColors
    val context = LocalContext.current
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    val embedUrl = remember(autoRotate, isDark, compact, reloadKey) {
        buildSketchfabEmbedUrl(autoRotate = autoRotate, isDark = isDark, compact = compact)
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isDark) Color(0xFF060C16) else Color(0xFFEAF4FC))
            .testTag("sketchfab_360_embed")
    ) {
        if (loadError == null) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        setBackgroundColor(AndroidColor.TRANSPARENT)
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            allowFileAccess = false
                            allowContentAccess = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            mediaPlaybackRequiresUserGesture = false
                            loadWithOverviewMode = true
                            useWideViewPort = true
                            cacheMode = WebSettings.LOAD_DEFAULT
                        }
                        // Prevent parent scroll containers from stealing 360° finger drag gestures
                        setOnTouchListener { v, event ->
                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                                    v.parent?.requestDisallowInterceptTouchEvent(true)
                                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                                    v.parent?.requestDisallowInterceptTouchEvent(false)
                            }
                            false
                        }
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val target = request?.url ?: return true
                                val host = target.host?.lowercase().orEmpty()
                                val isAllowedEmbed = target.scheme == "https" &&
                                    (host == "sketchfab.com" || host.endsWith(".sketchfab.com")) &&
                                    target.path.orEmpty().contains("/embed")
                                if (isAllowedEmbed) return false
                                // Open creator/model links safely outside the embedded WebView
                                if (target.scheme == "https" && host.contains("sketchfab.com")) {
                                    runCatching {
                                        ctx.startActivity(Intent(Intent.ACTION_VIEW, target))
                                    }
                                }
                                return true
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    isLoading = false
                                    loadError = "Sketchfab 360° görüntü yüklenemedi. İnternet bağlantısını kontrol edin."
                                }
                            }
                        }
                        loadUrl(embedUrl)
                        webViewRef = this
                    }
                },
                update = { view ->
                    if (view.tag != embedUrl) {
                        isLoading = true
                        loadError = null
                        view.tag = embedUrl
                        view.loadUrl(embedUrl)
                    }
                }
            )

            if (isLoading) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (isDark) Color(0xBB060C16) else Color(0xCCEAF4FC))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            color = palette.turquoise,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(if (compact) 22.dp else 32.dp)
                        )
                        if (!compact) {
                            Text(
                                "Sketchfab 360° 3D model yükleniyor...",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }

            if (!compact) {
                // Creator attribution chip (respects Sketchfab embed license & author credit)
                Surface(
                    color = if (isDark) Color(0xCC091524) else Color(0xE6FFFFFF),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.8.dp, palette.turquoise.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 10.dp, bottom = 44.dp)
                        .clickable {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SKETCHFAB_SEAL_U_PAGE_URL)))
                            }
                        }
                        .testTag("sketchfab_attribution_chip")
                ) {
                    Text(
                        text = "Model: 2024 BYD Seal U DM-i • Ddiaz Design (Sketchfab) ↗",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.turquoise,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    loadError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 10.dp)
                ) {
                    Button(
                        onClick = {
                            loadError = null
                            isLoading = true
                            reloadKey += 1
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.turquoise, contentColor = Color(0xFF04101C))
                    ) {
                        Text("Yeniden Dene", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = onFallbackToLocal3D) {
                        Text("Yerel 3D", color = palette.textPrimary)
                    }
                }
            }
        }
    }
}
