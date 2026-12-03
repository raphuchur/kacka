package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.SituationEntity
import com.example.data.local.TargetType
import com.example.service.ReleaseInfo
import com.example.ui.DispatchPhase
import com.example.ui.SituationUiModel
import com.example.ui.UpdatePhase
import com.example.ui.components.DispatchStatusBanner
import com.example.ui.components.UpdateBanner
import com.example.ui.situationIconForKey
import com.example.ui.theme.tileColorForKey

@Composable
fun ActionsScreen(
    situations: List<SituationUiModel>,
    dispatchPhase: DispatchPhase,
    updatePhase: UpdatePhase,
    currentVersionName: String,
    onCheckForUpdates: () -> Unit,
    onStartUpdateDownload: (ReleaseInfo) -> Unit,
    onCancelUpdateDownload: () -> Unit,
    onInstallUpdate: (ReleaseInfo, String) -> Unit,
    onOpenReleaseInBrowser: (String) -> Unit,
    onDismissUpdateBanner: () -> Unit,
    onTriggerSituation: (SituationEntity) -> Unit,
    onEditSituation: (SituationEntity) -> Unit,
    onCancelDispatch: () -> Unit,
    onDismissBanner: () -> Unit,
    onOpenMaps: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 620.dp) 2 else 1

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("actions_grid")
        ) {
            item(span = { GridItemSpan(columns) }) {
                ActionsHeader(
                    configuredCount = situations.count { it.isConfigured },
                    totalCount = situations.size,
                    currentVersionName = currentVersionName,
                    isCheckingUpdate = updatePhase is UpdatePhase.Checking,
                    hasUpdateBadge = updatePhase is UpdatePhase.Available || updatePhase is UpdatePhase.ReadyToInstall,
                    onCheckForUpdates = onCheckForUpdates
                )
            }

            if (updatePhase is UpdatePhase.Available ||
                updatePhase is UpdatePhase.Downloading ||
                updatePhase is UpdatePhase.ReadyToInstall ||
                updatePhase is UpdatePhase.Error
            ) {
                item(span = { GridItemSpan(columns) }) {
                    UpdateBanner(
                        phase = updatePhase,
                        currentVersion = currentVersionName,
                        onStartDownload = onStartUpdateDownload,
                        onCancelDownload = onCancelUpdateDownload,
                        onInstallReady = onInstallUpdate,
                        onOpenInBrowser = onOpenReleaseInBrowser,
                        onDismiss = onDismissUpdateBanner
                    )
                }
            }

            if (dispatchPhase !is DispatchPhase.Idle) {
                item(span = { GridItemSpan(columns) }) {
                    DispatchStatusBanner(
                        phase = dispatchPhase,
                        onCancel = onCancelDispatch,
                        onDismiss = onDismissBanner,
                        onOpenMaps = onOpenMaps
                    )
                }
            }

            if (situations.isEmpty()) {
                item(span = { GridItemSpan(columns) }) {
                    EmptyActionsCard()
                }
            } else {
                items(
                    items = situations,
                    key = { it.entity.id }
                ) { model ->
                    val isBusy = when (dispatchPhase) {
                        is DispatchPhase.Locating -> dispatchPhase.situationId == model.entity.id
                        is DispatchPhase.Sending -> dispatchPhase.situationId == model.entity.id
                        else -> false
                    }
                    SituationQuickTile(
                        model = model,
                        isBusy = isBusy,
                        onTap = { onTriggerSituation(model.entity) },
                        onEdit = { onEditSituation(model.entity) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionsHeader(
    configuredCount: Int,
    totalCount: Int,
    currentVersionName: String,
    isCheckingUpdate: Boolean,
    hasUpdateBadge: Boolean,
    onCheckForUpdates: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (currentVersionName.isNotBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "v$currentVersionName",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sms,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "$configuredCount/$totalCount bereit",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                IconButton(
                    onClick = onCheckForUpdates,
                    enabled = !isCheckingUpdate,
                    modifier = Modifier.testTag("check_updates_button")
                ) {
                    if (isCheckingUpdate) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdateAlt,
                            contentDescription = stringResource(R.string.update_check_cd),
                            tint = if (hasUpdateBadge) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = stringResource(R.string.actions_header_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SituationQuickTile(
    model: SituationUiModel,
    isBusy: Boolean,
    onTap: () -> Unit,
    onEdit: () -> Unit
) {
    val darkTheme = isSystemInDarkTheme()
    val colorSpec = tileColorForKey(model.entity.colorThemeKey)
    val iconSpec = situationIconForKey(model.entity.iconKey)
    val badgeBg = if (darkTheme) colorSpec.badgeBgDark else colorSpec.badgeBgLight
    val accentText = if (darkTheme) colorSpec.accentSoftDark else colorSpec.accentSoftLight

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tileScale"
    )

    Surface(
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = colorSpec.accent),
                onClick = onTap
            )
            .testTag("situation_card_${model.entity.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Clean, subtly playful emoji squircle badge
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .size(54.dp)
                        .semantics { contentDescription = iconSpec.label }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = iconSpec.emoji,
                            fontSize = 26.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = badgeBg,
                            contentColor = accentText,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = if (model.entity.includeLocation) {
                                        stringResource(R.string.actions_gps_badge)
                                    } else {
                                        stringResource(R.string.actions_no_gps_badge)
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = model.entity.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = model.entity.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_situation_${model.entity.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.actions_edit_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = when {
                            !model.isConfigured -> Icons.Rounded.WarningAmber
                            model.entity.targetType == TargetType.GROUP -> Icons.Rounded.Group
                            else -> Icons.Rounded.Person
                        },
                        contentDescription = null,
                        tint = if (model.isConfigured) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = model.recipientLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (model.isConfigured) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Surface(
                    color = if (model.isConfigured) {
                        colorSpec.accent
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (model.isConfigured) {
                        colorSpec.onAccent
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = if (model.isConfigured) {
                                Icons.AutoMirrored.Rounded.Send
                            } else {
                                Icons.Rounded.Edit
                            },
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isBusy -> "Läuft…"
                                model.isConfigured -> stringResource(R.string.actions_tap_to_send)
                                else -> stringResource(R.string.actions_setup_recipient)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyActionsCard() {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Sms,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.actions_empty_title),
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.actions_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
