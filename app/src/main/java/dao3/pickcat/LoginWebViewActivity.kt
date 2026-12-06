package dao3.pickcat

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.max

class LoginWebViewActivity : ComponentActivity() {
    private lateinit var webView: WebView
    private lateinit var completingOverlay: FrameLayout
    private var completingJob: Job? = null
    private var darkMode = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        darkMode = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val pageBackground = if (darkMode) Color.parseColor("#121212") else Color.WHITE
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = !darkMode
        controller.isAppearanceLightNavigationBars = !darkMode
        window.statusBarColor = pageBackground
        window.navigationBarColor = pageBackground
        webView = WebView(this).apply {
            fitsSystemWindows = false
            setBackgroundColor(pageBackground)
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
                setGeolocationEnabled(true)
            }
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    applyPageColors()
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    if (url != null && isSiteHome(url)) {
                        // 登录成功后官方页面会跳到站点首页，这里立即遮住并快速确认登录态，
                        // 避免用户先看到网页首页再返回应用。
                        showCompletingOverlay()
                        checkLoginQuickly()
                    }
                }
            }
            loadUrl(LOGIN_URL)
        }
        completingOverlay = FrameLayout(this).apply {
            visibility = View.GONE
            setBackgroundColor(Color.WHITE)
            val content = LinearLayout(this@LoginWebViewActivity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                addView(
                    ProgressBar(this@LoginWebViewActivity),
                    LinearLayout.LayoutParams(dp(36), dp(36)),
                )
                addView(
                    TextView(this@LoginWebViewActivity).apply {
                        text = "正在完成登录，请稍候"
                        textSize = 14f
                        setTextColor(Color.DKGRAY)
                        gravity = Gravity.CENTER
                    },
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    ).apply { topMargin = dp(16) },
                )
            }
            addView(
                content,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER,
                ),
            )
        }
        val container = FrameLayout(this).apply {
            setBackgroundColor(Color.WHITE)
            addView(
                webView,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
            addView(
                completingOverlay,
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

        lifecycleScope.launch {
            while (isActive) {
                delay(2_000)
                CookieManager.getInstance().flush()
                val user = AppGraph.container.session.pollWebViewLogin()
                if (user != null) {
                    completeLogin(user)
                    return@launch
                }
            }
        }
    }

    private suspend fun completeLogin(user: dao3.pickcat.core.network.SessionUser) {
        AppGraph.accountStore.save(
            user = user,
            cookie = AppGraph.container.session.currentCookieHeader(),
        )
        Toast.makeText(this, "登录成功", Toast.LENGTH_SHORT).show()
        setResult(RESULT_OK)
        finish()
    }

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

    private fun showCompletingOverlay() {
        webView.visibility = View.INVISIBLE
        completingOverlay.visibility = View.VISIBLE
    }

    private fun hideCompletingOverlay() {
        if (isFinishing) return
        completingOverlay.visibility = View.GONE
        webView.visibility = View.VISIBLE
    }

    private fun checkLoginQuickly() {
        completingJob?.cancel()
        completingJob = lifecycleScope.launch {
            repeat(20) {
                delay(200)
                CookieManager.getInstance().flush()
                val user = AppGraph.container.session.pollWebViewLogin()
                if (user != null) {
                    completeLogin(user)
                    return@launch
                }
            }
            hideCompletingOverlay()
        }
    }

    private fun isSiteHome(url: String): Boolean {
        val uri = runCatching { android.net.Uri.parse(url) }.getOrNull() ?: return false
        if (uri.host != "pickcat.dao3.fun") return false
        val path = uri.path.orEmpty()
        return path.isEmpty() || path == "/"
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        completingJob?.cancel()
        webView.stopLoading()
        webView.destroy()
        super.onDestroy()
    }

    private companion object {
        const val LOGIN_URL = "https://pickcat.dao3.fun/login"
    }
}
