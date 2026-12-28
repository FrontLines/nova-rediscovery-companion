package com.custom.glassdiscover

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.webkit.WebView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.custom.glassdiscover.diagnostics.OverlayDiagnostics
import com.custom.glassdiscover.theme.FeedSource
import com.custom.glassdiscover.theme.ThemeMode
import com.custom.glassdiscover.theme.ThemePreferences
import com.custom.glassdiscover.update.UpdateChecker
import com.custom.glassdiscover.web.DiscoverWebViewController

class MainActivity : AppCompatActivity() {

    private lateinit var webViewController: DiscoverWebViewController
    private lateinit var setupContainer: View
    private lateinit var webPanel: View
    private lateinit var webToolbarTitle: TextView
    private lateinit var btnToggleClean: TextView

    private lateinit var dotOverlay: View
    private lateinit var textOverlayStatus: TextView
    private lateinit var btnAllowOverlay: TextView
    private lateinit var badgeOverlayOk: View

    private lateinit var dotGoogle: View
    private lateinit var textGoogleStatus: TextView
    private lateinit var btnSignIn: TextView
    private lateinit var badgeGoogleOk: View

    private lateinit var dotNova: View
    private lateinit var textNovaStatus: TextView
    private lateinit var badgeNovaOk: View
    private lateinit var btnOpenNova: TextView
    private lateinit var cardBatteryTip: View

    private lateinit var textThemeStatus: TextView
    private lateinit var btnThemeSystem: TextView
    private lateinit var btnThemeLight: TextView
    private lateinit var btnThemeDark: TextView

    private lateinit var textFeedSourceStatus: TextView
    private lateinit var btnSourceDiscover: TextView
    private lateinit var btnSourceNews: TextView
    private lateinit var btnSourceNpr: TextView

    private var webConfigured = false

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferences.applyAppCompatNightMode(this)
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        setupContainer = findViewById(R.id.setup_container)
        webPanel = findViewById(R.id.web_panel)
        webToolbarTitle = findViewById(R.id.web_toolbar_title)
        btnToggleClean = findViewById(R.id.btn_toggle_clean)

        dotOverlay = findViewById(R.id.dot_overlay)
        textOverlayStatus = findViewById(R.id.text_overlay_status)
        btnAllowOverlay = findViewById(R.id.btn_allow_overlay)
        badgeOverlayOk = findViewById(R.id.badge_overlay_ok)

        dotGoogle = findViewById(R.id.dot_google)
        textGoogleStatus = findViewById(R.id.text_google_status)
        btnSignIn = findViewById(R.id.btn_sign_in)
        badgeGoogleOk = findViewById(R.id.badge_google_ok)

        dotNova = findViewById(R.id.dot_nova)
        textNovaStatus = findViewById(R.id.text_nova_status)
        badgeNovaOk = findViewById(R.id.badge_nova_ok)
        btnOpenNova = findViewById(R.id.btn_open_nova)
        cardBatteryTip = findViewById(R.id.card_battery_tip)

        btnOpenNova.setOnClickListener {
            val launchIntent = packageManager.getLaunchIntentForPackage(OverlayDiagnostics.NOVA_PACKAGE)
            if (launchIntent != null) {
                runCatching { startActivity(launchIntent) }
            }
        }

