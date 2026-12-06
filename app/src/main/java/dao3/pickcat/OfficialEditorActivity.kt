package dao3.pickcat

import android.annotation.SuppressLint
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.math.max

/**
 * Opens the official PickCat web editor. Publishing goes through the official
 * page so the silent client verification is handled by the site itself.
 */
class OfficialEditorActivity : ComponentActivity() {
    private lateinit var webView: WebView
    private var darkMode = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        darkMode = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val background = pageBackground()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = !darkMode
        controller.isAppearanceLightNavigationBars = !darkMode
        window.statusBarColor = background
        window.navigationBarColor = background
        webView = WebView(this).apply {
            fitsSystemWindows = false
            setBackgroundColor(background)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                useWideViewPort = true
                loadWithOverviewMode = true
                setSupportZoom(true)
                builtInZoomControls = false
                displayZoomControls = false
                javaScriptCanOpenWindowsAutomatically = true
                mediaPlaybackRequiresUserGesture = false
                cacheMode = WebSettings.LOAD_DEFAULT
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            }
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    applyPageColors()
                }
            }
            loadUrl(EDITOR_URL)
        }
        val container = FrameLayout(this).apply {
            setBackgroundColor(background)
            addView(
                webView,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
        }
        val statusBarFallback = resources.getIdentifier(
            "status_bar_height",
            "dimen",
            "android",
        ).takeIf { it > 0 }?.let { resources.getDimensionPixelSize(it) }
            ?: (24 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(container) { view, insets ->
            val safe = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                    WindowInsetsCompat.Type.displayCutout(),
            )
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.setPadding(
                safe.left,
                max(safe.top, statusBarFallback),
                safe.right,
                max(safe.bottom, ime.bottom),
            )
            insets
        }
        setContentView(container)
        ViewCompat.requestApplyInsets(container)
        container.post { ViewCompat.requestApplyInsets(container) }
        onBackPressedDispatcher.addCallback(
            this,
            object : androidx.activity.OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    // 返回直接关闭编辑器，不再回到官方站点页面。
                    finish()
                }
            },
        )
    }

    private fun pageBackground(): Int =
        if (darkMode) Color.parseColor("#121212") else Color.WHITE

    private fun applyPageColors() {
        val scheme = if (darkMode) "dark" else "light"
        val scrollbar = if (darkMode) {
            "rgba(255,255,255,0.35)"
        } else {
            "rgba(0,0,0,0.30)"
        }
        val script = """
            (function() {
              var style = document.getElementById('pickcat-scrollbar-style');
              if (!style) {
                style = document.createElement('style');
                style.id = 'pickcat-scrollbar-style';
                (document.head || document.documentElement).appendChild(style);
              }
              style.textContent = ':root{color-scheme:$scheme;scrollbar-color:$scrollbar transparent;}';
            })();
        """.trimIndent()
        webView.evaluateJavascript(script, null)
    }

    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }

    companion object {
        private const val EDITOR_URL = "https://pickcat.dao3.fun/forum/editor"
    }
}
