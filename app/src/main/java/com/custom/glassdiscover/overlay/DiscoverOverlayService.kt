package com.custom.glassdiscover.overlay

import android.animation.ValueAnimator
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.RemoteException
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.webkit.WebView
import android.widget.ProgressBar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.android.launcher3.ILauncherOverlay
import com.android.launcher3.ILauncherOverlayCallback
import com.custom.glassdiscover.BuildConfig
import com.custom.glassdiscover.R
import com.custom.glassdiscover.diagnostics.OverlayDiagnostics
import com.custom.glassdiscover.theme.ThemePreferences
import com.custom.glassdiscover.web.DiscoverWebViewController
import kotlin.math.roundToInt

/**
 * Native Launcher3 / Nova Launcher minus-one (-1) overlay service.
 * Implements com.android.launcher3.ILauncherOverlay without Shizuku, ADB, or Root.
 */
open class DiscoverOverlayService : Service() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var windowManager: WindowManager

    private var rootView: OverlayRootLayout? = null
    private var statusScrim: View? = null
    private var navScrim: View? = null
    private var loadingVeil: View? = null
    private var loadingSpinner: ProgressBar? = null
    private var swipeRefreshLayout: SwipeRefreshLayout? = null
    private var webViewController: DiscoverWebViewController? = null
    private var lastAppliedDark: Boolean? = null
    private var overlayLayoutParams: WindowManager.LayoutParams? = null
    private var onScrollCallback: ((Float) -> Unit)? = null
    private var onStatusCallback: ((Int) -> Unit)? = null

    private var isWindowAttached = false
    private var isInteractive = false
    private var currentProgress = 0f
    private var isDragging = false
    private var reopenOnResume = false
    private var screenWidthPx = 1080
    private var progressAnimator: ValueAnimator? = null
    private var screenOffReceiverRegistered = false

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                mainHandler.post {
                    reopenOnResume = false
                    closeImmediately()
                }
            }
        }
    }

    protected open val binder: IBinder by lazy {
        object : ILauncherOverlay.Stub() {
            override fun startScroll() = handleStartScroll()
            override fun onScroll(progress: Float) = handleOnScroll(progress)
            override fun endScroll() = handleEndScroll()
            override fun windowAttached(
                lp: WindowManager.LayoutParams?,
                cb: ILauncherOverlayCallback?,
                flags: Int
            ) = handleWindowAttached(
                lp = lp,
                scrollCb = cb?.let { c -> { p -> c.overlayScrollChanged(p) } },
                statusCb = cb?.let { c -> { s -> c.overlayStatusChanged(s) } }
            )

            override fun windowAttached2(
                bundle: Bundle?,
                cb: ILauncherOverlayCallback?
            ) = handleWindowAttached2(
                bundle = bundle,
                scrollCb = cb?.let { c -> { p -> c.overlayScrollChanged(p) } },
                statusCb = cb?.let { c -> { s -> c.overlayStatusChanged(s) } }
            )

            override fun windowDetached(isChangingConfigurations: Boolean) =
                handleWindowDetached(isChangingConfigurations)

            override fun closeOverlay(flags: Int) = handleCloseOverlay(flags)
            override fun onPause() = handlePause()
            override fun onResume() = handleResume()
            override fun openOverlay(flags: Int) = handleOpenOverlay(flags)
            override fun requestVoiceDetection(start: Boolean) {}
            override fun getVoiceSearchLanguage(): String = ""
            override fun isVoiceDetectionRunning(): Boolean = false
            override fun hasOverlayContent(): Boolean = true
            override fun unusedMethod() {}
            override fun setActivityState(activityState: Int) = handleSetActivityState(activityState)
            override fun startSearch(data: ByteArray?, bundle: Bundle?): Boolean = false
        }
    }

    protected fun handleStartScroll() {
        OverlayDiagnostics.recordSwipe(this)
        mainHandler.post {
            progressAnimator?.cancel()
            isDragging = true
            setOverlayVisibility(true)
            setOverlayInteractive(true)
        }
    }

    protected fun handleOnScroll(progress: Float) {
        mainHandler.post {
            val clamped = progress.coerceIn(0f, 1f)
            isDragging = true
            if (clamped > 0f) {
                OverlayDiagnostics.recordSwipe(this)
                setOverlayVisibility(true)
                setOverlayInteractive(true)
            }
            applyScrollProgress(clamped, notifyLauncher = true)
        }
    }

    protected fun handleEndScroll() {
        mainHandler.post {
            isDragging = false
            val target = if (currentProgress >= SNAP_OPEN_THRESHOLD) 1f else 0f
            animateToProgress(target)
        }
    }

    protected fun handleWindowAttached(
        lp: WindowManager.LayoutParams?,
        scrollCb: ((Float) -> Unit)?,
        statusCb: ((Int) -> Unit)?
    ) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "windowAttached: token=${lp?.token != null} cb=${scrollCb != null}")
        }
        mainHandler.post {
            attachOverlayWindow(lp, scrollCb, statusCb, method = "windowAttached")
        }
    }

    protected fun handleWindowAttached2(
        bundle: Bundle?,
        scrollCb: ((Float) -> Unit)?,
        statusCb: ((Int) -> Unit)?
    ) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "windowAttached2: keys=${bundle?.keySet()} cb=${scrollCb != null}")
        }
        mainHandler.post {
            val lp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                bundle?.getParcelable(KEY_LAYOUT_PARAMS, WindowManager.LayoutParams::class.java)
            } else {
                @Suppress("DEPRECATION")
                bundle?.getParcelable(KEY_LAYOUT_PARAMS)
            }
            attachOverlayWindow(lp, scrollCb, statusCb, method = "windowAttached2")
        }
    }

    protected fun handleWindowDetached(isChangingConfigurations: Boolean) {
        mainHandler.post {
            detachOverlayWindow(destroyWebView = !isChangingConfigurations)
        }
    }

    protected fun handleCloseOverlay(flags: Int) {
        mainHandler.post {
            isDragging = false
            if (flags == 0) {
                progressAnimator?.cancel()
                applyScrollProgress(0f, notifyLauncher = true)
                setOverlayInteractive(false)
                setOverlayVisibility(false)
            } else {
                animateToProgress(0f)
            }
        }
    }

    protected fun handleOpenOverlay(flags: Int) {
        OverlayDiagnostics.recordSwipe(this)
        mainHandler.post {
            isDragging = false
            setOverlayVisibility(true)
            setOverlayInteractive(true)
            if (flags == 0) {
                progressAnimator?.cancel()
                applyScrollProgress(1f, notifyLauncher = true)
            } else {
                animateToProgress(1f)
            }
        }
    }

    protected fun handlePause() {
        mainHandler.post {
            closeImmediately()
            webViewController?.flushCookies()
            webViewController?.webView?.onPause()
        }
    }

    protected fun handleResume() {
        mainHandler.post {
            webViewController?.webView?.onResume()
            syncThemeIfChanged(forceReload = true)
            if (reopenOnResume) {
                reopenOnResume = false
                setOverlayVisibility(true)
                setOverlayInteractive(true)
                progressAnimator?.cancel()
                applyScrollProgress(1f, notifyLauncher = true)
            }
        }
    }

    protected fun handleSetActivityState(activityState: Int) {
        mainHandler.post {
            val isResumed = (activityState and ACTIVITY_STATE_RESUMED) != 0
            if (isResumed) {
                webViewController?.webView?.onResume()
                syncThemeIfChanged(forceReload = true)
                if (reopenOnResume) {
                    reopenOnResume = false
                    setOverlayVisibility(true)
                    setOverlayInteractive(true)
                    progressAnimator?.cancel()
                    applyScrollProgress(1f, notifyLauncher = true)
                }
            } else {
                closeImmediately()
                webViewController?.flushCookies()
                webViewController?.webView?.onPause()
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        mainHandler.post {
            syncThemeIfChanged(forceReload = true)
        }
    }

    private fun closeImmediately() {
        isDragging = false
        progressAnimator?.cancel()
        applyScrollProgress(0f, notifyLauncher = true)
        setOverlayInteractive(false)
        setOverlayVisibility(false)
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        screenWidthPx = computeScreenWidth()
        if (!screenOffReceiverRegistered) {
            registerReceiver(screenOffReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF))
            screenOffReceiverRegistered = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "onStartCommand: action=${intent?.action} cmp=${intent?.component} extras=${intent?.extras?.keySet()}")
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder {
        val apiVer = intent?.getIntExtra("googleServiceApiVersion", -1) ?: -1
        val cmp = intent?.component?.shortClassName ?: intent?.action ?: "explicit"
        OverlayDiagnostics.recordBind(this, cmp, apiVer)
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "onBind: action=${intent?.action} data=${intent?.data} cmp=${intent?.component} apiVer=$apiVer")
        }
        return binder
    }

    override fun onUnbind(intent: Intent?): Boolean {
        mainHandler.post {
            detachOverlayWindow(destroyWebView = true)
        }
        return false
    }

    override fun onDestroy() {
        if (screenOffReceiverRegistered) {
            try {
                unregisterReceiver(screenOffReceiver)
            } catch (_: Exception) {
                // Already unregistered
            }
            screenOffReceiverRegistered = false
        }
        mainHandler.post {
            detachOverlayWindow(destroyWebView = true)
        }
        super.onDestroy()
    }

    private fun attachOverlayWindow(
        launcherLp: WindowManager.LayoutParams?,
        scrollCb: ((Float) -> Unit)?,
        statusCb: ((Int) -> Unit)?,
        method: String
    ) {
        onScrollCallback = scrollCb
        onStatusCallback = statusCb
        screenWidthPx = computeScreenWidth()

        if (isWindowAttached) {
            OverlayDiagnostics.recordAttachResult(
                this,
                method = method,
                ok = true,
                windowType = windowTypeName(overlayLayoutParams?.type ?: -1)
            )
            notifyStatus(STATUS_ATTACHED)
            return
        }

        val view = rootView ?: inflateOverlayView().also { rootView = it }

        val params = buildWindowLayoutParams(launcherLp)
        val attachError = tryAddView(view, params, launcherLp)
        if (attachError == null) {
            overlayLayoutParams = params
            isWindowAttached = true
            isInteractive = false
            applyScrollProgress(0f, notifyLauncher = false)
            view.visibility = View.INVISIBLE
            applyOverlayThemeColors(ThemePreferences.isDarkResolved(this))
            OverlayDiagnostics.recordAttachResult(
                this,
                method = method,
                ok = true,
                windowType = windowTypeName(params.type)
            )
            notifyStatus(STATUS_ATTACHED)
        } else {
            OverlayDiagnostics.recordAttachResult(
                this,
                method = method,
                ok = false,
                windowType = windowTypeName(params.type),
                error = attachError
            )
            notifyStatus(STATUS_DETACHED)
        }
    }

    private fun windowTypeName(type: Int): String = when (type) {
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY -> "OVERLAY"
        WindowManager.LayoutParams.TYPE_APPLICATION_PANEL -> "PANEL"
        else -> type.toString()
    }

    private fun buildWindowLayoutParams(launcherLp: WindowManager.LayoutParams?): WindowManager.LayoutParams {
        val windowType = if (Settings.canDrawOverlays(this)) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else if (launcherLp?.token != null) {
            WindowManager.LayoutParams.TYPE_APPLICATION_PANEL
        } else {
            WindowManager.LayoutParams.TYPE_APPLICATION_PANEL
        }

        val flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED or
            WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS or
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            windowType,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            token = if (windowType == WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY) null else launcherLp?.token
            gravity = Gravity.TOP or Gravity.START
            title = "GlassDiscoverOverlay"
            windowAnimations = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
            }
        }
    }

    private fun tryAddView(
        view: View,
        params: WindowManager.LayoutParams,
        launcherLp: WindowManager.LayoutParams?
    ): String? {
        return try {
            windowManager.addView(view, params)
            null
        } catch (e: WindowManager.BadTokenException) {
            Log.w(TAG, "TYPE_APPLICATION_PANEL failed with BadTokenException; checking overlay fallback", e)
            if (Settings.canDrawOverlays(this) && params.type != WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY) {
                params.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                params.token = null
                return try {
                    windowManager.addView(view, params)
                    null
                } catch (fallbackError: Exception) {
                    Log.e(TAG, "Fallback TYPE_APPLICATION_OVERLAY attach failed", fallbackError)
                    "${fallbackError.javaClass.simpleName}: ${fallbackError.message}"
                }
            }
            Log.e(TAG, "Unable to attach overlay (token=${launcherLp?.token != null})", e)
            "BadTokenException (token=${launcherLp?.token != null}, canDrawOverlays=${Settings.canDrawOverlays(this)})"
        } catch (e: Exception) {
            Log.e(TAG, "Failed to attach overlay window", e)
            "${e.javaClass.simpleName}: ${e.message}"
        }
    }

    private fun inflateOverlayView(): OverlayRootLayout {
        val inflater = LayoutInflater.from(this)
        val root = inflater.inflate(R.layout.overlay_discover, null) as OverlayRootLayout
        val sScrim = root.findViewById<View>(R.id.overlay_status_scrim)
        val nScrim = root.findViewById<View>(R.id.overlay_nav_scrim)
        val veil = root.findViewById<View>(R.id.overlay_loading_veil)
        val spinner = root.findViewById<ProgressBar>(R.id.overlay_loading_spinner)
        val swipeRefresh = root.findViewById<SwipeRefreshLayout>(R.id.overlay_swipe_refresh)
        val webView = root.findViewById<WebView>(R.id.overlay_webview)

        root.setLayerType(View.LAYER_TYPE_HARDWARE, null)

        // Apply system bar insets inside the feed container so content clears status/nav bars
        ViewCompat.setOnApplyWindowInsetsListener(swipeRefresh) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            sScrim.layoutParams = sScrim.layoutParams.apply { height = bars.top }
            nScrim.layoutParams = nScrim.layoutParams.apply { height = bars.bottom }
            insets
        }

        val controller = DiscoverWebViewController(
            context = this,
            webView = webView,
            swipeRefreshLayout = swipeRefresh,
            glassThemeEnabled = true,
            onOpeningExternalArticle = {
                if (currentProgress > 0.5f) {
                    reopenOnResume = true
                }
            },
            onFeedReadyChanged = { ready ->
                mainHandler.post {
                    updateLoadingVeil(ready)
                }
            }
        )
        rootView = root
        statusScrim = sScrim
        navScrim = nScrim
        loadingVeil = veil
        loadingSpinner = spinner
        swipeRefreshLayout = swipeRefresh
        webViewController = controller

        applyOverlayThemeColors(ThemePreferences.isDarkResolved(this))
        controller.configure()
        controller.loadFeed()

        root.onBackPressed = {
            if (controller.canGoBackInsideFeed()) {
                webView.goBack()
            } else {
                reopenOnResume = false
                animateToProgress(0f)
            }
        }

        var dragStartProgress = 1f
        root.onSwipeCloseStart = {
            progressAnimator?.cancel()
            isDragging = true
            dragStartProgress = currentProgress
        }
        root.onSwipeCloseProgress = { deltaX ->
            val width = if (screenWidthPx > 0) screenWidthPx.toFloat() else computeScreenWidth().toFloat()
            val next = (dragStartProgress + (deltaX / width)).coerceIn(0f, 1f)
            applyScrollProgress(next, notifyLauncher = true)
        }
        root.onSwipeCloseEnd = { deltaX, velocityX ->
            isDragging = false
            val width = if (screenWidthPx > 0) screenWidthPx.toFloat() else computeScreenWidth().toFloat()
            val shouldClose = velocityX < -FLING_CLOSE_VELOCITY || currentProgress < 0.72f || deltaX < -width * 0.25f
            animateToProgress(if (shouldClose) 0f else 1f)
        }

        return root
    }

    private fun applyOverlayThemeColors(isDark: Boolean) {
        lastAppliedDark = isDark
        val bg = Color.parseColor(if (isDark) "#202124" else "#FFFFFF")
        val tint = Color.parseColor(if (isDark) "#8AB4F8" else "#1A73E8")
        rootView?.let { root ->
            root.setBackgroundColor(bg)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val mask = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                    android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                root.windowInsetsController?.setSystemBarsAppearance(if (isDark) 0 else mask, mask)
            }
            @Suppress("DEPRECATION")
            val lightFlags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            @Suppress("DEPRECATION")
            root.systemUiVisibility = if (isDark) {
                root.systemUiVisibility and lightFlags.inv()
            } else {
                root.systemUiVisibility or lightFlags
            }
        }
        val systemIsDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val scrimColor = if (!isDark && systemIsDark) Color.parseColor("#B3202124") else Color.TRANSPARENT
        statusScrim?.setBackgroundColor(scrimColor)
        navScrim?.setBackgroundColor(scrimColor)
        loadingVeil?.setBackgroundColor(bg)
        loadingSpinner?.indeterminateTintList = ColorStateList.valueOf(tint)
        webViewController?.applySwipeRefreshColors()
    }

    private fun syncThemeIfChanged(forceReload: Boolean) {
        val desiredDark = ThemePreferences.isDarkResolved(this)
        val changed = lastAppliedDark != null && lastAppliedDark != desiredDark
        applyOverlayThemeColors(desiredDark)
        if (changed && forceReload) {
            webViewController?.loadFeed()
        } else {
            webViewController?.injectGlassTheme()
        }
    }

    private fun updateLoadingVeil(ready: Boolean) {
        val veil = loadingVeil ?: return
        veil.animate().cancel()
        if (!ready) {
            veil.alpha = 1f
            veil.visibility = View.VISIBLE
        } else if (veil.visibility == View.VISIBLE) {
            veil.animate()
                .alpha(0f)
                .setDuration(160L)
                .withEndAction { veil.visibility = View.GONE }
                .start()
        }
    }

    private fun applyScrollProgress(progress: Float, notifyLauncher: Boolean) {
        currentProgress = progress.coerceIn(0f, 1f)
        val width = if (screenWidthPx > 0) screenWidthPx else computeScreenWidth()

        rootView?.let { root ->
            root.translationX = (currentProgress - 1f) * width
        }

        if (notifyLauncher) {
            notifyScrollChanged(currentProgress)
        }
    }

    private fun animateToProgress(target: Float) {
        progressAnimator?.cancel()
        val start = currentProgress
        val clampedTarget = target.coerceIn(0f, 1f)
        val distance = kotlin.math.abs(clampedTarget - start)
        if (distance < 0.001f) {
            applyScrollProgress(clampedTarget, notifyLauncher = true)
            if (clampedTarget == 0f) {
                setOverlayInteractive(false)
                setOverlayVisibility(false)
            }
            return
        }

        setOverlayVisibility(true)
        if (clampedTarget > 0f) {
            setOverlayInteractive(true)
        }

        val durationMs = (ANIMATION_MAX_DURATION_MS * distance).roundToInt().coerceIn(90, 260)
        progressAnimator = ValueAnimator.ofFloat(start, clampedTarget).apply {
            duration = durationMs.toLong()
            interpolator = FastOutSlowInInterpolator()
            addUpdateListener { animator ->
                val value = animator.animatedValue as Float
                applyScrollProgress(value, notifyLauncher = true)
                if (value == 0f && clampedTarget == 0f) {
                    setOverlayInteractive(false)
                    setOverlayVisibility(false)
                }
            }
            start()
        }
    }

    private fun setOverlayVisibility(visible: Boolean) {
        val target = if (visible) View.VISIBLE else View.INVISIBLE
        if (rootView?.visibility != target) {
            rootView?.visibility = target
        }
    }

    private fun setOverlayInteractive(interactive: Boolean) {
        if (!isWindowAttached || isInteractive == interactive) return
        val params = overlayLayoutParams ?: return
        val view = rootView ?: return

        params.flags = if (interactive) {
            params.flags and (
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                ).inv()
        } else {
            params.flags or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }

        try {
            windowManager.updateViewLayout(view, params)
            isInteractive = interactive
            if (interactive) {
                applyOverlayThemeColors(ThemePreferences.isDarkResolved(this))
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed updating overlay interactivity", e)
        }
    }

    private fun detachOverlayWindow(destroyWebView: Boolean) {
        progressAnimator?.cancel()
        progressAnimator = null

        val view = rootView
        if (isWindowAttached && view != null) {
            try {
                windowManager.removeViewImmediate(view)
            } catch (_: Exception) {
                // Already detached
            }
        }
        isWindowAttached = false
        isInteractive = false
        overlayLayoutParams = null

        if (destroyWebView) {
            webViewController?.destroy()
            webViewController = null
            rootView = null
            statusScrim = null
            navScrim = null
            loadingVeil = null
            loadingSpinner = null
            swipeRefreshLayout = null
            lastAppliedDark = null
        }

        onScrollCallback = null
        onStatusCallback = null
    }

    private fun notifyScrollChanged(progress: Float) {
        try {
            onScrollCallback?.invoke(progress)
        } catch (_: RemoteException) {
            // Launcher disconnected
        }
    }

    private fun notifyStatus(status: Int) {
        try {
            onStatusCallback?.invoke(status)
        } catch (_: RemoteException) {
            // Launcher disconnected
        }
    }

    private fun computeScreenWidth(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windowManager.currentWindowMetrics.bounds.width()
        } else {
            resources.displayMetrics.widthPixels
        }
    }

    companion object {
        private const val TAG = "GlassDiscoverOverlay"
        private const val KEY_LAYOUT_PARAMS = "layout_params"
        private const val STATUS_DETACHED = 0
        private const val STATUS_ATTACHED = 1
        private const val ACTIVITY_STATE_RESUMED = 1 shl 1
        private const val SNAP_OPEN_THRESHOLD = 0.35f
        private const val FLING_CLOSE_VELOCITY = 600f
        private const val ANIMATION_MAX_DURATION_MS = 240
    }
}
