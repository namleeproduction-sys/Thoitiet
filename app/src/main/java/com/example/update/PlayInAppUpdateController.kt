package com.example.update

import android.content.Context
import android.content.IntentSender
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed interface PlayCheckOutcome {
    data class Available(
        val appUpdateInfo: AppUpdateInfo,
        val availableVersionCode: Int,
        val isImmediateRecommended: Boolean
    ) : PlayCheckOutcome

    data object AlreadyDownloaded : PlayCheckOutcome
    data object UpToDate : PlayCheckOutcome
    data class Unavailable(val reason: String) : PlayCheckOutcome
}

/**
 * Manages official Google Play In-App Updates (Flexible & Immediate flows).
 * Falls back gracefully when the app is sideloaded outside Google Play.
 */
class PlayInAppUpdateController(
    context: Context,
    private val onDownloadProgress: (Float) -> Unit,
    private val onDownloadedReady: () -> Unit,
    private val onInstallFailed: (String) -> Unit
) {
    private val appUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(context.applicationContext)
    private var latestUpdateInfo: AppUpdateInfo? = null
    private var listenerRegistered = false

    private val installStateListener = InstallStateUpdatedListener { state ->
        when (state.installStatus()) {
            InstallStatus.DOWNLOADING -> {
                val total = state.totalBytesToDownload()
                val progress = if (total > 0L) {
                    (state.bytesDownloaded().toFloat() / total.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                onDownloadProgress(progress)
            }
            InstallStatus.DOWNLOADED -> {
                onDownloadedReady()
            }
            InstallStatus.FAILED -> {
                onInstallFailed("Quá trình tải bản cập nhật Google Play bị gián đoạn. Vui lòng thử lại.")
            }
            else -> Unit
        }
    }

    fun registerListener() {
        if (!listenerRegistered) {
            runCatching {
                appUpdateManager.registerListener(installStateListener)
                listenerRegistered = true
            }
        }
    }

    fun unregisterListener() {
        if (listenerRegistered) {
            runCatching {
                appUpdateManager.unregisterListener(installStateListener)
            }
            listenerRegistered = false
        }
    }

    suspend fun checkForUpdate(): PlayCheckOutcome = suspendCancellableCoroutine { cont ->
        val task = runCatching { appUpdateManager.appUpdateInfo }.getOrNull()
        if (task == null) {
            if (cont.isActive) {
                cont.resume(PlayCheckOutcome.Unavailable("Google Play chưa khả dụng trên thiết bị này."))
            }
            return@suspendCancellableCoroutine
        }

        task.addOnSuccessListener { info ->
            latestUpdateInfo = info
            if (!cont.isActive) return@addOnSuccessListener
            when {
                info.installStatus() == InstallStatus.DOWNLOADED -> {
                    cont.resume(PlayCheckOutcome.AlreadyDownloaded)
                }
                info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE -> {
                    val immediateAllowed = info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
                    val flexibleAllowed = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
                    if (immediateAllowed || flexibleAllowed) {
                        val preferImmediate = info.updatePriority() >= 4 && immediateAllowed
                        cont.resume(
                            PlayCheckOutcome.Available(
                                appUpdateInfo = info,
                                availableVersionCode = info.availableVersionCode(),
                                isImmediateRecommended = preferImmediate
                            )
                        )
                    } else {
                        cont.resume(PlayCheckOutcome.UpToDate)
                    }
                }
                else -> {
                    cont.resume(PlayCheckOutcome.UpToDate)
                }
            }
        }.addOnFailureListener { err ->
            if (!cont.isActive) return@addOnFailureListener
            cont.resume(
                PlayCheckOutcome.Unavailable(
                    err.localizedMessage ?: "Ứng dụng hiện không cài đặt từ Google Play."
                )
            )
        }
    }

    fun startUpdateFlow(
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        preferImmediate: Boolean = false
    ): Boolean {
        val info = latestUpdateInfo ?: return false
        val updateType = when {
            preferImmediate && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
            info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> AppUpdateType.FLEXIBLE
            info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
            else -> return false
        }
        registerListener()
        return try {
            appUpdateManager.startUpdateFlowForResult(
                info,
                launcher,
                AppUpdateOptions.newBuilder(updateType).build()
            )
        } catch (_: IntentSender.SendIntentException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun resumeStalledUpdateIfNeeded(launcher: ActivityResultLauncher<IntentSenderRequest>) {
        runCatching {
            appUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
                latestUpdateInfo = info
                when {
                    info.installStatus() == InstallStatus.DOWNLOADED -> {
                        onDownloadedReady()
                    }
                    info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> {
                        runCatching {
                            appUpdateManager.startUpdateFlowForResult(
                                info,
                                launcher,
                                AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build()
                            )
                        }
                    }
                }
            }
        }
    }

    fun completeFlexibleUpdate() {
        runCatching {
            appUpdateManager.completeUpdate()
        }
    }
}
