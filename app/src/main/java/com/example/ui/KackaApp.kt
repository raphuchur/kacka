package com.example.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.service.ContactPickerHelper
import com.example.service.PickedContact
import com.example.ui.screens.ActionsScreen
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SituationEditorSheet

private sealed interface ContactPickerTarget {
    data object EditorSingleContact : ContactPickerTarget
    data class GroupMember(val groupId: Long) : ContactPickerTarget
}

@Composable
fun KackaApp(
    viewModel: KackaViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingContactPickerTarget by remember { mutableStateOf<ContactPickerTarget?>(null) }
    var pickedContactForEditor by remember { mutableStateOf<PickedContact?>(null) }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        viewModel.onPermissionsResult(results)
    }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { activityResult ->
        val target = pendingContactPickerTarget
        pendingContactPickerTarget = null
        if (activityResult.resultCode == Activity.RESULT_OK) {
            val uri = activityResult.data?.data
            if (uri != null) {
                val picked = ContactPickerHelper.resolvePickedPhoneContact(context, uri)
                if (picked != null) {
                    when (target) {
                        ContactPickerTarget.EditorSingleContact -> {
                            pickedContactForEditor = picked
                        }
                        is ContactPickerTarget.GroupMember -> {
                            viewModel.addGroupMember(
                                groupId = target.groupId,
                                displayName = picked.displayName,
                                phoneNumber = picked.phoneNumber
                            )
                        }
                        null -> Unit
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.permissionRequests.collect { request ->
            permissionsLauncher.launch(request.permissions.toTypedArray())
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Handle system Back on secondary tabs cleanly
    BackHandler(enabled = uiState.selectedTab != KackaTab.ACTIONS && !uiState.isEditorOpen) {
        viewModel.selectTab(KackaTab.ACTIONS)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 680.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (uiState.selectedTab == KackaTab.ACTIONS) {
                    ExtendedFloatingActionButton(
                        onClick = { viewModel.openNewSituationEditor() },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(20.dp),
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null
                            )
                        },
                        text = { Text(stringResource(R.string.actions_new_situation)) },
                        modifier = Modifier.testTag("fab_new_situation")
                    )
                }
            },
            bottomBar = {
                if (!useNavigationRail) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            KackaTab.entries.forEach { tab ->
                                val selected = uiState.selectedTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tabLabel(tab)
                                        )
                                    },
                                    label = { Text(tabLabel(tab)) },
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        KackaTab.entries.forEach { tab ->
                            val selected = uiState.selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = { Text(tabLabel(tab)) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 900.dp)
                    ) {
                        when (uiState.selectedTab) {
                            KackaTab.ACTIONS -> {
                                ActionsScreen(
                                    situations = uiState.situations,
                                    dispatchPhase = uiState.dispatchPhase,
                                    updatePhase = uiState.updatePhase,
                                    currentVersionName = uiState.currentVersionName,
                                    onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                                    onStartUpdateDownload = viewModel::startUpdateDownload,
                                    onCancelUpdateDownload = viewModel::cancelUpdateDownload,
                                    onInstallUpdate = viewModel::installDownloadedApk,
                                    onOpenReleaseInBrowser = viewModel::openReleaseInBrowser,
                                    onDismissUpdateBanner = viewModel::dismissUpdateBanner,
                                    onTriggerSituation = viewModel::triggerSituation,
                                    onEditSituation = viewModel::openEditSituationEditor,
                                    onCancelDispatch = viewModel::cancelActiveDispatch,
                                    onDismissBanner = viewModel::dismissDispatchBanner,
                                    onOpenMaps = viewModel::openMapsLink
                                )
                            }
                            KackaTab.GROUPS -> {
                                GroupsScreen(
                                    groups = uiState.groups,
                                    onCreateGroup = { name -> viewModel.createGroup(name) },
                                    onDeleteGroup = viewModel::deleteGroup,
                                    onPickContactForGroup = { groupId ->
                                        pendingContactPickerTarget = ContactPickerTarget.GroupMember(groupId)
                                        contactPickerLauncher.launch(ContactPickerHelper.createPhonePickerIntent())
                                    },
                                    onAddManualMember = viewModel::addGroupMember,
                                    onRemoveMember = viewModel::removeGroupMember
                                )
                            }
                            KackaTab.HISTORY -> {
                                HistoryScreen(
                                    logs = uiState.pingLogs,
                                    onOpenMaps = viewModel::openMapsLink,
                                    onDeleteEntry = viewModel::deleteHistoryEntry,
                                    onClearAll = viewModel::clearHistory
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Situation Editor Bottom Sheet
    if (uiState.isEditorOpen) {
        SituationEditorSheet(
            existing = uiState.editingSituation,
            groups = uiState.groups,
            pickedContactForEditor = pickedContactForEditor,
            onConsumePickedContact = { pickedContactForEditor = null },
            onRequestContactPicker = {
                pendingContactPickerTarget = ContactPickerTarget.EditorSingleContact
                contactPickerLauncher.launch(ContactPickerHelper.createPhonePickerIntent())
            },
            onGoToGroups = { viewModel.selectTab(KackaTab.GROUPS) },
            onSave = { title, subtitle, template, iconKey, colorKey, includeLoc, targetType, singleName, singlePhone, groupId ->
                viewModel.saveSituation(
                    existing = uiState.editingSituation,
                    title = title,
                    subtitle = subtitle,
                    messageTemplate = template,
                    iconKey = iconKey,
                    colorThemeKey = colorKey,
                    includeLocation = includeLoc,
                    targetType = targetType,
                    singleContactName = singleName,
                    singleContactPhone = singlePhone,
                    groupId = groupId
                )
            },
            onDelete = { viewModel.deleteSituation(it) },
            onDismiss = viewModel::closeEditor
        )
    }

    // Contextual Dialogs
    when (val dialog = uiState.dialogState) {
        KackaDialogState.None -> Unit
        is KackaDialogState.MissingRecipient -> {
            AlertDialog(
                onDismissRequest = viewModel::dismissDialog,
                title = { Text(stringResource(R.string.dialog_missing_recipient_title)) },
                text = { Text(stringResource(R.string.dialog_missing_recipient_body)) },
                confirmButton = {
                    Button(
                        onClick = { viewModel.configureMissingRecipient(dialog.situation) },
                        modifier = Modifier.testTag("dialog_configure_recipient_button")
                    ) {
                        Text(stringResource(R.string.dialog_configure_now))
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissDialog) {
                        Text(stringResource(R.string.editor_cancel))
                    }
                }
            )
        }
        is KackaDialogState.SmsFallbackPrompt -> {
            AlertDialog(
                onDismissRequest = viewModel::dismissDialog,
                title = { Text(stringResource(R.string.dialog_sms_fallback_title)) },
                text = {
                    Text("${dialog.reason}\n\n${stringResource(R.string.dialog_sms_fallback_body)}")
                },
                confirmButton = {
                    Button(
                        onClick = viewModel::launchSmsAppFallbackFromDialog,
                        modifier = Modifier.testTag("dialog_open_sms_fallback_button")
                    ) {
                        Text(stringResource(R.string.dialog_open_sms_app))
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissDialog) {
                        Text(stringResource(R.string.editor_cancel))
                    }
                }
            )
        }
        is KackaDialogState.NoLocationPrompt -> {
            AlertDialog(
                onDismissRequest = viewModel::dismissDialog,
                title = { Text(stringResource(R.string.dialog_no_location_title)) },
                text = { Text(stringResource(R.string.dialog_no_location_body)) },
                confirmButton = {
                    Button(
                        onClick = viewModel::retryLocationFromDialog,
                        modifier = Modifier.testTag("dialog_retry_location_button")
                    ) {
                        Text(stringResource(R.string.dialog_retry_location))
                    }
                },
                dismissButton = {
                    Row {
                        TextButton(
                            onClick = viewModel::sendWithoutLocationFromDialog,
                            modifier = Modifier.testTag("dialog_send_without_location_button")
                        ) {
                            Text(stringResource(R.string.dialog_send_without_location))
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        TextButton(onClick = viewModel::dismissDialog) {
                            Text(stringResource(R.string.editor_cancel))
                        }
                    }
                }
            )
        }
        is KackaDialogState.InstallPermissionPrompt -> {
            AlertDialog(
                onDismissRequest = viewModel::dismissDialog,
                title = { Text(stringResource(R.string.update_permission_dialog_title)) },
                text = { Text(stringResource(R.string.update_permission_dialog_body)) },
                confirmButton = {
                    Button(
                        onClick = viewModel::openInstallPermissionSettingsFromDialog,
                        modifier = Modifier.testTag("dialog_open_install_settings_button")
                    ) {
                        Text(stringResource(R.string.update_permission_open_settings))
                    }
                },
                dismissButton = {
                    Row {
                        TextButton(
                            onClick = { viewModel.openReleaseInBrowser(dialog.release.htmlUrl) },
                            modifier = Modifier.testTag("dialog_open_release_browser_button")
                        ) {
                            Text(stringResource(R.string.update_open_browser))
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        TextButton(onClick = viewModel::dismissDialog) {
                            Text(stringResource(R.string.editor_cancel))
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun tabLabel(tab: KackaTab): String = when (tab) {
    KackaTab.ACTIONS -> stringResource(R.string.nav_actions)
    KackaTab.GROUPS -> stringResource(R.string.nav_groups)
    KackaTab.HISTORY -> stringResource(R.string.nav_history)
}

private fun tabIcon(tab: KackaTab, selected: Boolean) = when (tab) {
    KackaTab.ACTIONS -> if (selected) Icons.Rounded.Bolt else Icons.Outlined.Bolt
    KackaTab.GROUPS -> if (selected) Icons.Rounded.Group else Icons.Outlined.Group
    KackaTab.HISTORY -> if (selected) Icons.Rounded.History else Icons.Outlined.History
}
