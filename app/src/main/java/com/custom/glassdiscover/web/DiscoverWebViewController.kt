package com.custom.glassdiscover.web

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.custom.glassdiscover.BuildConfig
import com.custom.glassdiscover.theme.ThemePreferences

/**
 * Shared WebView configuration and lifecycle controller used by both
 * MainActivity (for first-time Google sign-in & preview) and DiscoverOverlayService.
 */
class DiscoverWebViewController(
    private val context: Context,
    val webView: WebView,
    private val swipeRefreshLayout: SwipeRefreshLayout? = null,
    var glassThemeEnabled: Boolean = true,
    private val onOpeningExternalArticle: (() -> Unit)? = null,
    private val onPageStateChanged: ((url: String?, isLoading: Boolean) -> Unit)? = null,
    private val onFeedReadyChanged: ((ready: Boolean) -> Unit)? = null
) {

    private val glassScript: String by lazy {
        context.assets.open(GLASS_SCRIPT_ASSET).bufferedReader().use { it.readText() }
    }
    private val readyFallbackRunnable = Runnable { onFeedReadyChanged?.invoke(true) }

    @SuppressLint("SetJavaScriptEnabled")
    fun configure() {
        if (BuildConfig.DEBUG) {
            WebView.setWebContentsDebuggingEnabled(true)
        }
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, true)

        webView.setBackgroundColor(Color.TRANSPARENT)
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        webView.isVerticalScrollBarEnabled = false
        webView.isHorizontalScrollBarEnabled = false
        webView.overScrollMode = View.OVER_SCROLL_NEVER

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            loadsImagesAutomatically = true
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            mediaPlaybackRequiresUserGesture = true
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            cacheMode = WebSettings.LOAD_DEFAULT
            userAgentString = buildMobileChromeUserAgent(context)
        }

        applySwipeRefreshColors()
        swipeRefreshLayout?.apply {
            setOnChildScrollUpCallback { _, _ -> webView.scrollY > 0 }
            setOnRefreshListener {
                loadFeed()
            }
        }

        webView.setOnScrollChangeListener { _, _, scrollY, _, _ ->
            swipeRefreshLayout?.isEnabled = (scrollY == 0)
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (newProgress >= 80 && shouldInjectGlassTheme(view?.url)) {
                    injectGlassTheme()
                }
            }

            override fun onConsoleMessage(consoleMessage: android.webkit.ConsoleMessage?): Boolean {
                val msg = consoleMessage?.message()
                if (msg?.startsWith("[GlassDiscover]") == true) {
                    if (BuildConfig.DEBUG) {
                        android.util.Log.d("GlassDiscoverDOM", msg)
                    }
                    when {
                        msg.contains("RELOADING") -> {
                            webView.removeCallbacks(readyFallbackRunnable)
                            onFeedReadyChanged?.invoke(false)
                        }
                        msg.contains("READY") -> {
                            webView.removeCallbacks(readyFallbackRunnable)
                            onFeedReadyChanged?.invoke(true)
                        }
                    }
                }
                return super.onConsoleMessage(consoleMessage)
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                val uri = request.url ?: return false
                val scheme = uri.scheme?.lowercase() ?: return false

                if (scheme != "http" && scheme != "https") {
                    return tryLaunchExternalIntent(uri)
                }

                if (shouldKeepInWebView(uri)) {
                    return false
                }

                // Unwrap Google /url?q=... redirect links so Custom Tabs opens the final article directly
                val targetUri = unwrapGoogleRedirect(uri) ?: uri
                // Notify host (overlay service) so pressing Back from the article restores the feed
                onOpeningExternalArticle?.invoke()
                // External news articles and third-party sites open in Chrome Custom Tabs
                openInCustomTab(targetUri)
                return true
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                super.onPageStarted(view, url, favicon)
                view.removeCallbacks(readyFallbackRunnable)
                if (shouldInjectGlassTheme(url)) {
                    onFeedReadyChanged?.invoke(false)
                } else {
                    onFeedReadyChanged?.invoke(true)
                }
            }

            override fun onPageFinished(view: WebView, url: String?) {
                super.onPageFinished(view, url)
                CookieManager.getInstance().flush()
                swipeRefreshLayout?.isRefreshing = false
                if (shouldInjectGlassTheme(url)) {
                    injectGlassTheme()
                    // Safety fallback so an unexpected markup change never leaves the feed covered
                    view.removeCallbacks(readyFallbackRunnable)
                    view.postDelayed(readyFallbackRunnable, 2200L)
                } else {
                    view.removeCallbacks(readyFallbackRunnable)
                    onFeedReadyChanged?.invoke(true)
                }
                onPageStateChanged?.invoke(url, false)
            }

            override fun onPageCommitVisible(view: WebView, url: String?) {
                super.onPageCommitVisible(view, url)
                if (shouldInjectGlassTheme(url)) {
                    injectGlassTheme()
                }
                onPageStateChanged?.invoke(url, true)
            }
        }
    }

    fun applySwipeRefreshColors() {
        val isDark = ThemePreferences.isDarkResolved(context)
        swipeRefreshLayout?.apply {
            setColorSchemeColors(Color.parseColor(if (isDark) "#E8EAED" else "#202124"))
            setProgressBackgroundColorSchemeColor(Color.parseColor(if (isDark) "#303134" else "#FFFFFF"))
        }
    }

    fun loadFeed() {
        applySwipeRefreshColors()
        onFeedReadyChanged?.invoke(false)
        webView.loadUrl(DISCOVER_FEED_URL)
    }

    fun loadSignIn() {
        webView.loadUrl(GOOGLE_SIGN_IN_URL)
    }

    fun injectGlassTheme() {
        if (!glassThemeEnabled) return
        val desired = if (ThemePreferences.isDarkResolved(context)) "dark" else "light"
        webView.evaluateJavascript("window.__glassDesiredTheme = '$desired';\n$glassScript", null)
    }

    fun canGoBackInsideFeed(): Boolean {
        if (!webView.canGoBack()) return false
        val currentUri = webView.url?.let(Uri::parse) ?: return false
        val host = currentUri.host?.lowercase() ?: return false
        if (isAuthOrAccountHost(host)) return true
        if (isGoogleDomain(host)) {
            val path = currentUri.path.orEmpty().lowercase()
            return path.startsWith("/preferences") || path.startsWith("/settings")
        }
        return false
    }

    fun flushCookies() {
        CookieManager.getInstance().flush()
    }

    fun hasGoogleSessionCookie(): Boolean {
        val cookies = CookieManager.getInstance().getCookie(DISCOVER_FEED_URL).orEmpty()
        return cookies.contains("SID=") || cookies.contains("__Secure-1PSID=") || cookies.contains("SAPISID=")
    }

    fun destroy() {
        flushCookies()
        webView.stopLoading()
        webView.destroy()
    }

    private fun shouldInjectGlassTheme(url: String?): Boolean {
        if (!glassThemeEnabled || url.isNullOrBlank()) return false
        val uri = Uri.parse(url)
        val host = uri.host?.lowercase() ?: return false
        if (isAuthOrAccountHost(host)) return false
        val path = uri.path.orEmpty().lowercase()
        return isGoogleDomain(host) && (path.isEmpty() || path == "/" || path.startsWith("/webhp"))
    }

    private fun shouldKeepInWebView(uri: Uri): Boolean {
        val host = uri.host?.lowercase() ?: return false
        val path = uri.path.orEmpty().lowercase()

        // Always keep Google authentication, consent, and account flows inside the WebView
        if (isAuthOrAccountHost(host)) return true

        // Keep the main Google homepage / Discover feed itself inside the WebView
        if (isGoogleDomain(host)) {
            if (path.isEmpty() || path == "/" || path.startsWith("/webhp") || path.startsWith("/servicelogin")) {
                return true
            }
            // Google redirect URLs (/url?...) pointing to external articles should go to Custom Tabs
            if (path == "/url") {
                return false
            }
            // Keep Discover card menus/preferences and dark-theme /setprefs toggle inside the WebView
            if (path.startsWith("/preferences") || path.startsWith("/settings") || path.startsWith("/setprefs")) {
                return true
            }
            // Other Google news/article links open in Custom Tabs for full browser UX
            return false
        }

        // Non-Google links (news articles, external publishers) open in Chrome Custom Tabs
        return false
    }

    private fun unwrapGoogleRedirect(uri: Uri): Uri? {
        val host = uri.host?.lowercase() ?: return null
        if (!isGoogleDomain(host) || uri.path?.lowercase() != "/url") return null
        val target = uri.getQueryParameter("q") ?: uri.getQueryParameter("url") ?: return null
        return runCatching { Uri.parse(target) }.getOrNull()
    }

    private fun isAuthOrAccountHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val h = host.lowercase()
        return h == "accounts.google.com" ||
            h.endsWith(".accounts.google.com") ||
            h == "myaccount.google.com" ||
            h == "accounts.youtube.com" ||
            h == "consent.google.com" ||
            h == "gds.google.com" ||
            h == "oauth2.googleapis.com"
    }

    private fun isGoogleDomain(host: String): Boolean {
        return host == "www.google.com" ||
            host == "google.com" ||
            host == "m.google.com" ||
            host.matches(Regex("^(www\\.)?google\\.[a-z.]{2,6}$"))
    }

    private fun openInCustomTab(uri: Uri) {
        try {
            val isDark = ThemePreferences.isDarkResolved(context)
            val barColor = Color.parseColor(if (isDark) "#202124" else "#FFFFFF")
            val schemeParams = CustomTabColorSchemeParams.Builder()
                .setToolbarColor(barColor)
                .setNavigationBarColor(barColor)
                .build()

            val customTabsIntent = CustomTabsIntent.Builder()
                .setColorScheme(
                    if (isDark) CustomTabsIntent.COLOR_SCHEME_DARK else CustomTabsIntent.COLOR_SCHEME_LIGHT
                )
                .setDefaultColorSchemeParams(schemeParams)
                .setShowTitle(true)
                .build()

            customTabsIntent.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            customTabsIntent.launchUrl(context, uri)
        } catch (_: ActivityNotFoundException) {
            tryLaunchExternalIntent(uri)
        }
    }

    private fun tryLaunchExternalIntent(uri: Uri): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        const val DISCOVER_FEED_URL = "https://www.google.com"
        const val GOOGLE_SIGN_IN_URL = "https://accounts.google.com/ServiceLogin?continue=https://www.google.com"
        const val GLASS_SCRIPT_ASSET = "glass_theme.js"
        private const val FALLBACK_CHROME_MAJOR = "131"
        private val CHROME_MAJOR_REGEX = Regex("""Chrome/(\d+)""")

        /**
         * Derives a standard reduced mobile Chrome User-Agent matching the device's
         * installed WebView major version so User-Agent stays aligned with Sec-CH-UA headers.
         */
        fun buildMobileChromeUserAgent(context: Context): String {
            val defaultUa = runCatching { WebSettings.getDefaultUserAgent(context) }.getOrNull().orEmpty()
            val major = CHROME_MAJOR_REGEX.find(defaultUa)?.groupValues?.getOrNull(1)
                ?: FALLBACK_CHROME_MAJOR
            return "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$major.0.0.0 Mobile Safari/537.36"
        }
    }
}
