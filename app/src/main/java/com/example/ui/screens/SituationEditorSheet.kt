package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.GroupWithMembers
import com.example.data.local.SituationEntity
import com.example.data.local.TargetType
import com.example.service.PickedContact
import com.example.ui.SituationIconCatalog
import com.example.ui.theme.SituationColorPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SituationEditorSheet(
    existing: SituationEntity?,
    groups: List<GroupWithMembers>,
    pickedContactForEditor: PickedContact?,
    onConsumePickedContact: () -> Unit,
    onRequestContactPicker: () -> Unit,
    onGoToGroups: () -> Unit,
    onSave: (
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
    ) -> Unit,
    onDelete: ((SituationEntity) -> Unit)?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var subtitle by remember(existing?.id) { mutableStateOf(existing?.subtitle ?: "") }
    var messageTemplate by remember(existing?.id) {
        mutableStateOf(
            existing?.messageTemplate ?: "Kurzes Update! Hier ist mein Standort: {standort}"
        )
    }
    var includeLocation by remember(existing?.id) {
        mutableStateOf(existing?.includeLocation ?: true)
    }
    var targetType by remember(existing?.id) {
        mutableStateOf(existing?.targetType ?: TargetType.SINGLE_CONTACT)
    }
    var singleName by remember(existing?.id) {
        mutableStateOf(existing?.singleContactName ?: "")
    }
    var singlePhone by remember(existing?.id) {
        mutableStateOf(existing?.singleContactPhone ?: "")
    }
    var selectedGroupId by remember(existing?.id, groups) {
        mutableStateOf(existing?.groupId ?: groups.firstOrNull()?.group?.id)
    }
    var colorKey by remember(existing?.id) {
        mutableStateOf(existing?.colorThemeKey ?: "coral")
    }
    var iconKey by remember(existing?.id) {
        mutableStateOf(existing?.iconKey ?: "location")
    }

    LaunchedEffect(pickedContactForEditor) {
        if (pickedContactForEditor != null) {
            singleName = pickedContactForEditor.displayName
            singlePhone = pickedContactForEditor.phoneNumber
            onConsumePickedContact()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (existing == null) {
                        stringResource(R.string.editor_title_new)
                    } else {
                        stringResource(R.string.editor_title_edit)
                    },
                    style = MaterialTheme.typography.headlineMedium
                )
                if (existing != null && !existing.isBuiltIn && onDelete != null) {
                    TextButton(
                        onClick = { onDelete(existing) },
                        modifier = Modifier.testTag("editor_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.editor_delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.editor_delete),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(R.string.editor_label_title)) },
                placeholder = { Text(stringResource(R.string.editor_placeholder_title)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_title_input")
            )

            OutlinedTextField(
                value = messageTemplate,
                onValueChange = { messageTemplate = it },
                label = { Text(stringResource(R.string.editor_label_message)) },
                supportingText = { Text(stringResource(R.string.editor_helper_message)) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_message_input")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                AssistChip(
                    onClick = {
                        if (!messageTemplate.contains("{standort}", ignoreCase = true)) {
                            messageTemplate = "${messageTemplate.trimEnd()} {standort}"
                        }
                    },
                    label = { Text("+ {standort} einfügen") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("editor_insert_placeholder_chip")
                )
            }

            // GPS Switch
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.editor_label_include_location),
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Switch(
                        checked = includeLocation,
                        onCheckedChange = { includeLocation = it },
                        modifier = Modifier.testTag("editor_location_switch")
                    )
                }
            }

            // Target Type Selector
            Text(
                text = stringResource(R.string.editor_label_target_type),
                style = MaterialTheme.typography.titleSmall
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = targetType == TargetType.SINGLE_CONTACT,
                    onClick = { targetType = TargetType.SINGLE_CONTACT },
                    label = { Text(stringResource(R.string.editor_target_single)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_target_single_chip")
                )
                FilterChip(
                    selected = targetType == TargetType.GROUP,
                    onClick = { targetType = TargetType.GROUP },
                    label = { Text(stringResource(R.string.editor_target_group)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Group,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_target_group_chip")
                )
            }

            if (targetType == TargetType.SINGLE_CONTACT) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRequestContactPicker,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_pick_contact_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Contacts,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.editor_pick_from_contacts))
                        }

                        OutlinedTextField(
                            value = singleName,
                            onValueChange = { singleName = it },
                            label = { Text(stringResource(R.string.editor_contact_name)) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_contact_name_input")
                        )
                        OutlinedTextField(
                            value = singlePhone,
                            onValueChange = { singlePhone = it },
                            label = { Text(stringResource(R.string.editor_contact_phone)) },
                            placeholder = { Text("+49 170 1234567") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_contact_phone_input")
                        )
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.editor_select_group),
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (groups.isEmpty()) {
                            Text(
                                text = stringResource(R.string.editor_no_groups_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onGoToGroups()
                                }
                            ) {
                                Text(stringResource(R.string.groups_new_group))
                            }
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                groups.forEach { groupWithMembers ->
                                    val g = groupWithMembers.group
                                    val count = groupWithMembers.members.size
                                    FilterChip(
                                        selected = selectedGroupId == g.id,
                                        onClick = { selectedGroupId = g.id },
                                        label = { Text("${g.name} ($count)") },
                                        modifier = Modifier.testTag("editor_group_chip_${g.id}")
                                    )
                                }
                            }
                            TextButton(
                                onClick = {
                                    onDismiss()
                                    onGoToGroups()
                                }
                            ) {
                                Text("Gruppenmitglieder verwalten →")
                            }
                        }
                    }
                }
            }

            // Color Palette Picker
            Text(
                text = stringResource(R.string.editor_label_color),
                style = MaterialTheme.typography.titleSmall
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                SituationColorPalette.forEach { swatch ->
                    val selected = colorKey == swatch.key
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(swatch.accent)
                            .clickable { colorKey = swatch.key }
                            .testTag("editor_color_${swatch.key}")
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = swatch.label,
                                tint = swatch.onAccent
                            )
                        }
                    }
                }
            }

            // Icon Picker (shown for custom situations or all)
            Text(
                text = stringResource(R.string.editor_label_icon),
                style = MaterialTheme.typography.titleSmall
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                SituationIconCatalog.forEach { iconSpec ->
                    val selected = iconKey == iconSpec.key
                    Surface(
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        contentColor = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) {
                                MaterialTheme.colorScheme.outline
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { iconKey = iconSpec.key }
                            .testTag("editor_icon_${iconSpec.key}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = iconSpec.icon,
                                contentDescription = iconSpec.label,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("editor_cancel_button")
                ) {
                    Text(stringResource(R.string.editor_cancel))
                }
                Button(
                    onClick = {
                        onSave(
                            title,
                            subtitle,
                            messageTemplate,
                            iconKey,
                            colorKey,
                            includeLocation,
                            targetType,
                            singleName,
                            singlePhone,
                            selectedGroupId
                        )
                    },
                    enabled = title.isNotBlank() && messageTemplate.isNotBlank(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("editor_save_button")
                ) {
                    Text(stringResource(R.string.editor_save))
                }
            }
        }
    }
}
