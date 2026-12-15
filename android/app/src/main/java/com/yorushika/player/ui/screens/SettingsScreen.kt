package com.yorushika.player.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yorushika.player.core.PlayerUiState
import com.yorushika.player.core.ThemePreset

@Composable
fun SettingsScreen(
    state: PlayerUiState,
    onBack: () -> Unit,
    onToggleRememberProgress: (Boolean) -> Unit,
    onCycleSleepTimer: () -> Unit,
    onCyclePlaybackMode: () -> Unit,
    onCyclePortraitDefaultPage: () -> Unit,
    onCycleLyricFontScale: () -> Unit,
    onRefreshMetadata: () -> Unit,
    onSelectTheme: (ThemePreset) -> Unit,
) {
    var themeExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_settings"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "设置",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FontFamily.Serif,
                        fontSize = 23.sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        item {
            SettingsGroup(title = "播放") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "记住播放进度",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "下次打开时从原位置待播，不会自动播放。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = state.rememberProgress,
                        onCheckedChange = onToggleRememberProgress,
                        modifier = Modifier.testTag("settings_remember_progress"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = MaterialTheme.colorScheme.outline,
                            uncheckedBorderColor = Color.Transparent,
                        ),
                    )
                }
                SettingsDivider()
                SettingsNavRow(
                    title = "睡眠定时",
                    subtitle = if (state.sleepTimerMinutes == 0) "未开启" else "${state.sleepTimerMinutes} 分钟后停止",
                    tag = "settings_sleep_timer",
                    onClick = onCycleSleepTimer,
                )
                SettingsDivider()
                SettingsNavRow(
                    title = "默认播放模式",
                    subtitle = state.playbackMode.label,
                    tag = "settings_cycle_mode",
                    onClick = onCyclePlaybackMode,
                )
            }
        }

        item {
            SettingsGroup(title = "歌词与显示") {
                SettingsNavRow(
                    title = "竖屏默认页",
                    subtitle = state.portraitDefaultPage,
                    tag = "settings_portrait_page",
                    onClick = onCyclePortraitDefaultPage,
                )
                SettingsDivider()
                SettingsNavRow(
                    title = "普通歌词字号",
                    subtitle = state.lyricFontScale,
                    tag = "settings_lyric_size",
                    onClick = onCycleLyricFontScale,
                )
            }
        }

        item {
            SettingsGroup(title = "本地曲库") {
                SettingsNavRow(
                    title = "刷新 FLAC 标签与封面",
                    subtitle = "只读已导入副本，不修改音频或歌单。",
                    tag = "settings_refresh_metadata",
                    onClick = onRefreshMetadata,
                )
            }
        }

        item {
            SettingsGroup(title = "外观") {
                SettingsNavRow(
                    title = "主题",
                    subtitle = state.themePreset.label,
                    tag = "settings_theme_entry",
                    onClick = { themeExpanded = !themeExpanded },
                )
                if (themeExpanded) {
                    ThemePreset.entries.forEach { preset ->
                        SettingsDivider()
                        val selected = state.themePreset == preset
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectTheme(preset)
                                    themeExpanded = false
                                }
                                .padding(horizontal = 22.dp, vertical = 13.dp)
                                .testTag("theme_option_${preset.name}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Serif),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = preset.subtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "已选中",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Serif),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 18.dp),
        thickness = 0.8.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
    )
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 15.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
