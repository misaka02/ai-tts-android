package com.aitts.engine.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aitts.engine.data.ConfigDataStore
import com.aitts.engine.data.GlobalSettings
import com.aitts.engine.service.FloatingSubtitleManager
import com.aitts.engine.service.ScreenColorSampler
import com.aitts.engine.ui.material.GoogleMaterialTokens
import com.aitts.engine.ui.pulse.theme.PulseTokens

/**
 * 悬浮字幕定制面板的主题色调桥接器，支持在 Google Material 与 Pulse 等多套主题间动态自适应
 */
data class FloatingCustomizerColors(
    val primary: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val dividerColor: Color,
    val chipContainer: Color,
    val chipSelectedContainer: Color,
    val chipSelectedText: Color,
    val chipUnselectedText: Color,
    val switchTrackColor: Color
)

@Composable
fun resolveCustomizerColors(settings: GlobalSettings): FloatingCustomizerColors {
    return if (settings.appUiStyle == "MATERIAL") {
        val systemInDark = isSystemInDarkTheme()
        val isDark = when (settings.appThemeMode.uppercase()) {
            "DARK" -> true
            "LIGHT" -> false
            else -> systemInDark
        }
        val google = GoogleMaterialTokens.resolve(isDark)
        FloatingCustomizerColors(
            primary = google.primary,
            cardBackground = google.surfaceContainerHigh,
            cardBorder = google.outlineSubtle,
            textPrimary = google.textPrimary,
            textSecondary = google.textSecondary,
            dividerColor = google.outlineSubtle,
            chipContainer = google.surfaceContainer,
            chipSelectedContainer = google.primaryContainer,
            chipSelectedText = google.onPrimaryContainer,
            chipUnselectedText = google.textSecondary,
            switchTrackColor = google.surfaceContainerHighest
        )
    } else {
        val pulse = PulseTokens.resolveDynamicColors(
            palette = settings.appThemePalette,
            isAmoledPureBlack = settings.isAmoledPureBlack,
            themeMode = settings.appThemeMode
        )
        FloatingCustomizerColors(
            primary = pulse.primary,
            cardBackground = pulse.surfaceElevated,
            cardBorder = Color(0xFF1E293B),
            textPrimary = pulse.textPrimary,
            textSecondary = pulse.textSecondary,
            dividerColor = Color(0xFF1E293B),
            chipContainer = pulse.surfaceDark,
            chipSelectedContainer = pulse.primary.copy(alpha = 0.22f),
            chipSelectedText = pulse.primary,
            chipUnselectedText = pulse.textSecondary,
            switchTrackColor = pulse.surfaceElevated
        )
    }
}

