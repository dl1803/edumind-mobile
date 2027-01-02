package com.edumind.app.ui.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OndemandVideo
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.window.DialogWindowProvider
import androidx.hilt.navigation.compose.hiltViewModel
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import com.edumind.app.R
import com.edumind.app.data.local.datastore.ThemeMode
import com.edumind.app.ui.common.EduMindButton
import com.edumind.app.ui.common.LocalShowMessage
import com.edumind.app.ui.theme.*
import com.edumind.app.util.Constants
import com.edumind.app.ui.theme.Typography as EduMindTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    SettingsContent(
        state = state,
        onBackClick = onBackClick,
        onThemeChange = viewModel::setThemeMode,
        onQualityChange = viewModel::setDefaultQualityHeight
    )
}

private enum class SettingsPanel { LANGUAGE, QUALITY, ABOUT }

private val settingsTypography = EduMindTypography.run {
    val bodyEmphasis = bodyLarge.copy(letterSpacing = 0.01.em)
    copy(
        bodyLarge = bodyEmphasis,
        bodyMedium = bodyMedium.copy(letterSpacing = 0.01.em),
        bodySmall = bodySmall.copy(letterSpacing = 0.02.em),
        labelLarge = bodyEmphasis,
        labelMedium = labelMedium.copy(letterSpacing = 0.04.em),
        labelSmall = labelSmall.copy(letterSpacing = 0.08.em)
    )
}

@Composable
private fun SettingsContent(
    state: SettingsUiState,
    onBackClick: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onQualityChange: (Int) -> Unit
) = MaterialTheme(typography = settingsTypography) {
    val colors = MaterialTheme.colorScheme
    var panel by rememberSaveable { mutableStateOf<SettingsPanel?>(null) }
    val darkMode = when (state.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val quality = state.defaultQualityHeight.takeIf { height -> qualityOptions.any { it.height == height } } ?: 0

    val backdrop = if (panel == SettingsPanel.QUALITY) {
        Modifier.blur(2.dp)
    } else Modifier

    Column(Modifier.fillMaxSize().background(colors.surface).then(backdrop).statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Quay lại",
                    modifier = Modifier.size(24.dp),
                    tint = colors.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Text("Cài đặt", style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.surfaceVariant))
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(colors.background)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SettingsGroup("Hiển thị") {
                SettingsRow(
                    icon = Icons.Outlined.DarkMode,
                    label = "Chế độ tối",
                    description = "Dùng nền tối cho ứng dụng",
                    modifier = Modifier.toggleable(darkMode, role = Role.Switch) {
                        onThemeChange(if (it) ThemeMode.DARK else ThemeMode.LIGHT)
                    }
                ) {
                    SettingsSwitch(darkMode)
                }
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Outlined.Translate,
                    iconColor = colors.primary,
                    iconBackground = colors.primaryContainer.copy(alpha = 0.5f),
                    label = "Ngôn ngữ",
                    description = "Giao diện ứng dụng",
                    modifier = Modifier.clickable(role = Role.Button) { panel = SettingsPanel.LANGUAGE }
                ) {
                    SettingValue("Tiếng Việt")
                }
            }
            SettingsGroup("Video") {
                SettingsRow(
                    icon = Icons.Outlined.OndemandVideo,
                    iconColor = Info600,
                    iconBackground = Info100,
                    label = "Chất lượng video mặc định",
                    description = "Độ phân giải khi phát video",
                    modifier = Modifier.clickable(role = Role.Button) { panel = SettingsPanel.QUALITY }
                ) {
                    SettingValue(qualityLabel(quality))
                }
            }
            SettingsGroup("Lưu trữ") {
                CacheRow()
            }
            SettingsGroup("Thông tin") {
                SettingsRow(
                    icon = Icons.Outlined.Info,
                    label = "Về chúng tôi",
                    description = "Thông tin ứng dụng",
                    modifier = Modifier.clickable(role = Role.Button) { panel = SettingsPanel.ABOUT }
                ) {
                    SettingsChevron()
                }
                SettingsDivider()
                SettingsRow(icon = Icons.Outlined.Smartphone, label = "Phiên bản") {
                    Text(
                        "v${state.versionName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant.copy(alpha = 0.9f)
                    )
                }
            }
            val context = LocalContext.current
            val clipboard = LocalClipboardManager.current
            val showMessage = LocalShowMessage.current
            SettingsGroup("Hỗ trợ & Liên hệ") {
                SettingsRow(
                    icon = Icons.Outlined.Email,
                    iconColor = colors.primary,
                    iconBackground = colors.primaryContainer.copy(alpha = 0.5f),
                    label = "Email hỗ trợ",
                    description = Constants.SUPPORT_EMAIL,
                    modifier = Modifier.clickable(role = Role.Button) {
                        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Constants.SUPPORT_EMAIL}")).apply {
                            putExtra(Intent.EXTRA_SUBJECT, "Hỗ trợ EduMind")
                        }
                        try {
                            context.startActivity(intent)
                        } catch (_: ActivityNotFoundException) {
                            clipboard.setText(AnnotatedString(Constants.SUPPORT_EMAIL))
                            showMessage("Đã sao chép email: ${Constants.SUPPORT_EMAIL}")
                        }
                    }
                ) {
                    SettingsChevron()
                }
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Outlined.Call,
                    iconColor = Success600,
                    iconBackground = Success100,
                    label = "Hotline hỗ trợ",
                    description = Constants.SUPPORT_PHONE_DISPLAY,
                    modifier = Modifier.clickable(role = Role.Button) {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Constants.SUPPORT_PHONE}"))
                        try {
                            context.startActivity(intent)
                        } catch (_: ActivityNotFoundException) {
                            clipboard.setText(AnnotatedString(Constants.SUPPORT_PHONE))
                            showMessage("Đã sao chép số điện thoại: ${Constants.SUPPORT_PHONE_DISPLAY}")
                        }
                    }
                ) {
                    SettingsChevron()
                }
            }
        }
    }

    val dismiss = { panel = null }
    when (panel) {
        SettingsPanel.QUALITY -> QualitySheet(quality, onQualityChange, dismiss)
        SettingsPanel.LANGUAGE -> SettingsSheet("Ngôn ngữ", onDismiss = dismiss) {
            val shape = RoundedCornerShape(16.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(colors.primaryContainer.copy(alpha = 0.5f))
                    .border(1.dp, colors.primary.copy(alpha = 0.3f), shape)
                    .selectable(selected = true, role = Role.RadioButton, onClick = dismiss)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(36.dp, 24.dp).background(Error600, RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(20.dp), tint = Color(0xFFFBBF24))
                }
                Text("Tiếng Việt", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
                Icon(Icons.Default.Check, contentDescription = null, tint = colors.primary)
            }
        }
        SettingsPanel.ABOUT -> SettingsSheet("Về chúng tôi", onDismiss = dismiss) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(listOf(Info100, Primary50, Primary100)),
                        RoundedCornerShape(16.dp),
                        alpha = if (darkMode) 0.1f else 1f
                    )
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.logo_edumind),
                    contentDescription = null,
                    modifier = Modifier.size(56.dp).background(colors.surface, RoundedCornerShape(16.dp))
                )
                Column {
                    Text("EduMind", style = MaterialTheme.typography.headlineMedium, color = colors.onPrimaryContainer)
                    Text("Phiên bản v${state.versionName}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant.copy(alpha = 0.9f))
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Học qua video có phụ đề, ghi chú và làm bài tập. Khi cần giải đáp, bạn có thể hỏi trợ giảng AI.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
        null -> Unit
    }
}

