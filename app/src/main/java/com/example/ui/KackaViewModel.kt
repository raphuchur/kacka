package com.example.ui

import android.Manifest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.FriendGroupEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.local.GroupWithMembers
import com.example.data.local.PingLogEntity
import com.example.data.local.PingStatus
import com.example.data.local.SituationEntity
import com.example.data.local.TargetType
import com.example.data.repository.KackaRepository
import com.example.service.LocationFix
import com.example.service.LocationService
import com.example.service.SmsDispatchService
import com.example.service.SmsRecipient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class KackaViewModel(
    private val repository: KackaRepository,
    private val locationService: LocationService,
    private val smsDispatchService: SmsDispatchService
) : ViewModel() {

    private val selectedTab = MutableStateFlow(KackaTab.ACTIONS)
    private val dispatchPhase = MutableStateFlow<DispatchPhase>(DispatchPhase.Idle)
    private val dialogState = MutableStateFlow<KackaDialogState>(KackaDialogState.None)
    private val isEditorOpen = MutableStateFlow(false)
    private val editingSituation = MutableStateFlow<SituationEntity?>(null)
    private val snackbarMessage = MutableStateFlow<String?>(null)

    private val _permissionRequests = MutableSharedFlow<PermissionRequestEvent>(extraBufferCapacity = 1)
    val permissionRequests: SharedFlow<PermissionRequestEvent> = _permissionRequests.asSharedFlow()

    private var pendingSituationAfterPermissions: SituationEntity? = null
    private var pendingRecipientsAfterPermissions: List<SmsRecipient> = emptyList()
    private var dispatchJob: Job? = null

    private data class LocalControlsState(
        val tab: KackaTab,
        val dispatchPhase: DispatchPhase,
        val dialogState: KackaDialogState,
        val isEditorOpen: Boolean,
        val editingSituation: SituationEntity?,
        val snackbarMessage: String?
    )

    private val localControls = combine(
        selectedTab,
        dispatchPhase,
        dialogState,
        isEditorOpen,
        editingSituation
    ) { tab, phase, dialog, editorOpen, editing ->
        LocalControlsState(
            tab = tab,
            dispatchPhase = phase,
            dialogState = dialog,
            isEditorOpen = editorOpen,
            editingSituation = editing,
            snackbarMessage = null
        )
    }.combine(snackbarMessage) { controls, snack ->
        controls.copy(snackbarMessage = snack)
    }

    val uiState: StateFlow<KackaUiState> = combine(
        repository.situations,
        repository.groupsWithMembers,
        repository.pingLogs,
        localControls
    ) { situations, groups, logs, controls ->
        val groupMap = groups.associateBy { it.group.id }
        val situationModels = situations.map { entity ->
            mapSituationToUiModel(entity, groupMap)
        }
        KackaUiState(
            selectedTab = controls.tab,
            situations = situationModels,
            groups = groups,
            pingLogs = logs,
            dispatchPhase = controls.dispatchPhase,
            dialogState = controls.dialogState,
            isEditorOpen = controls.isEditorOpen,
            editingSituation = controls.editingSituation,
            snackbarMessage = controls.snackbarMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = KackaUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureStarterDataSeeded()
        }
    }

    fun selectTab(tab: KackaTab) {
        selectedTab.value = tab
    }

    fun openNewSituationEditor() {
        editingSituation.value = null
        isEditorOpen.value = true
    }

    fun openEditSituationEditor(situation: SituationEntity) {
        editingSituation.value = situation
        isEditorOpen.value = true
    }

    fun closeEditor() {
        isEditorOpen.value = false
        editingSituation.value = null
    }

    fun dismissDialog() {
        dialogState.value = KackaDialogState.None
    }

    fun clearSnackbar() {
        snackbarMessage.value = null
    }

    fun dismissDispatchBanner() {
        if (dispatchPhase.value is DispatchPhase.Completed || dispatchPhase.value is DispatchPhase.Error) {
            dispatchPhase.value = DispatchPhase.Idle
        }
    }

    fun saveSituation(
        existing: SituationEntity?,
        title: String,
        subtitle: String,
        messageTemplate: String,
        iconKey: String,
        colorThemeKey: String,
        includeLocation: Boolean,
        targetType: TargetType,
        singleContactName: String?,
        singleContactPhone: String?,
        groupId: Long?
    ) {
        val cleanedTitle = title.trim()
        val cleanedTemplate = messageTemplate.trim()
        if (cleanedTitle.isBlank() || cleanedTemplate.isBlank()) {
            snackbarMessage.value = "Bitte Titel und SMS-Nachricht ausfüllen."
            return
        }

        val cleanedPhone = singleContactPhone
            ?.let { KackaRepository.normalizePhoneNumber(it) }
            ?.takeIf { it.isNotBlank() }
        val cleanedName = singleContactName?.trim()?.takeIf { it.isNotBlank() }

        val entity = (existing ?: SituationEntity(
            title = cleanedTitle,
            subtitle = subtitle.trim().ifBlank { "Eigene Schnell-Aktion per SMS" },
            messageTemplate = cleanedTemplate,
            iconKey = iconKey,
            colorThemeKey = colorThemeKey,
            includeLocation = includeLocation,
            targetType = targetType
        )).copy(
            title = cleanedTitle,
            subtitle = subtitle.trim().ifBlank {
                if (targetType == TargetType.GROUP) {
                    "Standort & Nachricht an deine Freundesgruppe"
                } else {
                    "Standort & Nachricht an deinen Kontakt"
                }
            },
            messageTemplate = cleanedTemplate,
            iconKey = iconKey,
            colorThemeKey = colorThemeKey,
            includeLocation = includeLocation,
            targetType = targetType,
            singleContactName = if (targetType == TargetType.SINGLE_CONTACT) cleanedName ?: cleanedPhone else null,
            singleContactPhone = if (targetType == TargetType.SINGLE_CONTACT) cleanedPhone else null,
            groupId = if (targetType == TargetType.GROUP) groupId else null
        )

        viewModelScope.launch {
            repository.saveSituation(entity)
            closeEditor()
            snackbarMessage.value = "„$cleanedTitle“ gespeichert."
        }
    }

    fun deleteSituation(situation: SituationEntity) {
        viewModelScope.launch {
            repository.deleteSituation(situation)
            closeEditor()
            snackbarMessage.value = "„${situation.title}“ gelöscht."
        }
    }

    fun createGroup(name: String, iconKey: String = "group") {
        val cleaned = name.trim()
        if (cleaned.isBlank()) return
        viewModelScope.launch {
            repository.createGroup(cleaned, iconKey)
            snackbarMessage.value = "Gruppe „$cleaned“ erstellt."
        }
    }

    fun deleteGroup(group: FriendGroupEntity) {
        viewModelScope.launch {
            repository.deleteGroup(group)
            snackbarMessage.value = "Gruppe „${group.name}“ gelöscht."
        }
    }

    fun addGroupMember(groupId: Long, displayName: String, phoneNumber: String) {
        val cleanedPhone = KackaRepository.normalizePhoneNumber(phoneNumber)
        if (cleanedPhone.isBlank()) {
            snackbarMessage.value = "Bitte eine gültige Telefonnummer eingeben."
            return
        }
        viewModelScope.launch {
            repository.addGroupMember(groupId, displayName, cleanedPhone)
            snackbarMessage.value = "${displayName.ifBlank { cleanedPhone }} hinzugefügt."
        }
    }

    fun removeGroupMember(member: GroupMemberEntity) {
        viewModelScope.launch {
            repository.removeGroupMember(member)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearPingLogs()
            snackbarMessage.value = "Verlauf geleert."
        }
    }

    fun deleteHistoryEntry(id: Long) {
        viewModelScope.launch {
            repository.deletePingLog(id)
        }
    }

    fun openMapsLink(url: String) {
        if (!smsDispatchService.openMapsUrl(url)) {
            snackbarMessage.value = "Google Maps konnte nicht geöffnet werden."
        }
    }

    fun configureMissingRecipient(situation: SituationEntity) {
        dialogState.value = KackaDialogState.None
        if (situation.targetType == TargetType.GROUP && situation.groupId != null) {
            selectedTab.value = KackaTab.GROUPS
        } else {
            openEditSituationEditor(situation)
        }
    }

    fun triggerSituation(situation: SituationEntity) {
        if (dispatchPhase.value is DispatchPhase.Locating || dispatchPhase.value is DispatchPhase.Sending) {
            return
        }

        viewModelScope.launch {
            val recipients = resolveRecipients(situation)
            if (recipients.isEmpty()) {
                dialogState.value = KackaDialogState.MissingRecipient(situation)
                return@launch
            }

            val permissionsToRequest = buildList {
                if (situation.includeLocation && !locationService.hasLocationPermission()) {
                    add(Manifest.permission.ACCESS_FINE_LOCATION)
                    add(Manifest.permission.ACCESS_COARSE_LOCATION)
                }
                if (!smsDispatchService.hasSendSmsPermission()) {
                    add(Manifest.permission.SEND_SMS)
                }
            }

            if (permissionsToRequest.isNotEmpty()) {
                pendingSituationAfterPermissions = situation
                pendingRecipientsAfterPermissions = recipients
                _permissionRequests.tryEmit(PermissionRequestEvent(permissionsToRequest))
            } else {
                startDispatch(
                    situation = situation,
                    recipients = recipients,
                    allowDirectSms = true,
                    skipLocation = false
                )
            }
        }
    }

    fun onPermissionsResult(results: Map<String, Boolean>) {
        val situation = pendingSituationAfterPermissions ?: return
        val recipients = pendingRecipientsAfterPermissions
        pendingSituationAfterPermissions = null
        pendingRecipientsAfterPermissions = emptyList()

        val hasLocation = locationService.hasLocationPermission() ||
            results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val hasSms = smsDispatchService.hasSendSmsPermission() ||
            results[Manifest.permission.SEND_SMS] == true

        if (situation.includeLocation && !hasLocation) {
            dialogState.value = KackaDialogState.NoLocationPrompt(
                situation = situation,
                recipients = recipients,
                allowDirectSms = hasSms
            )
            return
        }

        startDispatch(
            situation = situation,
            recipients = recipients,
            allowDirectSms = hasSms,
            skipLocation = false
        )
    }

    fun retryLocationFromDialog() {
        val current = dialogState.value as? KackaDialogState.NoLocationPrompt ?: return
        dialogState.value = KackaDialogState.None
        if (!locationService.hasLocationPermission()) {
            pendingSituationAfterPermissions = current.situation
            pendingRecipientsAfterPermissions = current.recipients
            _permissionRequests.tryEmit(
                PermissionRequestEvent(
                    listOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            )
        } else {
            startDispatch(
                situation = current.situation,
                recipients = current.recipients,
                allowDirectSms = current.allowDirectSms,
                skipLocation = false
            )
        }
    }

    fun sendWithoutLocationFromDialog() {
        val current = dialogState.value as? KackaDialogState.NoLocationPrompt ?: return
        dialogState.value = KackaDialogState.None
        startDispatch(
            situation = current.situation,
            recipients = current.recipients,
            allowDirectSms = current.allowDirectSms,
            skipLocation = true
        )
    }

    fun cancelActiveDispatch() {
        dispatchJob?.cancel()
        dispatchJob = null
        dispatchPhase.value = DispatchPhase.Idle
        snackbarMessage.value = "Versand abgebrochen."
    }

    fun launchSmsAppFallbackFromDialog() {
        val prompt = dialogState.value as? KackaDialogState.SmsFallbackPrompt ?: return
        dialogState.value = KackaDialogState.None

        val opened = smsDispatchService.openSmsAppFallback(prompt.recipients, prompt.messageBody)
        viewModelScope.launch {
            val summary = formatRecipientSummary(prompt.recipients)
            repository.recordPingLog(
                PingLogEntity(
                    situationTitle = prompt.situation.title,
                    recipientSummary = summary,
                    recipientCount = prompt.recipients.size,
                    messageBody = prompt.messageBody,
                    latitude = prompt.locationFix?.latitude,
                    longitude = prompt.locationFix?.longitude,
                    mapsUrl = prompt.locationFix?.mapsUrl,
                    status = if (opened) PingStatus.FALLBACK_OPENED else PingStatus.FAILED,
                    statusDetail = if (opened) "In SMS-App vorbefüllt geöffnet" else "Keine SMS-App gefunden"
                )
            )
            if (opened) {
                dispatchPhase.value = DispatchPhase.Completed(
                    situationId = prompt.situation.id,
                    title = prompt.situation.title,
                    summary = "SMS-App für $summary geöffnet",
                    mapsUrl = prompt.locationFix?.mapsUrl
                )
            } else {
                dispatchPhase.value = DispatchPhase.Error(
                    situationId = prompt.situation.id,
                    title = prompt.situation.title,
                    reason = "Auf diesem Gerät wurde keine SMS-App gefunden."
                )
            }
        }
    }

    private fun startDispatch(
        situation: SituationEntity,
        recipients: List<SmsRecipient>,
        allowDirectSms: Boolean,
        skipLocation: Boolean
    ) {
        dispatchJob?.cancel()
        dispatchJob = viewModelScope.launch {
            try {
                var locationFix: LocationFix? = null
                if (situation.includeLocation && !skipLocation) {
                    dispatchPhase.value = DispatchPhase.Locating(situation.id, situation.title)
                    val startedAt = System.currentTimeMillis()
                    locationFix = locationService.fetchCurrentLocation()
                    val elapsed = System.currentTimeMillis() - startedAt
                    if (elapsed < 900L) {
                        delay(900L - elapsed)
                    }
                    if (locationFix == null) {
                        dispatchPhase.value = DispatchPhase.Idle
                        dialogState.value = KackaDialogState.NoLocationPrompt(
                            situation = situation,
                            recipients = recipients,
                            allowDirectSms = allowDirectSms
                        )
                        return@launch
                    }
                } else {
                    dispatchPhase.value = DispatchPhase.Locating(situation.id, situation.title)
                    delay(700L)
                }

                val messageBody = SmsDispatchService.buildMessageBody(
                    template = situation.messageTemplate,
                    mapsUrl = locationFix?.mapsUrl
                )

                if (!allowDirectSms || !smsDispatchService.hasSendSmsPermission()) {
                    dispatchPhase.value = DispatchPhase.Idle
                    dialogState.value = KackaDialogState.SmsFallbackPrompt(
                        situation = situation,
                        recipients = recipients,
                        messageBody = messageBody,
                        locationFix = locationFix,
                        reason = "Direkte SMS-Berechtigung wurde nicht erteilt."
                    )
                    return@launch
                }

                dispatchPhase.value = DispatchPhase.Sending(
                    situationId = situation.id,
                    title = situation.title,
                    recipientCount = recipients.size
                )

                val result = smsDispatchService.sendDirectSms(recipients, messageBody)
                val summary = formatRecipientSummary(recipients)

                if (result.sentCount == 0) {
                    repository.recordPingLog(
                        PingLogEntity(
                            situationTitle = situation.title,
                            recipientSummary = summary,
                            recipientCount = recipients.size,
                            messageBody = messageBody,
                            latitude = locationFix?.latitude,
                            longitude = locationFix?.longitude,
                            mapsUrl = locationFix?.mapsUrl,
                            status = PingStatus.FAILED,
                            statusDetail = result.errorDetail ?: "Direktversand nicht möglich"
                        )
                    )
                    dispatchPhase.value = DispatchPhase.Idle
                    dialogState.value = KackaDialogState.SmsFallbackPrompt(
                        situation = situation,
                        recipients = recipients,
                        messageBody = messageBody,
                        locationFix = locationFix,
                        reason = result.errorDetail ?: "Direktversand fehlgeschlagen."
                    )
                    return@launch
                }

                val status = if (result.failedRecipients.isEmpty()) {
                    PingStatus.SENT
                } else {
                    PingStatus.PARTIAL
                }
                val detailText = when (status) {
                    PingStatus.SENT -> if (recipients.size == 1) {
                        "Direkt per SMS an $summary gesendet"
                    } else {
                        "Direkt per SMS an ${result.sentCount} Freunde gesendet"
                    }
                    else -> "${result.sentCount}/${recipients.size} SMS gesendet"
                }

                repository.recordPingLog(
                    PingLogEntity(
                        situationTitle = situation.title,
                        recipientSummary = summary,
                        recipientCount = recipients.size,
                        messageBody = messageBody,
                        latitude = locationFix?.latitude,
                        longitude = locationFix?.longitude,
                        mapsUrl = locationFix?.mapsUrl,
                        status = status,
                        statusDetail = detailText
                    )
                )

                dispatchPhase.value = DispatchPhase.Completed(
                    situationId = situation.id,
                    title = situation.title,
                    summary = detailText,
                    mapsUrl = locationFix?.mapsUrl
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (ex: Exception) {
                dispatchPhase.value = DispatchPhase.Error(
                    situationId = situation.id,
                    title = situation.title,
                    reason = ex.localizedMessage ?: "Unbekannter Fehler beim Versand."
                )
            }
        }
    }

    private suspend fun resolveRecipients(situation: SituationEntity): List<SmsRecipient> {
        return when (situation.targetType) {
            TargetType.SINGLE_CONTACT -> {
                val phone = situation.singleContactPhone?.trim().orEmpty()
                if (phone.isBlank()) {
                    emptyList()
                } else {
                    listOf(
                        SmsRecipient(
                            displayName = situation.singleContactName?.takeIf(String::isNotBlank) ?: phone,
                            phoneNumber = phone
                        )
                    )
                }
            }
            TargetType.GROUP -> {
                val groupId = situation.groupId ?: return emptyList()
                val group = repository.getGroupWithMembers(groupId) ?: return emptyList()
                group.members
                    .filter { it.phoneNumber.isNotBlank() }
                    .map { SmsRecipient(it.displayName, it.phoneNumber) }
            }
        }
    }

    private fun mapSituationToUiModel(
        entity: SituationEntity,
        groupMap: Map<Long, GroupWithMembers>
    ): SituationUiModel {
        return when (entity.targetType) {
            TargetType.SINGLE_CONTACT -> {
                val hasPhone = !entity.singleContactPhone.isNullOrBlank()
                val label = if (hasPhone) {
                    entity.singleContactName?.takeIf(String::isNotBlank) ?: entity.singleContactPhone!!
                } else {
                    "Kontakt wählen"
                }
                SituationUiModel(
                    entity = entity,
                    recipientLabel = label,
                    recipientCount = if (hasPhone) 1 else 0,
                    isConfigured = hasPhone,
                    groupName = null
                )
            }
            TargetType.GROUP -> {
                val group = entity.groupId?.let { groupMap[it] }
                val memberCount = group?.members?.size ?: 0
                val label = when {
                    group == null -> "Gruppe wählen"
                    memberCount == 0 -> "${group.group.name} (leer)"
                    memberCount == 1 -> "${group.group.name} · 1 Person"
                    else -> "${group.group.name} · $memberCount Freunde"
                }
                SituationUiModel(
                    entity = entity,
                    recipientLabel = label,
                    recipientCount = memberCount,
                    isConfigured = memberCount > 0,
                    groupName = group?.group?.name
                )
            }
        }
    }

    private fun formatRecipientSummary(recipients: List<SmsRecipient>): String {
        return when (recipients.size) {
            0 -> "Keine Empfänger"
            1 -> recipients.first().displayName
            2 -> "${recipients[0].displayName} & ${recipients[1].displayName}"
            else -> "${recipients[0].displayName}, ${recipients[1].displayName} +${recipients.size - 2}"
        }
    }

    class Factory(
        private val repository: KackaRepository,
        private val locationService: LocationService,
        private val smsDispatchService: SmsDispatchService
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return KackaViewModel(repository, locationService, smsDispatchService) as T
        }
    }
}