/**
 * 前台小说悬浮文字个性化定制面板：
 * 1. 实时排版预览（支持模拟白天书页与夜间暗底）；
 * 2. 背景风格预设（自动自适应 / 深色半透 / 浅色半透 / 完全透明 / 羊皮纸褐 / 纯黑夜间）；
 * 3. 常见阅读器书页底色预设（纯白纸张 / 米黄纸张 / 豆沙绿 / 水墨灰 / 夜间暗底 / 自动识别）；
 * 4. 背景透明度调节 (0% ~ 100%) 与字体大小调节 (11sp ~ 24sp)；
 * 5. 文字颜色与对齐方式、默认折叠行数；
 * 6. 悬浮窗物理锁定、播放状态图标、边缘对比度增强与屏幕采样自适应。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FloatingSubtitleCustomizer(
    settings: GlobalSettings,
    configDataStore: ConfigDataStore,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = resolveCustomizerColors(settings)
    val primaryColor = colors.primary
    var simulatedDark by remember { mutableStateOf(false) }

    fun updateAndApply(newSettings: GlobalSettings) {
        configDataStore.updateSettings(newSettings)
        FloatingSubtitleManager.getInstance(context).applySettings(newSettings)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ==================== 1. 所见即所得排版预览 (Live Preview) ====================
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = colors.cardBackground),
            border = BorderStroke(1.dp, colors.cardBorder),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Preview,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "排版效果实时预览",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }

                    // 模拟书页底色切换
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = !simulatedDark,
                            onClick = { simulatedDark = false },
                            label = { Text("白天纸张", fontSize = 11.sp) },
                            modifier = Modifier.height(28.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.chipContainer,
                                labelColor = colors.chipUnselectedText,
                                selectedContainerColor = colors.chipSelectedContainer,
                                selectedLabelColor = colors.chipSelectedText
                            )
                        )
                        FilterChip(
                            selected = simulatedDark,
                            onClick = { simulatedDark = true },
                            label = { Text("夜间暗底", fontSize = 11.sp) },
                            modifier = Modifier.height(28.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.chipContainer,
                                labelColor = colors.chipUnselectedText,
                                selectedContainerColor = colors.chipSelectedContainer,
                                selectedLabelColor = colors.chipSelectedText
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 模拟壁纸/书本背景底板
                val canvasBg = if (simulatedDark) Color(0xFF12141A) else Color(0xFFF7F3E9)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(canvasBg)
                        .border(1.dp, if (simulatedDark) Color(0xFF262933) else Color(0xFFE2DDD1), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // 底层模拟小说段落文字 (让用户直观感受浮窗透底与自适应对比度)
                    Text(
                        text = if (simulatedDark)
                            "【章节试读】夜色如墨，长风卷起千堆雪。剑气如霜，破空而至。万籁俱寂之中，忽闻孤鹜长鸣，声震九天。"
                        else
                            "【章节试读】江南春色正浓，微风拂过水面泛起涟漪。两岸垂柳依依，落英缤纷。书生驻足桥头，忽闻远处琴声悠扬。",
                        color = if (simulatedDark) Color(0xFF333846) else Color(0xFFD4CDC1),
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    )

                    // 浮窗计算
                    val isNovelPresetActive = settings.floatingSubtitleNovelPreset != "AUTO"
                    val isAdaptiveDark = when (settings.floatingSubtitleNovelPreset) {
                        "WHITE", "PARCHMENT", "GREEN", "INK_GREY" -> false
                        "NIGHT" -> true
                        else -> when (settings.floatingSubtitleBgStyle) {
                            "AUTO_ADAPTIVE" -> simulatedDark
                            "LIGHT_FROST" -> false
                            "DARK_FROST", "AMOLED_BLACK" -> true
                            "PARCHMENT" -> false
                            else -> simulatedDark
                        }
                    }

                    val previewBgColor = when (settings.floatingSubtitleNovelPreset) {
                        "WHITE" -> Color.White.copy(alpha = settings.floatingSubtitleOpacity)
                        "PARCHMENT" -> Color(0xFFF6EED8).copy(alpha = settings.floatingSubtitleOpacity)
                        "GREEN" -> Color(0xFFD3E7D5).copy(alpha = settings.floatingSubtitleOpacity)
                        "INK_GREY" -> Color(0xFFE2E8F0).copy(alpha = settings.floatingSubtitleOpacity)
                        "NIGHT" -> Color(0xFF121316).copy(alpha = settings.floatingSubtitleOpacity)
                        else -> when (settings.floatingSubtitleBgStyle) {
                            "PURE_TRANSPARENT" -> Color.Transparent
                            "AUTO_ADAPTIVE" -> if (isAdaptiveDark) Color(0xFF181A20).copy(alpha = settings.floatingSubtitleOpacity) else Color(0xFFFFFFFF).copy(alpha = settings.floatingSubtitleOpacity)
                            "LIGHT_FROST" -> Color(0xFFF8FAFC).copy(alpha = settings.floatingSubtitleOpacity)
                            "PARCHMENT" -> Color(0xFF2B231D).copy(alpha = settings.floatingSubtitleOpacity)
                            "AMOLED_BLACK" -> Color(0xFF000000).copy(alpha = settings.floatingSubtitleOpacity)
                            else -> Color(0xFF181A20).copy(alpha = settings.floatingSubtitleOpacity)
                        }
                    }

                    val previewStrokeColor = when (settings.floatingSubtitleNovelPreset) {
                        "WHITE" -> Color(0xFF0F172A).copy(alpha = settings.floatingSubtitleOpacity * 0.22f)
                        "PARCHMENT" -> Color(0xFFB48C5A).copy(alpha = settings.floatingSubtitleOpacity * 0.35f)
                        "GREEN" -> Color(0xFF5AA06E).copy(alpha = settings.floatingSubtitleOpacity * 0.35f)
                        "INK_GREY" -> Color(0xFF64748B).copy(alpha = settings.floatingSubtitleOpacity * 0.25f)
                        "NIGHT" -> Color.White.copy(alpha = settings.floatingSubtitleOpacity * 0.35f)
                        else -> when (settings.floatingSubtitleBgStyle) {
                            "PURE_TRANSPARENT" -> Color.Transparent
                            "AUTO_ADAPTIVE" -> if (isAdaptiveDark) Color.White.copy(alpha = settings.floatingSubtitleOpacity * 0.35f) else Color(0xFF0F172A).copy(alpha = settings.floatingSubtitleOpacity * 0.25f)
                            "LIGHT_FROST" -> Color(0xFF0F172A).copy(alpha = settings.floatingSubtitleOpacity * 0.25f)
                            "PARCHMENT" -> Color(0xFFFFD54F).copy(alpha = settings.floatingSubtitleOpacity * 0.4f)
                            else -> Color.White.copy(alpha = settings.floatingSubtitleOpacity * 0.35f)
                        }
                    }

                    val previewTextColor = when (settings.floatingSubtitleNovelPreset) {
                        "WHITE" -> Color(0xFF0F172A)
                        "PARCHMENT" -> Color(0xFF382314)
                        "GREEN" -> Color(0xFF123524)
                        "INK_GREY" -> Color.Black
                        "NIGHT" -> Color(0xFFF5F5F7)
                        else -> if (settings.floatingSubtitleBgStyle == "AUTO_ADAPTIVE" || settings.floatingSubtitleBgStyle == "LIGHT_FROST") {
                            if (!isAdaptiveDark && settings.floatingSubtitleTextColor.equals("#F5F5F7", ignoreCase = true)) {
                                Color(0xFF0F172A)
                            } else if (isAdaptiveDark && settings.floatingSubtitleTextColor.equals("#0F172A", ignoreCase = true)) {
                                Color(0xFFF5F5F7)
                            } else {
                                try {
                                    Color(android.graphics.Color.parseColor(settings.floatingSubtitleTextColor))
                                } catch (e: Exception) {
                                    if (isAdaptiveDark) Color(0xFFF5F5F7) else Color(0xFF0F172A)
                                }
                            }
                        } else {
                            try {
                                Color(android.graphics.Color.parseColor(settings.floatingSubtitleTextColor))
                            } catch (e: Exception) {
                                Color(0xFFF5F5F7)
                            }
                        }
                    }

                    val previewCloseColor = if (!isAdaptiveDark && (!isNovelPresetActive && (settings.floatingSubtitleBgStyle == "AUTO_ADAPTIVE" || settings.floatingSubtitleBgStyle == "LIGHT_FROST") || settings.floatingSubtitleNovelPreset in listOf("WHITE", "PARCHMENT", "GREEN", "INK_GREY"))) {
                        Color(0xFF475569)
                    } else if (!isNovelPresetActive && settings.floatingSubtitleBgStyle == "PARCHMENT") {
                        Color(0xFFD7CCC8)
                    } else {
                        Color(0xFFB0B5C5)
                    }

                    val previewTextAlign = if (settings.floatingSubtitleAlignment == "CENTER") TextAlign.Center else TextAlign.Start

                    Row(
                        modifier = Modifier
                            .fillMaxWidth(0.96f)
                            .shadow(
                                elevation = if (settings.floatingSubtitleBgStyle == "PURE_TRANSPARENT") 0.dp else 4.dp,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .background(previewBgColor)
                            .border(1.dp, previewStrokeColor, RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (settings.floatingSubtitleShowIcon) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = previewTextColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Text(
                            text = "正在朗读：日出江花红胜火，春来江水绿如蓝。能不忆江南？",
                            color = previewTextColor,
                            fontSize = settings.floatingSubtitleFontSize.sp,
                            maxLines = settings.floatingSubtitleMaxLines,
                            textAlign = previewTextAlign,
                            lineHeight = (settings.floatingSubtitleFontSize * 1.35).sp,
                            modifier = Modifier.weight(1f)
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            tint = previewCloseColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // ==================== 2. 背景风格预设 ====================
        Column {
            Text(
                text = "悬浮窗背景风格",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))

            val bgStyles = listOf(
                "AUTO_ADAPTIVE" to "自动自适应",
                "DARK_FROST" to "深色半透",
                "LIGHT_FROST" to "浅色半透",
                "PURE_TRANSPARENT" to "完全透明",
                "PARCHMENT" to "羊皮纸褐",
                "AMOLED_BLACK" to "纯黑夜间"
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                bgStyles.forEach { (styleKey, styleName) ->
                    val isSelected = settings.floatingSubtitleBgStyle == styleKey
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            val nextOpacity = if (styleKey == "PURE_TRANSPARENT") 0.0f else if (settings.floatingSubtitleOpacity == 0f) 0.90f else settings.floatingSubtitleOpacity
                            updateAndApply(settings.copy(floatingSubtitleBgStyle = styleKey, floatingSubtitleOpacity = nextOpacity))
                        },
                        label = { Text(styleName, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = colors.chipContainer,
                            labelColor = colors.chipUnselectedText,
                            selectedContainerColor = colors.chipSelectedContainer,
                            selectedLabelColor = colors.chipSelectedText
                        )
                    )
                }
            }
        }

        // ==================== 2.5 小说阅读底色预设 ====================
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Palette, contentDescription = null, tint = primaryColor, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "小说阅读底色预设",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "预设常见阅读器画布底色，快速匹配当前小说的书页背景",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))

            val novelPresets = listOf(
                "AUTO" to "自动识别",
                "WHITE" to "纯白纸张",
                "PARCHMENT" to "米黄纸张",
                "GREEN" to "豆沙绿",
                "INK_GREY" to "水墨灰",
                "NIGHT" to "夜间暗底"
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                novelPresets.forEach { (presetKey, presetName) ->
                    val isSelected = settings.floatingSubtitleNovelPreset == presetKey
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (presetKey == "AUTO") {
                                updateAndApply(settings.copy(floatingSubtitleNovelPreset = "AUTO"))
                            } else {
                                updateAndApply(settings.copy(floatingSubtitleNovelPreset = presetKey))
                            }
                        },
                        label = { Text(presetName, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = colors.chipContainer,
                            labelColor = colors.chipUnselectedText,
                            selectedContainerColor = colors.chipSelectedContainer,
                            selectedLabelColor = colors.chipSelectedText
                        )
                    )
                }
            }
        }

        // ==================== 3. 背景透明度调节 ====================
        if (settings.floatingSubtitleBgStyle != "PURE_TRANSPARENT") {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("背景不透明度", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                    Text(
                        "${(settings.floatingSubtitleOpacity * 100).toInt()}%",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )
                }
                Slider(
                    value = settings.floatingSubtitleOpacity,
                    onValueChange = { updateAndApply(settings.copy(floatingSubtitleOpacity = it)) },
                    valueRange = 0.1f..1.0f,
                    steps = 18,
                    colors = SliderDefaults.colors(thumbColor = primaryColor, activeTrackColor = primaryColor)
                )
            }
        }

        HorizontalDivider(thickness = 0.6.dp, color = colors.dividerColor)

        // ==================== 4. 字体大小调节 ====================
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("字体大小", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                Text(
                    "${settings.floatingSubtitleFontSize} sp",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
            }
            Slider(
                value = settings.floatingSubtitleFontSize.toFloat(),
                onValueChange = { updateAndApply(settings.copy(floatingSubtitleFontSize = it.toInt())) },
                valueRange = 11f..24f,
                steps = 13,
                colors = SliderDefaults.colors(thumbColor = primaryColor, activeTrackColor = primaryColor)
            )
        }

        // ==================== 5. 文字颜色 ====================
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Palette, contentDescription = null, tint = primaryColor, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("文字颜色", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            }
            Spacer(modifier = Modifier.height(8.dp))

            val colorPresets = listOf(
                "#F5F5F7" to ("象牙白" to Color(0xFFF5F5F7)),
                "#80DEEA" to ("冷青蓝" to Color(0xFF80DEEA)),
                "#FFE082" to ("暖杏黄" to Color(0xFFFFE082)),
                "#A7F3D0" to ("护眼绿" to Color(0xFFA7F3D0)),
                "#FF8A80" to ("珊瑚粉" to Color(0xFFFF8A80))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                colorPresets.forEach { (colorHex, pair) ->
                    val (label, colorObj) = pair
                    val isSelected = settings.floatingSubtitleTextColor.equals(colorHex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(colorObj)
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) primaryColor else colors.cardBorder,
                                shape = CircleShape
                            )
                            .clickable { updateAndApply(settings.copy(floatingSubtitleTextColor = colorHex)) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = if (colorHex == "#F5F5F7" || colorHex == "#FFE082" || colorHex == "#A7F3D0") Color.Black else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.6.dp, color = colors.dividerColor)

        // ==================== 6. 排版对齐与默认行数 ====================
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("排版对齐方式", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = settings.floatingSubtitleAlignment == "LEFT",
                        onClick = { updateAndApply(settings.copy(floatingSubtitleAlignment = "LEFT")) },
                        label = { Text("居左对齐", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = colors.chipContainer,
                            labelColor = colors.chipUnselectedText,
                            selectedContainerColor = colors.chipSelectedContainer,
                            selectedLabelColor = colors.chipSelectedText
                        )
                    )
                    FilterChip(
                        selected = settings.floatingSubtitleAlignment == "CENTER",
                        onClick = { updateAndApply(settings.copy(floatingSubtitleAlignment = "CENTER")) },
                        label = { Text("居中对齐", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = colors.chipContainer,
                            labelColor = colors.chipUnselectedText,
                            selectedContainerColor = colors.chipSelectedContainer,
                            selectedLabelColor = colors.chipSelectedText
                        )
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text("折叠显示行数", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 2, 3, 5).forEach { lines ->
                        FilterChip(
                            selected = settings.floatingSubtitleMaxLines == lines,
                            onClick = { updateAndApply(settings.copy(floatingSubtitleMaxLines = lines)) },
                            label = { Text("${lines}行", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.chipContainer,
                                labelColor = colors.chipUnselectedText,
                                selectedContainerColor = colors.chipSelectedContainer,
                                selectedLabelColor = colors.chipSelectedText
                            )
                        )
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.6.dp, color = colors.dividerColor)

        // ==================== 7. 防误触位置锁定 ====================
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (settings.floatingSubtitleLockPosition) Icons.Default.Lock else Icons.Default.LockOpen,
                    contentDescription = null,
                    tint = if (settings.floatingSubtitleLockPosition) primaryColor else colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("锁定悬浮窗位置", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = colors.textPrimary)
                    Text(
                        "锁定后禁止拖拽移动，防止看书翻页时误触位移",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
            Switch(
                checked = settings.floatingSubtitleLockPosition,
                onCheckedChange = { updateAndApply(settings.copy(floatingSubtitleLockPosition = it)) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = primaryColor,
                    checkedTrackColor = colors.switchTrackColor
                )
            )
        }

        // ==================== 8. 显示朗读状态图标 ====================
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("显示朗读状态图标", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = colors.textPrimary)
                    Text(
                        "在字幕左侧显示音频播放状态图标，关闭后仅显示文本",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
            Switch(
                checked = settings.floatingSubtitleShowIcon,
                onCheckedChange = { updateAndApply(settings.copy(floatingSubtitleShowIcon = it)) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = primaryColor,
                    checkedTrackColor = colors.switchTrackColor
                )
            )
        }

        HorizontalDivider(thickness = 0.6.dp, color = colors.dividerColor)

        // ==================== 9. 文字边缘对比度增强 ====================
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Contrast,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("文字边缘对比度增强", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = colors.textPrimary)
                    Text(
                        "在文字边缘添加互补阴影或微光描边，提升在透明或复杂底色书页上的清晰度",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
            Switch(
                checked = settings.floatingSubtitleAdaptiveContrast,
                onCheckedChange = { updateAndApply(settings.copy(floatingSubtitleAdaptiveContrast = it)) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = primaryColor,
                    checkedTrackColor = colors.switchTrackColor
                )
            )
        }

        // ==================== 10. 跟随系统深浅色模式 ====================
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("跟随系统深浅色模式", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = colors.textPrimary)
                    Text(
                        "在自适应模式下跟随系统深浅色主题自动切换深浅配色",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
            Switch(
                checked = settings.floatingSubtitleFollowSystemTheme,
                onCheckedChange = { updateAndApply(settings.copy(floatingSubtitleFollowSystemTheme = it)) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = primaryColor,
                    checkedTrackColor = colors.switchTrackColor
                )
            )
        }

        // ==================== 10.5 屏幕背景取色自适应 ====================
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    tint = if (settings.isRealScreenSamplingEnabled) primaryColor else colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("屏幕背景取色自适应", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = colors.textPrimary)
                    Text(
                        "通过屏幕采样接口识别悬浮窗下方画面的实际明暗与色彩，自动切换适宜的文字与底色（需授予录屏权限）",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
            Switch(
                checked = settings.isRealScreenSamplingEnabled,
                onCheckedChange = { enabled ->
                    if (enabled) {
                        updateAndApply(settings.copy(isRealScreenSamplingEnabled = true, floatingSubtitleNovelPreset = "AUTO"))
                        ScreenColorSampler.getInstance(context).requestPermission(context)
                    } else {
                        updateAndApply(settings.copy(isRealScreenSamplingEnabled = false))
                        ScreenColorSampler.getInstance(context).stopSampling()
                    }
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = primaryColor,
                    checkedTrackColor = colors.switchTrackColor
                )
            )
        }

        // ==================== 11. 交互提示卡片 ====================
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = primaryColor.copy(alpha = 0.08f)),
            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.2f)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.TouchApp,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "操作提示：阅读时，点击悬浮窗左侧调色板可快速切换底色；点击播放图标可临时反转深浅配色；开启屏幕取色后将自动识别背景色彩。",
                    fontSize = 12.sp,
                    color = colors.textPrimary,
                    lineHeight = 16.sp
                )
            }
        }
    }
}