@Composable
private fun SettingsDivider() {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.surfaceVariant))
}

@Composable
private fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title.uppercase(),
            modifier = Modifier.padding(horizontal = 8.dp),
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant.copy(alpha = 0.75f)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surface)
                .border(1.dp, colors.outlineVariant, shape),
            content = content
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    iconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconBackground: Color = MaterialTheme.colorScheme.surfaceVariant,
    trailing: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(32.dp).background(iconBackground, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
            if (description != null) {
                Text(description, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant.copy(alpha = 0.75f))
            }
        }
        Spacer(Modifier.width(8.dp))
        trailing()
    }
}

@Composable
private fun SettingValue(value: String) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(value, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant.copy(alpha = 0.9f))
        Spacer(Modifier.width(4.dp))
        SettingsChevron()
    }
}

@Composable
private fun SettingsChevron() {
    val colors = MaterialTheme.colorScheme
    Icon(
        Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        modifier = Modifier.size(24.dp),
        tint = colors.onSurfaceVariant.copy(alpha = 0.5f)
    )
}

@Composable
private fun SettingsSwitch(checked: Boolean) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 24.dp)
            .background(if (checked) colors.primary else colors.outline, CircleShape),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            Modifier
                .size(24.dp)
                .wrapContentSize()
                .size(20.dp)
                .background(colors.onPrimary, CircleShape)
        )
    }
}

