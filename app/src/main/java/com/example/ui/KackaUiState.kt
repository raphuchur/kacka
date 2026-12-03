package com.example.ui

import com.example.data.local.GroupWithMembers
import com.example.data.local.PingLogEntity
import com.example.data.local.SituationEntity
import com.example.service.LocationFix
import com.example.service.ReleaseInfo
import com.example.service.SmsRecipient

enum class KackaTab {
    ACTIONS,
    GROUPS,
    HISTORY
}

data class SituationUiModel(
    val entity: SituationEntity,
    val recipientLabel: String,
    val recipientCount: Int,
    val isConfigured: Boolean,
    val groupName: String?
)

sealed interface DispatchPhase {
    data object Idle : DispatchPhase
    data class Locating(val situationId: Long, val title: String) : DispatchPhase
    data class Sending(val situationId: Long, val title: String, val recipientCount: Int) : DispatchPhase
    data class Completed(
        val situationId: Long,
        val title: String,
        val summary: String,
        val mapsUrl: String?
    ) : DispatchPhase
    data class Error(val situationId: Long, val title: String, val reason: String) : DispatchPhase
}

sealed interface UpdatePhase {
    data object Idle : UpdatePhase
    data object Checking : UpdatePhase
    data class Available(val release: ReleaseInfo) : UpdatePhase
    data class Downloading(
        val release: ReleaseInfo,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdatePhase
    data class ReadyToInstall(
        val release: ReleaseInfo,
        val apkFilePath: String
    ) : UpdatePhase
    data class Error(
        val release: ReleaseInfo?,
        val message: String
    ) : UpdatePhase
}

sealed interface KackaDialogState {
    data object None : KackaDialogState
    data class MissingRecipient(val situation: SituationEntity) : KackaDialogState
    data class SmsFallbackPrompt(
        val situation: SituationEntity,
        val recipients: List<SmsRecipient>,
        val messageBody: String,
        val locationFix: LocationFix?,
        val reason: String
    ) : KackaDialogState
    data class NoLocationPrompt(
        val situation: SituationEntity,
        val recipients: List<SmsRecipient>,
        val allowDirectSms: Boolean
    ) : KackaDialogState
    data class InstallPermissionPrompt(
        val release: ReleaseInfo,
        val apkFilePath: String
    ) : KackaDialogState
}

data class PermissionRequestEvent(
    val permissions: List<String>
)

data class KackaUiState(
    val selectedTab: KackaTab = KackaTab.ACTIONS,
    val situations: List<SituationUiModel> = emptyList(),
    val groups: List<GroupWithMembers> = emptyList(),
    val pingLogs: List<PingLogEntity> = emptyList(),
    val dispatchPhase: DispatchPhase = DispatchPhase.Idle,
    val updatePhase: UpdatePhase = UpdatePhase.Idle,
    val currentVersionName: String = "",
    val dialogState: KackaDialogState = KackaDialogState.None,
    val isEditorOpen: Boolean = false,
    val editingSituation: SituationEntity? = null,
    val snackbarMessage: String? = null
)
