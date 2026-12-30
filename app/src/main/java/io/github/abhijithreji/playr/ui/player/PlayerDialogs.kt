@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package io.github.abhijithreji.playr.ui.player

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.media3.common.C
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import io.github.abhijithreji.playr.data.LibraryCategory
import io.github.abhijithreji.playr.ui.PlayrAccent
import io.github.abhijithreji.playr.ui.PlayrLine
import io.github.abhijithreji.playr.ui.PlayrMuted
import io.github.abhijithreji.playr.ui.PlayrPanel
import io.github.abhijithreji.playr.ui.PlayrPanelAlt
import io.github.abhijithreji.playr.ui.PlayrText
import java.util.Locale

@Composable
internal fun PlaybackSpeedSelectorDialog(
    speeds: List<Float>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Playback Speed", color = PlayrText, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                speeds.forEachIndexed { index, speed ->
                    val isSelected = index == selectedIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(index) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = PlayrAccent)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(formatSpeedLabel(speed), color = PlayrText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = PlayrAccent)
            }
        },
        containerColor = PlayrPanel
    )
}

@Composable
internal fun AudioAndSubtitleDialog(
    player: ExoPlayer,
    tracks: Tracks?,
    initialTab: Int = 0,
    onLoadExternalSubtitle: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    val audioGroups = remember(tracks) {
        tracks?.groups?.filter { it.type == C.TRACK_TYPE_AUDIO } ?: emptyList()
    }
    val subGroups = remember(tracks) {
        tracks?.groups?.filter { it.type == C.TRACK_TYPE_TEXT } ?: emptyList()
    }
    val isSubDisabled = remember(player.trackSelectionParameters) {
        player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
    }
    val anySubSelected = remember(subGroups) {
        subGroups.any { g -> (0 until g.length).any { g.isTrackSelected(it) } }
    }
    val offSelected = isSubDisabled || !anySubSelected

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Audio", "Subtitles").forEachIndexed { index, label ->
                    val active = selectedTab == index
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (active) PlayrAccent.copy(alpha = 0.2f) else PlayrPanelAlt)
                            .clickable { selectedTab = index }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (active) PlayrAccent else PlayrMuted,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (selectedTab == 0) {
                    if (audioGroups.isEmpty()) {
                        Text("No audio tracks available", color = PlayrMuted)
                    } else {
                        audioGroups.forEachIndexed { groupIndex, group ->
                            for (trackIndex in 0 until group.length) {
                                val format = group.getTrackFormat(trackIndex)
                                val isSelected = group.isTrackSelected(trackIndex)
                                val lang = format.language?.let { Locale.forLanguageTag(it).displayLanguage }
                                val label = format.label?.takeIf { it.isNotBlank() }
                                    ?: lang?.takeIf { it.isNotBlank() }
                                    ?: "Audio Track ${groupIndex + 1}.${trackIndex + 1}"
                                val codecInfo = listOfNotNull(
                                    format.sampleMimeType?.substringAfterLast('/'),
                                    format.channelCount.takeIf { it > 0 }?.let { "${it}ch" }
                                ).joinToString(", ")
                                val display = if (codecInfo.isNotEmpty()) "$label ($codecInfo)" else label

                                TrackRadioRow(label = display, selected = isSelected) {
                                    val builder = player.trackSelectionParameters.buildUpon()
                                    builder.setOverrideForType(
                                        TrackSelectionOverride(group.mediaTrackGroup, listOf(trackIndex))
                                    )
                                    player.trackSelectionParameters = builder.build()
                                    onDismiss()
                                }
                            }
                        }
                    }
                } else {
                    TrackRadioRow(label = "Off", selected = offSelected) {
                        val builder = player.trackSelectionParameters.buildUpon()
                        builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                        player.trackSelectionParameters = builder.build()
                        onDismiss()
                    }
                    subGroups.forEachIndexed { groupIndex, group ->
                        for (trackIndex in 0 until group.length) {
                            val format = group.getTrackFormat(trackIndex)
                            val isSelected = !isSubDisabled && group.isTrackSelected(trackIndex)
                            val lang = format.language?.let { Locale.forLanguageTag(it).displayLanguage }
                            val label = format.label?.takeIf { it.isNotBlank() }
                                ?: lang?.takeIf { it.isNotBlank() }
                                ?: "Subtitle ${groupIndex + 1}.${trackIndex + 1}"

                            TrackRadioRow(label = label, selected = isSelected) {
                                val builder = player.trackSelectionParameters.buildUpon()
                                builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                builder.setOverrideForType(
                                    TrackSelectionOverride(group.mediaTrackGroup, listOf(trackIndex))
                                )
                                player.trackSelectionParameters = builder.build()
                                onDismiss()
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = {
                            onDismiss()
                            onLoadExternalSubtitle()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = PlayrPanelAlt)
                    ) {
                        Text("+ Add external subtitle (.srt / .vtt / .ass)", color = PlayrAccent)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = PlayrAccent)
            }
        },
        containerColor = PlayrPanel
    )
}

