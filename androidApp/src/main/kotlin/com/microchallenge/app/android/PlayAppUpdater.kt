package com.microchallenge.app.android

import android.content.Context
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.microchallenge.app.platform.AppUpdater
import com.microchallenge.app.platform.UpdateState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Play In-App Updates. Normal releases download in the background (flexible) after the
 * player agrees, then wait for a restart. Releases published with in-app update
 * priority 4 or 5 open Play's full-screen update right away (immediate).
 * Sideloaded and debug installs get no update info from Play, so nothing is shown.
 */
class PlayAppUpdater(context: Context) : AppUpdater {
    private val manager = AppUpdateManagerFactory.create(context.applicationContext)
    private val _state = MutableStateFlow<UpdateState>(UpdateState.None)
    override val state: StateFlow<UpdateState> = _state

    private var info: AppUpdateInfo? = null

    /** Set by MainActivity while it is created; Play's update screens launch through it. */
    var launcher: ActivityResultLauncher<IntentSenderRequest>? = null

    private val listener = InstallStateUpdatedListener { install ->
        _state.value = when (install.installStatus()) {
            InstallStatus.PENDING, InstallStatus.DOWNLOADING -> {
                val total = install.totalBytesToDownload()
                val percent = if (total > 0) (install.bytesDownloaded() * 100 / total).toInt() else 0
                UpdateState.Downloading(percent)
            }
            InstallStatus.DOWNLOADED -> UpdateState.Ready
            InstallStatus.INSTALLED, InstallStatus.CANCELED, InstallStatus.FAILED -> UpdateState.None
            else -> _state.value
        }
    }

    init {
        manager.registerListener(listener)
    }

    override fun check() {
        manager.appUpdateInfo.addOnSuccessListener { update ->
            info = update
            when {
                update.installStatus() == InstallStatus.DOWNLOADED -> _state.value = UpdateState.Ready
                update.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS ->
                    // An immediate update was interrupted (app killed or backgrounded): resume it.
                    launch(update, AppUpdateType.IMMEDIATE)
                update.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE -> {
                    if (update.updatePriority() >= URGENT_PRIORITY && update.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
                        launch(update, AppUpdateType.IMMEDIATE)
                    } else if (update.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) && _state.value !is UpdateState.Downloading) {
                        _state.value = UpdateState.Available()
                    }
                }
                else -> if (_state.value is UpdateState.Available) _state.value = UpdateState.None
            }
        }
        // Not installed from Play, offline, or Play too old: stay quiet.
    }

    override fun start() {
        val update = info ?: return
        if (!launch(update, AppUpdateType.FLEXIBLE)) _state.value = UpdateState.None
    }

    override fun install() {
        manager.completeUpdate()
    }

    private fun launch(update: AppUpdateInfo, type: Int): Boolean {
        val host = launcher ?: return false
        return runCatching {
            manager.startUpdateFlowForResult(update, host, AppUpdateOptions.newBuilder(type).build())
        }.getOrDefault(false)
    }

    private companion object {
        /** Set per release with the Play Developer API (inAppUpdatePriority, 0 to 5). */
        const val URGENT_PRIORITY = 4
    }
}
