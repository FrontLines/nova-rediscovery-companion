package com.teslacoilsw.launcherclientproxy

import android.os.Bundle
import android.os.IBinder
import android.util.Log
import android.view.WindowManager
import com.custom.glassdiscover.diagnostics.OverlayDiagnostics
import com.custom.glassdiscover.overlay.DiscoverOverlayService
import com.google.android.libraries.launcherclient.ILauncherOverlay
import com.google.android.libraries.launcherclient.ILauncherOverlayCallback

/**
 * Exact service component name Nova Launcher binds/starts inside
 * com.teslacoilsw.launcherclientproxy.
 * Uses the com.google.android.libraries.launcherclient.ILauncherOverlay Binder descriptor.
 */
class GoogleOverlayProxyService : DiscoverOverlayService() {

    override val binder: IBinder by lazy {
        object : ILauncherOverlay.Stub() {
            override fun onTransact(
                code: Int,
                data: android.os.Parcel,
                reply: android.os.Parcel?,
                flags: Int
            ): Boolean {
                return try {
                    super.onTransact(code, data, reply, flags)
                } catch (e: SecurityException) {
                    val msg = "Descriptor mismatch on code=$code: ${e.message}"
                    OverlayDiagnostics.recordError(this@GoogleOverlayProxyService, msg)
                    Log.e("GlassDiscoverOverlay", msg)
                    throw e
                }
            }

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
}