@Composable
private fun TrackRadioRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(selectedColor = PlayrAccent)
        )
        Spacer(Modifier.width(12.dp))
        Text(label, color = PlayrText, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun PlayerQuickSettingsDialog(
    speedLabel: String,
    resizeModeLabel: String,
    sleepTimerMinutes: Int,
    autoPlayNext: Boolean,
    keepScreenAwake: Boolean,
    forceSoftwareDecoder: Boolean,
    onOpenSpeed: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onCycleResizeMode: () -> Unit,
    onSleepTimerChange: (Int) -> Unit,
    onAutoPlayNextChange: (Boolean) -> Unit,
    onKeepScreenAwakeChange: (Boolean) -> Unit,
    onToggleSoftwareDecoder: () -> Unit,
    onDismiss: () -> Unit
) {
    val sleepOptions = listOf(0, 15, 30, 45, 60, 90)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(PlayrPanel)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Playback Settings", color = PlayrText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = PlayrMuted)
                }
            }
            HorizontalDivider(color = PlayrLine)
            QuickSettingRow(Icons.Default.Speed, "Playback speed", speedLabel) {
                onDismiss()
                onOpenSpeed()
            }
            QuickSettingRow(Icons.Default.Audiotrack, "Audio track", "Choose language") {
                onDismiss()
                onOpenAudio()
            }
            QuickSettingRow(Icons.Default.Subtitles, "Subtitles", "Built-in or external file") {
                onDismiss()
                onOpenSubtitles()
            }
            QuickSettingRow(Icons.Default.AspectRatio, "Screen fit", resizeModeLabel) {
                onCycleResizeMode()
            }
            QuickSettingRow(
                Icons.Default.Memory,
                "Decoder mode",
                if (forceSoftwareDecoder) "Software (FFmpeg)" else "Auto (Hardware first)"
            ) {
                onToggleSoftwareDecoder()
            }
            HorizontalDivider(color = PlayrLine, modifier = Modifier.padding(vertical = 4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.Bedtime, contentDescription = null, tint = PlayrAccent, modifier = Modifier.size(18.dp))
                Text("Sleep timer", color = PlayrText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                sleepOptions.forEach { mins ->
                    val selected = sleepTimerMinutes == mins
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) PlayrAccent.copy(alpha = 0.22f) else PlayrPanelAlt)
                            .clickable { onSleepTimerChange(mins) }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (mins == 0) "Off" else "${mins}m",
                            color = if (selected) PlayrAccent else PlayrMuted,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            HorizontalDivider(color = PlayrLine, modifier = Modifier.padding(vertical = 6.dp))
            QuickToggleRow("Auto-play next episode", autoPlayNext, onAutoPlayNextChange)
            QuickToggleRow("Keep screen awake", keepScreenAwake, onKeepScreenAwakeChange)
        }
    }
}

@Composable
private fun QuickSettingRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = PlayrAccent, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = PlayrText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(value, color = PlayrMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun QuickToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = PlayrText, style = MaterialTheme.typography.bodyMedium)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = PlayrAccent
            )
        )
    }
}

@Composable
internal fun PlayerMoreActionsDialog(
    onRenameTitle: () -> Unit,
    onRenameCategoryLabel: () -> Unit,
    onCategoryChange: (LibraryCategory) -> Unit,
    onResetCategory: () -> Unit,
    onRefetchMetadata: () -> Unit,
    onSearchMetadata: () -> Unit,
    onMarkSeasonWatched: () -> Unit,
    onOpenExternal: () -> Unit,
    onRemoveFromLibrary: () -> Unit,
    onDeleteFiles: () -> Unit,
    onDismiss: () -> Unit
) {
    var showCategoryMenu by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(PlayrPanel)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 10.dp)
        ) {
            if (!showCategoryMenu) {
                ActionMenuItem(Icons.AutoMirrored.Filled.OpenInNew, "Open in external player") { onDismiss(); onOpenExternal() }
                ActionMenuItem(Icons.Default.CheckCircle, "Mark current season watched") { onDismiss(); onMarkSeasonWatched() }
                ActionMenuItem(Icons.Default.DriveFileRenameOutline, "Rename title") { onDismiss(); onRenameTitle() }
                ActionMenuItem(Icons.Default.DriveFileRenameOutline, "Rename category tag") { onDismiss(); onRenameCategoryLabel() }
                ActionMenuItem(Icons.Default.LocalOffer, "Change category") { showCategoryMenu = true }
                ActionMenuItem(Icons.Default.Refresh, "Re-fetch TMDB metadata") { onDismiss(); onRefetchMetadata() }
                ActionMenuItem(Icons.Default.Search, "Search TMDB manually") { onDismiss(); onSearchMetadata() }
                ActionMenuItem(Icons.Default.VisibilityOff, "Remove from library") { onDismiss(); onRemoveFromLibrary() }
                ActionMenuItem(Icons.Default.Delete, "Delete file from device") { onDismiss(); onDeleteFiles() }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showCategoryMenu = false }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PlayrText)
                    }
                    Text("Select Category", color = PlayrText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                LibraryCategory.entries.forEach { category ->
                    ActionMenuItem(Icons.Default.LocalOffer, "Set ${category.label}") {
                        onCategoryChange(category)
                        onDismiss()
                    }
                }
                ActionMenuItem(Icons.Default.Refresh, "Reset to auto-detected") {
                    onResetCategory()
                    onDismiss()
                }
            }
        }
    }
}

@Composable
private fun ActionMenuItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = PlayrAccent, modifier = Modifier.size(20.dp))
        Text(label, color = PlayrText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