        findViewById<View>(R.id.btn_battery_settings).setOnClickListener {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:$packageName")
            )
            runCatching { startActivity(intent) }
        }

        findViewById<View>(R.id.btn_copy_diagnostics).setOnClickListener {
            val summary = OverlayDiagnostics.buildSummary(this)
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("Nova Rediscovery Diagnostics", summary))
            Toast.makeText(this, R.string.diagnostics_copied, Toast.LENGTH_SHORT).show()
        }

        val btnCheckUpdates = findViewById<TextView>(R.id.btn_check_updates)
        btnCheckUpdates.setOnClickListener {
            btnCheckUpdates.isEnabled = false
            btnCheckUpdates.text = getString(R.string.action_checking_updates)
            UpdateChecker.checkLatest(this) { result ->
                if (isFinishing || isDestroyed) return@checkLatest
                btnCheckUpdates.isEnabled = true
                btnCheckUpdates.text = getString(R.string.action_check_updates)
                when (result) {
                    is UpdateChecker.Result.UpdateAvailable -> {
                        val current = UpdateChecker.getCurrentVersionName(this)
                        AlertDialog.Builder(this)
                            .setTitle(R.string.update_dialog_title)
                            .setMessage(getString(R.string.update_dialog_message, result.latestVersion, current))
                            .setPositiveButton(R.string.action_download_update) { _, _ ->
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(result.downloadUrl))
                                runCatching { startActivity(intent) }
                            }
                            .setNegativeButton(R.string.action_later, null)
                            .show()
                    }
                    is UpdateChecker.Result.UpToDate -> {
                        Toast.makeText(
                            this,
                            getString(R.string.update_up_to_date, result.currentVersion),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    is UpdateChecker.Result.Error -> {
                        Toast.makeText(this, R.string.update_error, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        textThemeStatus = findViewById(R.id.text_theme_status)
        btnThemeSystem = findViewById(R.id.btn_theme_system)
        btnThemeLight = findViewById(R.id.btn_theme_light)
        btnThemeDark = findViewById(R.id.btn_theme_dark)

        btnThemeSystem.setOnClickListener { selectThemeMode(ThemeMode.SYSTEM) }
        btnThemeLight.setOnClickListener { selectThemeMode(ThemeMode.LIGHT) }
        btnThemeDark.setOnClickListener { selectThemeMode(ThemeMode.DARK) }

        textFeedSourceStatus = findViewById(R.id.text_feed_source_status)
        btnSourceDiscover = findViewById(R.id.btn_source_discover)
        btnSourceNews = findViewById(R.id.btn_source_news)
        btnSourceNpr = findViewById(R.id.btn_source_npr)

        btnSourceDiscover.setOnClickListener { selectFeedSource(FeedSource.DISCOVER) }
        btnSourceNews.setOnClickListener { selectFeedSource(FeedSource.NEWS) }
        btnSourceNpr.setOnClickListener { selectFeedSource(FeedSource.NPR) }

        val setupContent = findViewById<View>(R.id.setup_content)
        val webToolbar = findViewById<View>(R.id.web_toolbar)
        val swipeRefresh = findViewById<SwipeRefreshLayout>(R.id.main_swipe_refresh)
        val webView = findViewById<WebView>(R.id.main_webview)

        val barsTop = (20 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(setupContent) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val hPad = (20 * resources.displayMetrics.density).toInt()
            val botPad = (18 * resources.displayMetrics.density).toInt()
            v.setPadding(bars.left + hPad, bars.top + barsTop, bars.right + hPad, bars.bottom + botPad)
            insets
        }

        ViewCompat.setOnApplyWindowInsetsListener(webPanel) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val hPad = (14 * resources.displayMetrics.density).toInt()
            val vPad = (10 * resources.displayMetrics.density).toInt()
            webToolbar.setPadding(bars.left + hPad, bars.top + vPad, bars.right + hPad, vPad)
            swipeRefresh.setPadding(bars.left, 0, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }

        webViewController = DiscoverWebViewController(
            context = this,
            webView = webView,
            swipeRefreshLayout = swipeRefresh,
            glassThemeEnabled = true,
            onPageStateChanged = { _, isLoading ->
                if (!isLoading) {
                    updateSetupStatus()
                }
            }
        )

        btnAllowOverlay.setOnClickListener {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            runCatching { startActivity(intent) }
        }

        btnSignIn.setOnClickListener {
            openWebPanel(isSignIn = true)
        }

        findViewById<View>(R.id.btn_preview_feed).setOnClickListener {
            openWebPanel(isSignIn = false)
        }

        findViewById<View>(R.id.btn_web_done).setOnClickListener {
            closeWebPanel()
        }

        btnToggleClean.setOnClickListener {
            val enableClean = !webViewController.glassThemeEnabled
            webViewController.glassThemeEnabled = enableClean
            btnToggleClean.text = getString(
                if (enableClean) R.string.mode_clean_on else R.string.mode_clean_off
            )
            if (enableClean) {
                webViewController.injectGlassTheme()
            } else {
                webView.reload()
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webPanel.visibility == View.VISIBLE) {
                    if (webView.canGoBack()) {
                        webView.goBack()
                    } else {
                        closeWebPanel()
                    }
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        updateSetupStatus()
    }

    private fun openWebPanel(isSignIn: Boolean) {
        if (!webConfigured) {
            webViewController.configure()
            webConfigured = true
        }
        setupContainer.visibility = View.GONE
        webPanel.visibility = View.VISIBLE
        if (isSignIn) {
            webToolbarTitle.text = getString(R.string.preview_title_sign_in)
            btnToggleClean.visibility = View.GONE
            webViewController.loadSignIn()
        } else {
            val source = ThemePreferences.getFeedSource(this)
            val isDiscover = source == FeedSource.DISCOVER
            webToolbarTitle.text = getString(
                when (source) {
                    FeedSource.DISCOVER -> R.string.preview_title_feed
                    FeedSource.NEWS -> R.string.preview_title_news
                    FeedSource.NPR -> R.string.preview_title_npr
                }
            )
            btnToggleClean.visibility = if (isDiscover) View.VISIBLE else View.GONE
            webViewController.glassThemeEnabled = isDiscover
            btnToggleClean.text = getString(R.string.mode_clean_on)
            webViewController.loadFeed()
        }
    }

    private fun closeWebPanel() {
        webViewController.flushCookies()
        webViewController.webView.stopLoading()
        webPanel.visibility = View.GONE
        setupContainer.visibility = View.VISIBLE
        updateSetupStatus()
    }

    override fun onResume() {
        super.onResume()
        if (webConfigured) {
            webViewController.webView.onResume()
        }
        updateSetupStatus()
    }

    override fun onPause() {
        if (webConfigured) {
            webViewController.flushCookies()
            webViewController.webView.onPause()
        }
        super.onPause()
    }

    override fun onDestroy() {
        if (webConfigured) {
            webViewController.destroy()
        }
        super.onDestroy()
    }

    private fun updateSetupStatus() {
        val canDrawOverlays = Settings.canDrawOverlays(this)
        val batteryOk = OverlayDiagnostics.isBatteryUnrestricted(this)
        val signedIn = webViewController.hasGoogleSessionCookie()
        val serviceReady = isServiceDiscoverable(ACTION_LAUNCHER3_OVERLAY) &&
            isServiceDiscoverable(ACTION_NOVA_OVERLAY)
        val snap = OverlayDiagnostics.snapshot(this)
        val hasNovaLaunch = packageManager.getLaunchIntentForPackage(OverlayDiagnostics.NOVA_PACKAGE) != null

        dotOverlay.setBackgroundResource(
            if (canDrawOverlays) R.drawable.status_dot_ok else R.drawable.status_dot_warn
        )
        textOverlayStatus.text = getString(
            if (canDrawOverlays) R.string.step_overlay_ok else R.string.step_overlay_needed
        )
        btnAllowOverlay.visibility = if (canDrawOverlays) View.GONE else View.VISIBLE
        badgeOverlayOk.visibility = if (canDrawOverlays) View.VISIBLE else View.GONE

        updateGoogleRow(signedIn, ThemePreferences.getFeedSource(this))

        cardBatteryTip.visibility = if (batteryOk) View.GONE else View.VISIBLE

        when {
            !serviceReady -> {
                dotNova.setBackgroundResource(R.drawable.status_dot_error)
                textNovaStatus.text = getString(R.string.step_nova_missing)
                badgeNovaOk.visibility = View.GONE
                btnOpenNova.visibility = View.GONE
            }
            !canDrawOverlays -> {
                dotNova.setBackgroundResource(R.drawable.status_dot_neutral)
                textNovaStatus.text = getString(R.string.step_nova_need_overlay)
                badgeNovaOk.visibility = View.GONE
                btnOpenNova.visibility = View.GONE
            }
            snap.lastError.isNotBlank() && !snap.lastAttachOk -> {
                dotNova.setBackgroundResource(R.drawable.status_dot_error)
                textNovaStatus.text = getString(R.string.step_nova_attach_error, snap.lastError)
                badgeNovaOk.visibility = View.GONE
                btnOpenNova.visibility = if (hasNovaLaunch) View.VISIBLE else View.GONE
            }
            snap.lastBindTs == 0L -> {
                dotNova.setBackgroundResource(R.drawable.status_dot_warn)
                textNovaStatus.text = getString(R.string.step_nova_waiting)
                badgeNovaOk.visibility = View.GONE
                btnOpenNova.visibility = if (hasNovaLaunch) View.VISIBLE else View.GONE
            }
            snap.lastAttachTs > 0L && snap.lastAttachOk && snap.lastScrollTs > 0L -> {
                dotNova.setBackgroundResource(R.drawable.status_dot_ok)
                textNovaStatus.text = getString(R.string.step_nova_ok)
                badgeNovaOk.visibility = View.VISIBLE
                btnOpenNova.visibility = View.GONE
            }
            else -> {
                dotNova.setBackgroundResource(R.drawable.status_dot_ok)
                textNovaStatus.text = getString(R.string.step_nova_connected_hint)
                badgeNovaOk.visibility = View.VISIBLE
                btnOpenNova.visibility = View.GONE
            }
        }

        updateThemeSelector()
        updateFeedSourceSelector()
    }

    private fun updateGoogleRow(signedIn: Boolean, source: FeedSource) {
        if (signedIn) {
            dotGoogle.setBackgroundResource(R.drawable.status_dot_ok)
            textGoogleStatus.text = getString(R.string.step_google_ok)
            btnSignIn.visibility = View.GONE
            badgeGoogleOk.visibility = View.VISIBLE
            return
        }
        val requiredForDiscover = source == FeedSource.DISCOVER
        dotGoogle.setBackgroundResource(
            if (requiredForDiscover) R.drawable.status_dot_warn else R.drawable.status_dot_neutral
        )
        textGoogleStatus.text = getString(
            if (requiredForDiscover) R.string.step_google_needed else R.string.step_google_optional
        )
        btnSignIn.setBackgroundResource(
            if (requiredForDiscover) R.drawable.btn_primary_bg else R.drawable.btn_tonal_bg
        )
        btnSignIn.setTextColor(
            getColor(if (requiredForDiscover) R.color.brand_accent_text else R.color.glass_text_primary)
        )
        btnSignIn.visibility = View.VISIBLE
        badgeGoogleOk.visibility = View.GONE
    }

    private fun selectFeedSource(source: FeedSource) {
        if (ThemePreferences.getFeedSource(this) == source) return
        ThemePreferences.setFeedSource(this, source)
        updateFeedSourceSelector()
        updateGoogleRow(webViewController.hasGoogleSessionCookie(), source)
    }

    private fun updateFeedSourceSelector() {
        val source = ThemePreferences.getFeedSource(this)
        textFeedSourceStatus.text = getString(
            when (source) {
                FeedSource.DISCOVER -> R.string.step_feed_source_discover_status
                FeedSource.NEWS -> R.string.step_feed_source_news_status
                FeedSource.NPR -> R.string.step_feed_source_npr_status
            }
        )
        applySegmentSelectedState(btnSourceDiscover, source == FeedSource.DISCOVER)
        applySegmentSelectedState(btnSourceNews, source == FeedSource.NEWS)
        applySegmentSelectedState(btnSourceNpr, source == FeedSource.NPR)
    }

    private fun selectThemeMode(mode: ThemeMode) {
        if (ThemePreferences.getThemeMode(this) == mode) return
        val wasDark = ThemePreferences.isDarkResolved(this)
        ThemePreferences.setThemeMode(this, mode)
        val nowDark = ThemePreferences.isDarkResolved(this)
        ThemePreferences.applyAppCompatNightMode(this)
        if (wasDark != nowDark) {
            recreate()
            return
        }
        updateThemeSelector()
        if (webConfigured) {
            webViewController.applyWebViewTheme()
            webViewController.applySwipeRefreshColors()
        }
    }

    private fun updateThemeSelector() {
        val mode = ThemePreferences.getThemeMode(this)
        val isDarkNow = ThemePreferences.isDarkResolved(this)
        textThemeStatus.text = when (mode) {
            ThemeMode.SYSTEM -> getString(
                if (isDarkNow) R.string.step_theme_system_dark else R.string.step_theme_system_light
            )
            ThemeMode.LIGHT -> getString(R.string.step_theme_light)
            ThemeMode.DARK -> getString(R.string.step_theme_dark)
        }
        applySegmentSelectedState(btnThemeSystem, mode == ThemeMode.SYSTEM)
        applySegmentSelectedState(btnThemeLight, mode == ThemeMode.LIGHT)
        applySegmentSelectedState(btnThemeDark, mode == ThemeMode.DARK)
    }

    private fun applySegmentSelectedState(view: TextView, selected: Boolean) {
        val isDark = ThemePreferences.isDarkResolved(this)
        val rippleColor = Color.parseColor(if (isDark) "#285AA9FF" else "#18167DE7")
        val density = resources.displayMetrics.density
        if (selected) {
            val shape = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 9f * density
                setColor(Color.parseColor(if (isDark) "#2A313D" else "#FFFFFF"))
                setStroke(
                    (1f * density).toInt().coerceAtLeast(1),
                    Color.parseColor(if (isDark) "#3A4352" else "#D0D5DD")
                )
            }
            view.background = RippleDrawable(ColorStateList.valueOf(rippleColor), shape, null)
            view.setTextColor(Color.parseColor(if (isDark) "#F2F4F7" else "#101828"))
            view.elevation = 1.5f * density
        } else {
            val shape = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 9f * density
                setColor(Color.TRANSPARENT)
            }
            view.background = RippleDrawable(ColorStateList.valueOf(rippleColor), shape, null)
            view.setTextColor(Color.parseColor(if (isDark) "#9AA5B4" else "#526071"))
            view.elevation = 0f
        }
    }

    private fun isServiceDiscoverable(action: String): Boolean {
        val intent = Intent(action).apply {
            setPackage(packageName)
            data = Uri.parse("app://$packageName")
        }
        val matches = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentServices(
                intent,
                PackageManager.ResolveInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentServices(intent, 0)
        }
        return matches.isNotEmpty()
    }

    companion object {
        private const val ACTION_LAUNCHER3_OVERLAY = "com.android.launcher3.WINDOW_OVERLAY"
        private const val ACTION_NOVA_OVERLAY = "com.teslacoilsw.launcher.ACTION_OVERLAY"
    }
}
