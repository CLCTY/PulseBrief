package com.pulsebrief.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.pulsebrief.data.repository.PulseBriefRepository
import com.pulsebrief.domain.model.AiStrategy
import com.pulsebrief.domain.model.AppSettings
import com.pulsebrief.domain.model.WebSearchProvider
import com.pulsebrief.ui.components.OneUiCollapsingScaffold
import com.pulsebrief.ui.components.OneUiGroupedCard
import com.pulsebrief.ui.components.OneUiInsetDivider
import com.pulsebrief.ui.components.OneUiSectionHeader
import com.pulsebrief.ui.components.OneUiSettingsRow
import com.pulsebrief.ui.components.OneUiSwitchRow
import com.pulsebrief.ui.components.OneUiWideSliderRow
import com.pulsebrief.ui.theme.AppAccentPalette
import com.pulsebrief.ui.theme.AppThemeMode
import com.pulsebrief.worker.DailyBriefScheduler
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    repository: PulseBriefRepository,
    settings: AppSettings
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val rssSources by repository.observeRssSources().collectAsState(initial = emptyList())

    var showDeepSeekDialog by remember { mutableStateOf(false) }
    var showGeminiDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showStrategyDialog by remember { mutableStateOf(false) }
    var showRssDialog by remember { mutableStateOf(false) }
    var showInterestsDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var showThemeModeDialog by remember { mutableStateOf(false) }
    var showPaletteDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var testStatusText by remember { mutableStateOf<String?>(null) }

    OneUiCollapsingScaffold(title = "设置") { topContentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topContentPadding, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Status Card (clean, native One UI feel without AI clichés)
            item(key = "engine_profile") {
                OneUiGroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PulseBrief",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val dsState = if (settings.deepSeekApiKey.isNotBlank()) "DeepSeek 已配置" else "DeepSeek 未配置"
                            val gmState = if (settings.geminiApiKey.isNotBlank()) "Gemini 已配置" else "Gemini 未配置"
                            Text(
                                text = "$dsState · $gmState",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "联网检索：${settings.webSearchProvider.title} · 累计 Token ${settings.totalTokensUsed}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Group 1: Model & Search APIs
            item(key = "group_ai") {
                Column {
                    OneUiSectionHeader("模型与联网搜索")
                    OneUiGroupedCard {
                        OneUiSettingsRow(
                            icon = Icons.Rounded.Memory,
                            iconTintBg = Color(0xFF2B7CF6),
                            title = "DeepSeek 接口",
                            subtitle = if (settings.deepSeekApiKey.isNotBlank()) {
                                "${settings.deepSeekModel} · Key 已加密存储"
                            } else {
                                "填写 API Key 与自定义模型"
                            },
                            onClick = { showDeepSeekDialog = true }
                        )
                        OneUiInsetDivider()
                        OneUiSettingsRow(
                            icon = Icons.Rounded.Language,
                            iconTintBg = Color(0xFF5D5FEF),
                            title = "Gemini 接口",
                            subtitle = if (settings.geminiApiKey.isNotBlank()) {
                                "${settings.geminiModel} · 联网搜索${if (settings.geminiSearchGrounding) "开启" else "关闭"}"
                            } else {
                                "填写 API Key（支持 Google Search）"
                            },
                            onClick = { showGeminiDialog = true }
                        )
                        OneUiInsetDivider()
                        OneUiSettingsRow(
                            icon = Icons.Rounded.TravelExplore,
                            iconTintBg = Color(0xFF00897B),
                            title = "联网搜索引擎（国内直连）",
                            subtitle = settings.webSearchProvider.title,
                            onClick = { showSearchDialog = true }
                        )
                        OneUiInsetDivider()
                        OneUiSettingsRow(
                            icon = Icons.Rounded.Hub,
                            iconTintBg = Color(0xFF7C4DFF),
                            title = "模型协作策略",
                            subtitle = settings.aiStrategy.title,
                            onClick = { showStrategyDialog = true }
                        )
                        OneUiInsetDivider()
                        OneUiSettingsRow(
                            icon = Icons.Rounded.NetworkCheck,
                            iconTintBg = Color(0xFF009688),
                            title = "测试接口连通性",
                            subtitle = testStatusText ?: "检测 DeepSeek、Gemini 与联网搜索响应",
                            onClick = {
                                scope.launch {
                                    testStatusText = "正在检测接口连通性…"
                                    val ds = repository.testDeepSeek(settings)
                                    val gm = repository.testGemini(settings)
                                    val ws = repository.testWebSearch(settings)
                                    testStatusText = buildString {
                                        append("DeepSeek: ")
                                        append(ds.fold({ it }, { it.message ?: "失败" }))
                                        append("\nGemini: ")
                                        append(gm.fold({ it }, { it.message ?: "失败" }))
                                        append("\n联网搜索: ")
                                        append(ws.fold({ it }, { it.message ?: "未启用" }))
                                    }
                                }
                            }
                        )
                    }
                }
            }

            // Group 2: Sources & Daily Schedule
            item(key = "group_sources") {
                Column {
                    OneUiSectionHeader("内容源与每日推送")
                    OneUiGroupedCard {
                        OneUiSettingsRow(
                            icon = Icons.Rounded.RssFeed,
                            iconTintBg = Color(0xFFE65100),
                            title = "RSS 订阅源管理",
                            subtitle = "已启用 ${rssSources.count { it.enabled }} / ${rssSources.size} 个订阅源",
                            onClick = { showRssDialog = true }
                        )
                        OneUiInsetDivider()
                        OneUiSettingsRow(
                            icon = Icons.Rounded.Tune,
                            iconTintBg = Color(0xFF6A5ACD),
                            title = "兴趣方向与屏蔽词",
                            subtitle = settings.interestTopics.joinToString(" · "),
                            onClick = { showInterestsDialog = true }
                        )
                        OneUiInsetDivider()
                        OneUiSettingsRow(
                            icon = Icons.Rounded.Schedule,
                            iconTintBg = Color(0xFF2E7D32),
                            title = "每日定时自动生成",
                            subtitle = if (settings.autoUpdateEnabled) {
                                "每天 %02d:%02d 自动更新并推送提醒".format(settings.autoUpdateHour, settings.autoUpdateMinute)
                            } else {
                                "已关闭（仅手动刷新）"
                            },
                            onClick = { showScheduleDialog = true }
                        )
                        OneUiInsetDivider()
                        OneUiWideSliderRow(
                            label = "每日精选文章条数",
                            valueText = "${settings.dailyArticleCount} 篇",
                            value = settings.dailyArticleCount.toFloat(),
                            valueRange = 6f..24f,
                            onValueChange = { v ->
                                scope.launch {
                                    repository.updateSettings { it.copy(dailyArticleCount = v.toInt()) }
                                }
                            }
                        )
                    }
                }
            }

            // Group 3: Appearance & Motion
            item(key = "group_appearance") {
                Column {
                    OneUiSectionHeader("外观与交互")
                    OneUiGroupedCard {
                        OneUiSettingsRow(
                            icon = Icons.Rounded.DarkMode,
                            iconTintBg = Color(0xFF3949AB),
                            title = "深浅色模式",
                            trailingText = when (settings.themeMode) {
                                AppThemeMode.SYSTEM -> "跟随系统"
                                AppThemeMode.LIGHT -> "浅色"
                                AppThemeMode.DARK -> "深色"
                            },
                            onClick = { showThemeModeDialog = true }
                        )
                        OneUiInsetDivider()
                        OneUiSwitchRow(
                            icon = Icons.Rounded.ColorLens,
                            iconTintBg = Color(0xFFEC407A),
                            title = "Dynamic Color 动态取色",
                            subtitle = "Android 12+ 跟随系统壁纸提取主题色",
                            checked = settings.useDynamicColor,
                            onCheckedChange = { enabled ->
                                scope.launch { repository.updateSettings { it.copy(useDynamicColor = enabled) } }
                            }
                        )
                        if (!settings.useDynamicColor) {
                            OneUiInsetDivider()
                            OneUiSettingsRow(
                                icon = Icons.Rounded.ColorLens,
                                iconTintBg = Color(0xFF43A047),
                                title = "预设主题色板",
                                trailingText = settings.accentPalette.displayName,
                                onClick = { showPaletteDialog = true }
                            )
                        }
                        OneUiInsetDivider()
                        OneUiSwitchRow(
                            icon = Icons.Rounded.Animation,
                            iconTintBg = Color(0xFF00ACC1),
                            title = "物理弹性动效",
                            subtitle = "开启为柔和弹簧回弹，关闭为克制标准过渡",
                            checked = settings.expressiveMotion,
                            onCheckedChange = { enabled ->
                                scope.launch { repository.updateSettings { it.copy(expressiveMotion = enabled) } }
                            }
                        )
                    }
                }
            }

            // Group 4: Data & Backup
            item(key = "group_data") {
                Column {
                    OneUiSectionHeader("数据与隐私")
                    OneUiGroupedCard {
                        OneUiSettingsRow(
                            icon = Icons.Rounded.Backup,
                            iconTintBg = Color(0xFF5C6BC0),
                            title = "导出配置与订阅源 (JSON)",
                            subtitle = "自动脱敏 API Key，复制到剪贴板",
                            onClick = {
                                scope.launch {
                                    val json = repository.exportBackupJson(includeApiKeys = false)
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("PulseBrief Backup", json))
                                    Toast.makeText(context, "配置 JSON 已复制到剪贴板", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                        OneUiInsetDivider()
                        OneUiSettingsRow(
                            icon = Icons.Rounded.Download,
                            iconTintBg = Color(0xFF26A69A),
                            title = "导入配置 JSON",
                            subtitle = "粘贴备份 JSON 恢复订阅源与偏好",
                            onClick = { showImportDialog = true }
                        )
                        OneUiInsetDivider()
                        OneUiSettingsRow(
                            icon = Icons.Rounded.CleaningServices,
                            iconTintBg = Color(0xFF8D6E63),
                            title = "清理非收藏正文缓存",
                            subtitle = "释放本地存储空间，不影响已收藏文章",
                            onClick = {
                                scope.launch {
                                    repository.clearCachedArticleBodies()
                                    Toast.makeText(context, "已清理正文缓存", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // --- Dialogs ---

    if (showDeepSeekDialog) {
        ApiConfigDialog(
            title = "DeepSeek API 配置",
            initialKey = settings.deepSeekApiKey,
            initialBaseUrl = settings.deepSeekBaseUrl,
            initialModel = settings.deepSeekModel,
            modelHint = "如 deepseek-chat / deepseek-reasoner / deepseek-flash",
            extraSwitchLabel = null,
            extraSwitchChecked = false,
            onDismiss = { showDeepSeekDialog = false },
            onSave = { key, url, model, _ ->
                scope.launch {
                    repository.updateSettings {
                        it.copy(deepSeekApiKey = key, deepSeekBaseUrl = url, deepSeekModel = model)
                    }
                    showDeepSeekDialog = false
                }
            }
        )
    }

    if (showGeminiDialog) {
        ApiConfigDialog(
            title = "Gemini API 配置",
            initialKey = settings.geminiApiKey,
            initialBaseUrl = settings.geminiBaseUrl,
            initialModel = settings.geminiModel,
            modelHint = "如 gemini-2.5-flash / gemini-2.5-pro",
            extraSwitchLabel = "启用 Google Search Grounding 实时联网搜新闻",
            extraSwitchChecked = settings.geminiSearchGrounding,
            onDismiss = { showGeminiDialog = false },
            onSave = { key, url, model, grounding ->
                scope.launch {
                    repository.updateSettings {
                        it.copy(
                            geminiApiKey = key,
                            geminiBaseUrl = url,
                            geminiModel = model,
                            geminiSearchGrounding = grounding
                        )
                    }
                    showGeminiDialog = false
                }
            }
        )
    }

    if (showSearchDialog) {
        var selectedProvider by remember { mutableStateOf(settings.webSearchProvider) }
        var searchKey by remember { mutableStateOf(settings.webSearchApiKey) }
        var searchEndpoint by remember { mutableStateOf(settings.webSearchEndpoint) }
        var searchModel by remember { mutableStateOf(settings.webSearchModel) }
        AlertDialog(
            onDismissRequest = { showSearchDialog = false },
            title = { Text("联网搜索引擎配置") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WebSearchProvider.entries.forEach { provider ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedProvider = provider
                                    searchEndpoint = provider.defaultEndpoint
                                }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedProvider == provider, onClick = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(provider.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    provider.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (selectedProvider != WebSearchProvider.NONE && selectedProvider != WebSearchProvider.GEMINI) {
                        OutlinedTextField(
                            value = searchKey,
                            onValueChange = { searchKey = it },
                            label = { Text("Search API Key") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = searchEndpoint,
                            onValueChange = { searchEndpoint = it },
                            label = { Text("接口地址 (留空使用默认)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (selectedProvider == WebSearchProvider.QWEN) {
                            OutlinedTextField(
                                value = searchModel,
                                onValueChange = { searchModel = it },
                                label = { Text("通义千问模型名 (如 qwen-plus / qwen-max)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        repository.updateSettings {
                            it.copy(
                                webSearchProvider = selectedProvider,
                                webSearchApiKey = searchKey,
                                webSearchEndpoint = searchEndpoint,
                                webSearchModel = searchModel
                            )
                        }
                        showSearchDialog = false
                    }
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showSearchDialog = false }) { Text("取消") } }
        )
    }

    if (showStrategyDialog) {
        AlertDialog(
            onDismissRequest = { showStrategyDialog = false },
            title = { Text("双模型协作策略") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AiStrategy.entries.forEach { strategy ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    scope.launch {
                                        repository.updateSettings { it.copy(aiStrategy = strategy) }
                                        showStrategyDialog = false
                                    }
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = settings.aiStrategy == strategy, onClick = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(strategy.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    strategy.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showStrategyDialog = false }) { Text("关闭") } }
        )
    }

    if (showRssDialog) {
        var newName by remember { mutableStateOf("") }
        var newUrl by remember { mutableStateOf("") }
        var newCat by remember { mutableStateOf("科技前沿") }
        AlertDialog(
            onDismissRequest = { showRssDialog = false },
            title = { Text("RSS 订阅源管理") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("名称") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newUrl,
                        onValueChange = { newUrl = it },
                        label = { Text("RSS / Atom 链接 (https://...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newCat,
                        onValueChange = { newCat = it },
                        label = { Text("分类标签") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(
                            enabled = newName.isNotBlank() && newUrl.startsWith("http"),
                            onClick = {
                                scope.launch {
                                    repository.addRssSource(newName, newUrl, newCat)
                                    newName = ""
                                    newUrl = ""
                                }
                            }
                        ) { Text("+ 添加订阅源") }
                        TextButton(
                            onClick = {
                                scope.launch {
                                    repository.resetToVerifiedRssSources()
                                    Toast.makeText(context, "已补充最新权威订阅源", Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) { Text("同步权威源") }
                    }

                    rssSources.forEach { src ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Switch(
                                checked = src.enabled,
                                onCheckedChange = { on ->
                                    scope.launch { repository.toggleRssSource(src.id, on) }
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(src.name, style = MaterialTheme.typography.bodyMedium)
                                Text(src.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { scope.launch { repository.deleteRssSource(src.id) } }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除")
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showRssDialog = false }) { Text("完成") } }
        )
    }

    if (showInterestsDialog) {
        var topicsText by remember { mutableStateOf(settings.interestTopics.joinToString(", ")) }
        var blockedText by remember { mutableStateOf(settings.blockedKeywords.joinToString(", ")) }
        AlertDialog(
            onDismissRequest = { showInterestsDialog = false },
            title = { Text("兴趣方向与屏蔽词") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = topicsText,
                        onValueChange = { topicsText = it },
                        label = { Text("兴趣主题（逗号分隔）") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = blockedText,
                        onValueChange = { blockedText = it },
                        label = { Text("屏蔽关键词（逗号分隔）") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val topics = topicsText.split(",", "，").map { it.trim() }.filter { it.isNotBlank() }
                    val blocked = blockedText.split(",", "，").map { it.trim() }.filter { it.isNotBlank() }
                    scope.launch {
                        repository.updateSettings {
                            it.copy(
                                interestTopics = topics.ifEmpty { it.interestTopics },
                                blockedKeywords = blocked
                            )
                        }
                        showInterestsDialog = false
                    }
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showInterestsDialog = false }) { Text("取消") } }
        )
    }

    if (showScheduleDialog) {
        var enabled by remember { mutableStateOf(settings.autoUpdateEnabled) }
        var hour by remember { mutableStateOf(settings.autoUpdateHour.toFloat()) }
        AlertDialog(
            onDismissRequest = { showScheduleDialog = false },
            title = { Text("每日定时自动生成") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("启用后台每日自动更新")
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    if (enabled) {
                        OneUiWideSliderRow(
                            label = "每日生成时间",
                            valueText = "%02d:00".format(hour.toInt()),
                            value = hour,
                            valueRange = 5f..22f,
                            onValueChange = { hour = it }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        repository.updateSettings {
                            it.copy(autoUpdateEnabled = enabled, autoUpdateHour = hour.toInt(), autoUpdateMinute = 0)
                        }
                        if (enabled) {
                            DailyBriefScheduler.scheduleDaily(context, hour.toInt(), 0)
                        } else {
                            DailyBriefScheduler.cancel(context)
                        }
                        showScheduleDialog = false
                    }
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showScheduleDialog = false }) { Text("取消") } }
        )
    }

    if (showThemeModeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeModeDialog = false },
            title = { Text("选择深浅色模式") },
            text = {
                Column {
                    listOf(
                        AppThemeMode.SYSTEM to "跟随系统",
                        AppThemeMode.LIGHT to "浅色模式",
                        AppThemeMode.DARK to "深色模式"
                    ).forEach { (mode, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch {
                                        repository.updateSettings { it.copy(themeMode = mode) }
                                        showThemeModeDialog = false
                                    }
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = settings.themeMode == mode, onClick = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showThemeModeDialog = false }) { Text("关闭") } }
        )
    }

    if (showPaletteDialog) {
        AlertDialog(
            onDismissRequest = { showPaletteDialog = false },
            title = { Text("选择主题色板") },
            text = {
                Column {
                    AppAccentPalette.entries.forEach { palette ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch {
                                        repository.updateSettings { it.copy(accentPalette = palette) }
                                        showPaletteDialog = false
                                    }
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = settings.accentPalette == palette, onClick = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(palette.displayName)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPaletteDialog = false }) { Text("关闭") } }
        )
    }

    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("导入配置 JSON") },
            text = {
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    label = { Text("粘贴导出的 JSON") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        repository.importBackupJson(jsonInput)
                            .onSuccess {
                                Toast.makeText(context, "导入成功", Toast.LENGTH_SHORT).show()
                                showImportDialog = false
                            }
                            .onFailure {
                                Toast.makeText(context, "JSON 格式错误：${it.message}", Toast.LENGTH_SHORT).show()
                            }
                    }
                }) { Text("导入") }
            },
            dismissButton = { TextButton(onClick = { showImportDialog = false }) { Text("取消") } }
        )
    }
}

@Composable
private fun ApiConfigDialog(
    title: String,
    initialKey: String,
    initialBaseUrl: String,
    initialModel: String,
    modelHint: String,
    extraSwitchLabel: String?,
    extraSwitchChecked: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Boolean) -> Unit
) {
    var apiKey by remember { mutableStateOf(initialKey) }
    var baseUrl by remember { mutableStateOf(initialBaseUrl) }
    var model by remember { mutableStateOf(initialModel) }
    var showKey by remember { mutableStateOf(false) }
    var switchState by remember { mutableStateOf(extraSwitchChecked) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key") },
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        TextButton(onClick = { showKey = !showKey }) {
                            Text(if (showKey) "隐藏" else "显示")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("Base URL（支持自定义代理）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("模型名称") },
                    placeholder = { Text(modelHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (extraSwitchLabel != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = extraSwitchLabel,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = switchState, onCheckedChange = { switchState = it })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(apiKey, baseUrl, model, switchState) }) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
