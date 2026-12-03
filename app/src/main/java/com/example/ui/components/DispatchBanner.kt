package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.DispatchPhase

@Composable
fun DispatchStatusBanner(
    phase: DispatchPhase,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
    onOpenMaps: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = phase !is DispatchPhase.Idle,
        enter = fadeIn() + expandVertically(
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
        ),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        val containerColor = when (phase) {
            is DispatchPhase.Completed -> MaterialTheme.colorScheme.secondaryContainer
            is DispatchPhase.Error -> MaterialTheme.colorScheme.errorContainer
            else -> MaterialTheme.colorScheme.primaryContainer
        }
        val contentColor = when (phase) {
            is DispatchPhase.Completed -> MaterialTheme.colorScheme.onSecondaryContainer
            is DispatchPhase.Error -> MaterialTheme.colorScheme.onErrorContainer
            else -> MaterialTheme.colorScheme.onPrimaryContainer
        }

        Surface(
            color = containerColor,
            contentColor = contentColor,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dispatch_status_banner")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    when (phase) {
                        is DispatchPhase.Locating, is DispatchPhase.Sending -> {
                            CircularProgressIndicator(
                                strokeWidth = 3.dp,
                                color = contentColor,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        is DispatchPhase.Completed -> {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = stringResource(R.string.actions_status_sent),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        is DispatchPhase.Error -> {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        DispatchPhase.Idle -> Unit
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        val headline = when (phase) {
                            is DispatchPhase.Locating -> phase.title
                            is DispatchPhase.Sending -> phase.title
                            is DispatchPhase.Completed -> phase.title
                            is DispatchPhase.Error -> phase.title
                            DispatchPhase.Idle -> ""
                        }
                        val subtext = when (phase) {
                            is DispatchPhase.Locating -> stringResource(R.string.actions_status_locating)
                            is DispatchPhase.Sending -> "SMS wird an ${phase.recipientCount} Empfänger gesendet…"
                            is DispatchPhase.Completed -> phase.summary
                            is DispatchPhase.Error -> phase.reason
                            DispatchPhase.Idle -> ""
                        }

                        Text(
                            text = headline,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = subtext,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    when (phase) {
                        is DispatchPhase.Locating -> {
                            OutlinedButton(
                                onClick = onCancel,
                                border = BorderStroke(1.5.dp, contentColor),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor),
                                modifier = Modifier.testTag("cancel_dispatch_button")
                            ) {
                                Text(text = stringResource(R.string.actions_cancel_send))
                            }
                        }
                        is DispatchPhase.Completed, is DispatchPhase.Error -> {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("dismiss_banner_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_close)
                                )
                            }
                        }
                        else -> Unit
                    }
                }

                if (phase is DispatchPhase.Completed && phase.mapsUrl != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilledTonalButton(
                            onClick = { onOpenMaps(phase.mapsUrl) },
                            modifier = Modifier.testTag("banner_open_maps_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Map,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.history_open_maps))
                        }
                    }
                }
            }
        }
    }
}