@OptIn(ExperimentalCoilApi::class)
@Composable
private fun CacheRow() {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val preview = LocalInspectionMode.current
    var cacheSize by remember { mutableStateOf<String?>(null) }
    var clearing by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(context, clearing) {
        if (preview) return@LaunchedEffect
        try {
            val bytes = withContext(Dispatchers.IO) {
                val loader = context.imageLoader
                val disk = loader.diskCache
                if (clearing) {
                    disk?.clear()
                    loader.memoryCache?.clear()
                }
                disk?.size ?: 0L
            }
            cacheSize = Formatter.formatShortFileSize(context, bytes)
        } catch (_: IOException) {
            failed = true
        } finally {
            clearing = false
        }
    }

    SettingsRow(
        icon = Icons.Outlined.DeleteOutline,
        label = "Xóa cache",
        description = when {
            failed -> "Không thể truy cập bộ nhớ tạm"
            clearing -> "Đang xóa bộ nhớ tạm…"
            else -> "Ảnh lưu tạm: ${cacheSize ?: "—"}"
        }
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(enabled = !clearing, role = Role.Button) { confirmClear = true },
            contentAlignment = Alignment.Center
        ) {
            val shape = RoundedCornerShape(8.dp)
            Text(
                "Xóa cache",
                modifier = Modifier
                    .background(colors.surfaceVariant, shape)
                    .border(1.dp, colors.outlineVariant, shape)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant
            )
        }
    }

    if (confirmClear) {
        val message = cacheSize?.takeUnless { failed }?.let { "Chỉ xóa $it ảnh lưu tạm." }
            ?: "Chỉ xóa ảnh lưu tạm trên thiết bị."
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = colors.surface,
            shape = RoundedCornerShape(20.dp),
            tonalElevation = 0.dp,
            icon = {
                Box(
                    modifier = Modifier.size(56.dp).background(Error50, CircleShape).border(1.dp, Error100, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = Error600)
                }
            },
            title = {
                val window = (LocalView.current.parent as? DialogWindowProvider)?.window
                SideEffect { window?.setDimAmount(BgOverlay.alpha) }
                Text("Xóa cache?", style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
            },
            text = {
                Text(
                    "$message\nGhi chú và tiến độ học được giữ lại.",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            },
            confirmButton = {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { confirmClear = false },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, NebulaPurple),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.primary)
                    ) {
                        Text("Hủy", style = MaterialTheme.typography.bodyLarge)
                    }
                    Button(
                        onClick = {
                            confirmClear = false
                            failed = false
                            if (!preview) clearing = true
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Error600, contentColor = Color.White)
                    ) {
                        Text("Xóa cache", style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                    }
                }
            }
        )
    }
}

private data class VideoQuality(val height: Int, val label: String, val description: String)

private val qualityOptions = QUALITY_HEIGHT_OPTIONS.mapNotNull { height ->
    when (height) {
        0 -> VideoQuality(height, "Tự động (Auto)", "Điều chỉnh chất lượng theo tốc độ mạng")
        1080 -> VideoQuality(height, "1080p Full HD", "Hình ảnh sắc nét, dùng nhiều dữ liệu hơn")
        720 -> VideoQuality(height, "720p HD", "Cân bằng độ nét và lượng dữ liệu")
        480 -> VideoQuality(height, "480p SD", "Tiết kiệm dữ liệu di động")
        else -> null
    }
}

@Composable
private fun QualitySheet(selected: Int, onSave: (Int) -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    var pending by rememberSaveable(selected) { mutableIntStateOf(selected) }
    SettingsSheet(
        title = "Chất lượng video mặc định",
        subtitle = "Ưu tiên mức này nếu video có hỗ trợ",
        onDismiss = onDismiss
    ) {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            qualityOptions.forEach { option ->
                QualityCard(option = option, selected = option.height == pending) {
                    pending = option.height
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        EduMindButton(
            text = "Lưu cài đặt",
            onClick = {
                onSave(pending)
                onDismiss()
            },
            modifier = Modifier.fillMaxWidth().shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(12.dp),
                clip = false,
                ambientColor = NebulaShadow,
                spotColor = NebulaShadow
            )
        )
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, NebulaPurple),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.primary)
        ) {
            Text("Hủy bỏ", style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSheet(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = colors.surface,
        tonalElevation = 0.dp,
        scrimColor = BgOverlay,
        dragHandle = {
            Box(
                Modifier.padding(top = 20.dp, bottom = 12.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .background(colors.outline, CircleShape)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
            if (subtitle != null) {
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant.copy(alpha = 0.75f))
            }
            Spacer(Modifier.height(16.dp))
            content()
            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QualityCard(option: VideoQuality, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val mark = RoundedCornerShape(8.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) colors.primaryContainer.copy(alpha = 0.5f) else colors.surface)
            .border(1.dp, if (selected) Primary300 else colors.outlineVariant, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .then(if (selected) Modifier.background(NebulaPurple, mark) else Modifier.border(2.dp, colors.outline, mark)),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    option.label,
                    modifier = Modifier.align(Alignment.CenterVertically),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurface
                )
                if (option.height == 1080) {
                    val badgeShape = RoundedCornerShape(6.dp)
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .background(colors.primaryContainer, badgeShape)
                            .border(1.dp, colors.primary.copy(alpha = 0.3f), badgeShape)
                            .heightIn(min = 20.dp)
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(12.dp), tint = colors.onPrimaryContainer)
                        Text("Khuyên dùng", style = MaterialTheme.typography.labelSmall, color = colors.onPrimaryContainer)
                    }
                }
            }
            Text(option.description, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant.copy(alpha = 0.75f))
        }
    }
}

@Preview(showBackground = true, showSystemUi = false)
@Composable
private fun SettingsScreenPreview() {
    var state by remember { mutableStateOf(SettingsUiState(defaultQualityHeight = 720)) }
    EduMindTheme {
        SettingsContent(
            state = state,
            onBackClick = {},
            onThemeChange = { state = state.copy(themeMode = it) },
            onQualityChange = { state = state.copy(defaultQualityHeight = it) }
        )
    }
}
