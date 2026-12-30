package com.example.engine

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.example.BuildConfig
import com.example.model.UpdateChannelMode
import com.example.model.UpdateCheckState
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallException
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallErrorCode
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class UpdateCheckOutcome(
    val state: UpdateCheckState,
    val appUpdateInfo: AppUpdateInfo? = null,
)

class InAppUpdateHelper(private val context: Context) {

    private val appUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(context)
    private var installListener: InstallStateUpdatedListener? = null

    fun currentVersionLabel(): String =
        "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"

    fun registerInstallListener(
        onProgress: (Float, String) -> Unit,
        onDownloaded: () -> Unit,
        onCanceledOrFailed: (String) -> Unit,
    ) {
        unregisterInstallListener()
        val listener = InstallStateUpdatedListener { state ->
            when (state.installStatus()) {
                InstallStatus.PENDING -> {
                    onProgress(0.08f, "Preparing Google Play update download...")
                }
                InstallStatus.DOWNLOADING -> {
                    val total = state.totalBytesToDownload().coerceAtLeast(1L)
                    val downloaded = state.bytesDownloaded().coerceAtLeast(0L)
                    val fraction = (downloaded.toFloat() / total.toFloat()).coerceIn(0.05f, 0.99f)
                    val pct = (fraction * 100).toInt()
                    onProgress(fraction, "Downloading update ($pct%)...")
                }
                InstallStatus.DOWNLOADED -> {
                    onDownloaded()
                }
                InstallStatus.INSTALLING -> {
                    onProgress(1f, "Installing update...")
                }
                InstallStatus.FAILED -> {
                    onCanceledOrFailed("Update download failed (code ${state.installErrorCode()}). Try again on Wi-Fi.")
                }
                InstallStatus.CANCELED -> {
                    onCanceledOrFailed("Update download canceled.")
                }
                else -> Unit
            }
        }
        installListener = listener
        appUpdateManager.registerListener(listener)
    }

    fun unregisterInstallListener() {
        installListener?.let { listener ->
            runCatching { appUpdateManager.unregisterListener(listener) }
        }
        installListener = null
    }

    suspend fun checkForUpdate(preferredChannel: UpdateChannelMode): UpdateCheckOutcome {
        return suspendCancellableCoroutine { cont ->
            appUpdateManager.appUpdateInfo
                .addOnSuccessListener { info ->
                    if (!cont.isActive) return@addOnSuccessListener
                    val outcome = mapAppUpdateInfo(info, preferredChannel)
                    cont.resume(outcome)
                }
                .addOnFailureListener { error ->
                    if (!cont.isActive) return@addOnFailureListener
                    val errorCode = (error as? InstallException)?.errorCode
                    val outcome = when (errorCode) {
                        InstallErrorCode.ERROR_APP_NOT_OWNED,
                        InstallErrorCode.ERROR_PLAY_STORE_NOT_FOUND,
                        InstallErrorCode.ERROR_API_NOT_AVAILABLE -> {
                            UpdateCheckOutcome(
                                state = UpdateCheckState.UpToDate(
                                    versionLabel = currentVersionLabel(),
                                    note = "Running local build ${currentVersionLabel()}. Google Play In-App Updates activate automatically for Play Store installs.",
                                ),
                                appUpdateInfo = null,
                            )
                        }
                        else -> {
                            UpdateCheckOutcome(
                                state = UpdateCheckState.UpToDate(
                                    versionLabel = currentVersionLabel(),
                                    note = "Studio ${currentVersionLabel()} active. Play Store update service unavailable on this sideloaded device.",
                                ),
                                appUpdateInfo = null,
                            )
                        }
                    }
                    cont.resume(outcome)
                }
        }
    }

    private fun mapAppUpdateInfo(
        info: AppUpdateInfo,
        preferredChannel: UpdateChannelMode,
    ): UpdateCheckOutcome {
        if (info.installStatus() == InstallStatus.DOWNLOADED) {
            return UpdateCheckOutcome(
                state = UpdateCheckState.DownloadedReady("Update downloaded and ready to install."),
                appUpdateInfo = info,
            )
        }

        if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
            return UpdateCheckOutcome(
                state = UpdateCheckState.UpdateAvailable(
                    availableVersionCode = info.availableVersionCode(),
                    message = "Update v${info.availableVersionCode()} is in progress — resume install.",
                ),
                appUpdateInfo = info,
            )
        }

        if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE) {
            val preferredType = if (preferredChannel == UpdateChannelMode.IMMEDIATE) {
                AppUpdateType.IMMEDIATE
            } else {
                AppUpdateType.FLEXIBLE
            }
            val canPreferred = info.isUpdateTypeAllowed(preferredType)
            val canFallback = info.isUpdateTypeAllowed(
                if (preferredType == AppUpdateType.IMMEDIATE) AppUpdateType.FLEXIBLE else AppUpdateType.IMMEDIATE
            )
            if (canPreferred || canFallback) {
                return UpdateCheckOutcome(
                    state = UpdateCheckState.UpdateAvailable(
                        availableVersionCode = info.availableVersionCode(),
                        message = "New release available (Build ${info.availableVersionCode()}) via Google Play.",
                    ),
                    appUpdateInfo = info,
                )
            }
        }

        return UpdateCheckOutcome(
            state = UpdateCheckState.UpToDate(
                versionLabel = currentVersionLabel(),
                note = "You are on the latest Vasanth Themes release (${currentVersionLabel()}).",
            ),
            appUpdateInfo = info,
        )
    }

    fun startUpdateFlow(
        info: AppUpdateInfo,
        channel: UpdateChannelMode,
        launcher: ActivityResultLauncher<IntentSenderRequest>,
    ): Result<Boolean> = runCatching {
        val preferredType = if (channel == UpdateChannelMode.IMMEDIATE) {
            AppUpdateType.IMMEDIATE
        } else {
            AppUpdateType.FLEXIBLE
        }
        val selectedType = when {
            info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS &&
                info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
            info.isUpdateTypeAllowed(preferredType) -> preferredType
            info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> AppUpdateType.FLEXIBLE
            info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
            else -> error("No compatible Google Play update flow allowed for this version.")
        }
        val options = AppUpdateOptions.newBuilder(selectedType).build()
        appUpdateManager.startUpdateFlowForResult(info, launcher, options)
    }

    fun completeFlexibleUpdate(): Result<Unit> = runCatching {
        appUpdateManager.completeUpdate()
    }

    fun openPlayStoreListing(): Result<Unit> = runCatching {
        val pkg = context.packageName
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$pkg"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(marketIntent) }
            .recoverCatching { context.startActivity(webIntent) }
            .getOrThrow()
    }
}
