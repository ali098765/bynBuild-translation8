package com.motarjama.app.core.service

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.motarjama.app.TransparentCaptureActivity
import com.motarjama.app.data.repository.DubbingSessionRepository
import com.motarjama.app.overlay.AppSettings
import com.motarjama.app.overlay.CaptionOverlayView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** Hosts the adopted F-app floating caption window inside the Android audio-translation pipeline. */
class OverlayWidgetService : LifecycleService() {
    companion object {
        val isWidgetActive = MutableStateFlow(false)
        @Volatile private var activeInstance: OverlayWidgetService? = null

        fun appendOutput(text: String) {
            activeInstance?.runOnMain { activeInstance?.captionOverlayOrNull()?.setOutput(text) }
        }
        fun appendInput(text: String) {
            activeInstance?.runOnMain { activeInstance?.captionOverlayOrNull()?.setInput(text) }
        }
        fun clearCaptions() {
            activeInstance?.runOnMain { activeInstance?.captionOverlayOrNull()?.clear() }
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var captionOverlay: CaptionOverlayView? = null
    private var overlayAttached = false

    private fun runOnMain(block: () -> Unit) { mainHandler.post(block) }
    private fun captionOverlayOrNull(): CaptionOverlayView? = captionOverlay

    override fun onCreate() {
        super.onCreate()
        activeInstance = this
        isWidgetActive.value = true

        captionOverlay = CaptionOverlayView(this, AppSettings(this), object : CaptionOverlayView.Callbacks {
            override fun onToggleClicked() {
                if (DubbingSessionRepository.isDubbingRunning.value) {
                    startService(Intent(this@OverlayWidgetService, AudioDubbingForegroundService::class.java).setAction(AudioDubbingForegroundService.ACTION_STOP))
                } else {
                    startActivity(Intent(this@OverlayWidgetService, TransparentCaptureActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
            override fun onClearClicked() {
                captionOverlay?.clear()
                DubbingSessionRepository.clearSubtitle()
            }
            override fun onSettingsClicked() {
                startActivity(Intent(this@OverlayWidgetService, com.motarjama.app.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            override fun onCloseClicked() { stopSelf() }
            override fun onToggleDirectionClicked() { }
            override fun onCaptionModeClicked() { }
            override fun onClickThroughChanged(enabled: Boolean) { }
            override fun onExportClicked() { }
        }).also {
            it.init()
            try {
                it.attach()
                overlayAttached = true
                Log.i("MotarjamaOverlay", "Floating translation window attached")
            } catch (error: Exception) {
                overlayAttached = false
                Log.e("MotarjamaOverlay", "Unable to attach floating translation window", error)
                stopSelf()
            }
        }

        lifecycleScope.launch {
            combine(DubbingSessionRepository.isDubbingRunning, DubbingSessionRepository.connectionStatus) { running, status -> running to status }
                .collect { (running, status) ->
                    captionOverlay?.setRunningState(running)
                    val kind = when {
                        status.contains("connected", true) -> CaptionOverlayView.StatusKind.CONNECTED
                        status.contains("error", true) || status.contains("failed", true) || status.contains("denied", true) -> CaptionOverlayView.StatusKind.ERROR
                        status.contains("connect", true) || status.contains("initial", true) -> CaptionOverlayView.StatusKind.CONNECTING
                        else -> CaptionOverlayView.StatusKind.IDLE
                    }
                    captionOverlay?.setStatus(status, kind)
                }
        }
        lifecycleScope.launch {
            DubbingSessionRepository.isSubtitleOverlayVisible.collect { visible ->
                val overlay = captionOverlay ?: return@collect
                if (visible && !overlayAttached) {
                    overlay.attach()
                    overlayAttached = true
                } else if (!visible && overlayAttached) {
                    overlay.detach()
                    overlayAttached = false
                }
            }
        }
    }

    override fun onDestroy() {
        captionOverlay?.detach()
        captionOverlay = null
        overlayAttached = false
        activeInstance = null
        isWidgetActive.value = false
        super.onDestroy()
    }
}
