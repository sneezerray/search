package com.sneezerray.search.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.sneezerray.search.ui.theme.SearchBrandColors
import com.sneezerray.search.updates.ReleaseInfo
import com.sneezerray.search.updates.UpdateUiState
import java.util.Locale

@Composable
fun UpdateDialog(
    state: UpdateUiState,
    onUpdateNow: () -> Unit,
    onLater: () -> Unit,
    onRetry: () -> Unit,
    onOpenInstallSettings: () -> Unit,
    onInstallNow: () -> Unit
) {
    if (!isDialogVisible(state)) return

    val release = updateRelease(state)
    Dialog(
        onDismissRequest = {
            if (state !is UpdateUiState.Downloading && state !is UpdateUiState.Verifying) onLater()
        }
    ) {
        Surface(
            shape = BrandShape.Sheet,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth().padding(14.dp)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(BrandTokens.AccentStripeHeight)
                        .background(SearchBrandColors.SignatureBrush)
                )
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(SearchBrandColors.SoftCoolBrush, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = dialogIcon(state),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        Spacer(modifier = Modifier.size(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dialogTitle(state),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = dialogSubtitle(state),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    release?.let { info ->
                        Surface(
                            shape = BrandShape.Tile,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Version ${info.versionName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Build ${info.versionCode}  •  ${formatBytes(info.assetSize)}  •  GitHub release",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        when (state) {
                            is UpdateUiState.Downloading -> {
                                val fraction = if (state.totalBytes > 0L) {
                                    (state.downloadedBytes.toFloat() / state.totalBytes.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    -1f
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (fraction >= 0f) {
                                        LinearProgressIndicator(
                                            progress = fraction,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    } else {
                                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                    }
                                    Text(
                                        text = if (state.totalBytes > 0L) {
                                            "${formatBytes(state.downloadedBytes)} of ${formatBytes(state.totalBytes)}  •  ${(fraction * 100).toInt()}%"
                                        } else {
                                            "${formatBytes(state.downloadedBytes)} downloaded"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            is UpdateUiState.Verifying -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.size(10.dp))
                                    Text(
                                        text = "Checking SHA-256 and APK signature…",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }

                            else -> Unit
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Release notes",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                shape = BrandShape.Tile,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            ) {
                                Text(
                                    text = info.releaseNotes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 220.dp)
                                        .verticalScroll(rememberScrollState())
                                        .padding(14.dp)
                                )
                            }
                        }
                    }

                    if (state is UpdateUiState.Error) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    UpdateDialogActions(
                        state = state,
                        onUpdateNow = onUpdateNow,
                        onLater = onLater,
                        onRetry = onRetry,
                        onOpenInstallSettings = onOpenInstallSettings,
                        onInstallNow = onInstallNow
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdateDialogActions(
    state: UpdateUiState,
    onUpdateNow: () -> Unit,
    onLater: () -> Unit,
    onRetry: () -> Unit,
    onOpenInstallSettings: () -> Unit,
    onInstallNow: () -> Unit
) {
    when (state) {
        is UpdateUiState.Available -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(onClick = onUpdateNow, modifier = Modifier.weight(1f), shape = BrandShape.Pill) {
                    Text("Update Now")
                }
                TextButton(onClick = onLater, modifier = Modifier.weight(1f), shape = BrandShape.Pill) {
                    Text("Later")
                }
            }
        }

        is UpdateUiState.Downloading, is UpdateUiState.Verifying -> {
            OutlinedButton(onClick = onLater, modifier = Modifier.fillMaxWidth(), shape = BrandShape.Pill) {
                Text("Cancel")
            }
        }

        is UpdateUiState.InstallPermissionRequired -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Android needs permission to install updates from outside the Play Store. Enable it for Search, then continue.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(onClick = onOpenInstallSettings, modifier = Modifier.fillMaxWidth(), shape = BrandShape.Pill) {
                    Text("Open install settings")
                }
                OutlinedButton(onClick = onInstallNow, modifier = Modifier.fillMaxWidth(), shape = BrandShape.Pill) {
                    Text("Install now")
                }
                TextButton(onClick = onLater, modifier = Modifier.fillMaxWidth(), shape = BrandShape.Pill) {
                    Text("Later")
                }
            }
        }

        is UpdateUiState.Error -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(onClick = onRetry, modifier = Modifier.weight(1f), shape = BrandShape.Pill) {
                    Text("Retry")
                }
                TextButton(onClick = onLater, modifier = Modifier.weight(1f), shape = BrandShape.Pill) {
                    Text("Close")
                }
            }
        }

        else -> Unit
    }
}

private fun isDialogVisible(state: UpdateUiState): Boolean {
    return when (state) {
        UpdateUiState.Idle -> false
        UpdateUiState.Installing -> false
        is UpdateUiState.Checking -> state.manual
        else -> true
    }
}

private fun updateRelease(state: UpdateUiState): ReleaseInfo? {
    return when (state) {
        is UpdateUiState.Available -> state.release
        is UpdateUiState.Downloading -> state.release
        is UpdateUiState.Verifying -> state.release
        is UpdateUiState.InstallPermissionRequired -> state.release
        is UpdateUiState.Error -> state.release
        else -> null
    }
}

private fun dialogIcon(state: UpdateUiState) = when (state) {
    is UpdateUiState.InstallPermissionRequired -> Icons.Rounded.Security
    is UpdateUiState.Error -> Icons.Rounded.Info
    else -> Icons.Rounded.Download
}

private fun dialogTitle(state: UpdateUiState) = when (state) {
    is UpdateUiState.Available -> "Update available"
    is UpdateUiState.Downloading -> "Downloading update"
    is UpdateUiState.Verifying -> "Verifying update"
    is UpdateUiState.InstallPermissionRequired -> "Allow app installation"
    is UpdateUiState.Error -> "Update failed"
    is UpdateUiState.Checking -> "Checking for updates"
    else -> "Update"
}

private fun dialogSubtitle(state: UpdateUiState) = when (state) {
    is UpdateUiState.Available -> "A newer version is ready on GitHub"
    is UpdateUiState.Downloading -> "Downloaded directly from the GitHub release"
    is UpdateUiState.Verifying -> "Your device will confirm the installer next"
    is UpdateUiState.InstallPermissionRequired -> "One-time Android permission required"
    is UpdateUiState.Error -> "Nothing was installed"
    is UpdateUiState.Checking -> "Contacting GitHub releases"
    else -> "Search Browser"
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kilobytes = bytes / 1024.0
    if (kilobytes < 1024.0) return String.format(Locale.ROOT, "%.0f KB", kilobytes)
    return String.format(Locale.ROOT, "%.1f MB", kilobytes / 1024.0)
}
