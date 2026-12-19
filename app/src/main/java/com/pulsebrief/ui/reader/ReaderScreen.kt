package com.pulsebrief.ui.reader

import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import com.pulsebrief.data.repository.PulseBriefRepository
import com.pulsebrief.domain.model.AiChatMessage
import com.pulsebrief.domain.model.AppSettings
import com.pulsebrief.domain.model.ReaderTheme
import com.pulsebrief.ui.components.OneUiWideSliderRow
import kotlinx.coroutines.launch

@Composable
fun ReaderScreen(
    articleId: String,
    repository: PulseBriefRepository,
    settings: AppSettings,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val article by repository.observeArticle(articleId).collectAsState(initial = null)

    var fullContent by remember { mutableStateOf<String?>(null) }
    var isLoadingBody by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var webMode by remember { mutableStateOf(false) }

    var showAiSheet by remember { mutableStateOf(false) }
    var showStyleSheet by remember { mutableStateOf(false) }
    var highlightTargetText by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()
    val readProgress by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            if (total <= 1) 0f
            else ((listState.firstVisibleItemIndex + 1).toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }
    }

    LaunchedEffect(articleId) {
        repository.markRead(articleId)
        isLoadingBody = true
        loadError = null
        repository.loadOrFetchFullContent(articleId)
            .onSuccess { fullContent = it }
            .onFailure { loadError = it.message }
        isLoadingBody = false
    }

    val (bgColor, textColor, secondaryTextColor) = when (settings.readerTheme) {
        ReaderTheme.LIGHT -> Triple(Color(0xFFFFFFFF), Color(0xFF1A1D1A), Color(0xFF5A635C))
        ReaderTheme.SEPIA -> Triple(Color(0xFFF6EFE2), Color(0xFF33291E), Color(0xFF6B5B4A))
        ReaderTheme.DARK -> Triple(Color(0xFF111513), Color(0xFFE3EAE4), Color(0xFFA0ADA2))
        ReaderTheme.SYSTEM -> Triple(
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.onBackground,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回",
                        tint = textColor
                    )
                }
                Text(
                    text = article?.sourceName ?: "阅读",
                    style = MaterialTheme.typography.titleMedium,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { webMode = !webMode }) {
                    Icon(
                        imageVector = if (webMode) Icons.Rounded.MenuBook else Icons.Rounded.Language,
                        contentDescription = if (webMode) "切换纯净阅读" else "切换原网页",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                if (article != null) {
                    IconButton(onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, article!!.title)
                            putExtra(Intent.EXTRA_TEXT, "${article!!.title}\n${article!!.url}")
                        }
                        context.startActivity(Intent.createChooser(intent, "分享文章"))
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "分享",
                            tint = textColor
                        )
                    }
                    IconButton(onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(article!!.url)))
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInBrowser,
                            contentDescription = "外部浏览器打开",
                            tint = textColor
                        )
                    }
                }
            }

            if (!webMode) {
                LinearProgressIndicator(
                    progress = { readProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.Transparent
                )
            }

            // Content Area
            val currentArticle = article
            if (currentArticle == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (webMode) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            webViewClient = WebViewClient()
                            getSettings().let { ws ->
                                @Suppress("SetJavaScriptEnabled")
                                ws.javaScriptEnabled = true
                                ws.domStorageEnabled = true
                            }
                            loadUrl(currentArticle.url)
                        }
                    }
                )
            } else {
                val paragraphs = remember(fullContent, currentArticle.summary) {
                    (fullContent ?: currentArticle.summary)
                        .split("\n\n")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "header") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${currentArticle.category} · 约 ${currentArticle.readMinutes} 分钟",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = currentArticle.title,
                                style = MaterialTheme.typography.headlineLarge,
                                color = textColor
                            )
                            if (currentArticle.aiReason.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.65f))
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 3.dp)
                                            .width(3.dp)
                                            .height(16.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                    Text(
                                        text = currentArticle.aiReason,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = textColor
                                    )
                                }
                            }
                            if (!currentArticle.imageUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = currentArticle.imageUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                )
                            }
                            Text(
                                text = "轻点任意段落可保存为摘录笔记",
                                style = MaterialTheme.typography.labelSmall,
                                color = secondaryTextColor
                            )
                        }
                    }

                    if (isLoadingBody) {
                        item(key = "loading") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("正在智能提取纯净正文…", style = MaterialTheme.typography.bodySmall, color = secondaryTextColor)
                            }
                        }
                    }

                    if (!loadError.isNullOrBlank()) {
                        item(key = "err") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "正文提取受限，当前显示摘要",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = secondaryTextColor
                                    )
                                    TextButton(onClick = { webMode = true }) {
                                        Text("查看原网页")
                                    }
                                }
                            }
                        }
                    }

                    items(paragraphs) { block ->
                        ReaderParagraphBlock(
                            block = block,
                            fontSizeSp = settings.readerFontSizeSp,
                            lineHeightMultiplier = settings.readerLineHeightMultiplier,
                            textColor = textColor,
                            secondaryColor = secondaryTextColor,
                            onTapHighlight = { highlightTargetText = it }
                        )
                    }
                }
            }
        }

        // Bottom M3E Floating Reader Toolbar (Thumb-Zone!)
        if (article != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp)
            ) {
                Surface(
                    modifier = Modifier.shadow(10.dp, RoundedCornerShape(32.dp)),
                    shape = RoundedCornerShape(32.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.clickable { showAiSheet = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "伴读",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        IconButton(onClick = { showStyleSheet = true }) {
                            Icon(
                                imageVector = Icons.Rounded.FormatSize,
                                contentDescription = "排版设置",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = {
                            scope.launch {
                                repository.toggleBookmark(article!!.id, article!!.isBookmarked)
                            }
                        }) {
                            Icon(
                                imageVector = if (article!!.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = "收藏",
                                tint = if (article!!.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }

    // AI Companion Sheet
    if (showAiSheet && article != null) {
        AiCompanionBottomSheet(
            articleTitle = article!!.title,
            onDismiss = { showAiSheet = false },
            onAsk = { prompt, history, preferDeepSeek ->
                repository.askAiAboutArticle(
                    article = article!!,
                    content = fullContent ?: article!!.summary,
                    prompt = prompt,
                    history = history,
                    preferDeepSeek = preferDeepSeek
                )
            }
        )
    }

    // Reader Style Sheet
    if (showStyleSheet) {
        ModalBottomSheet(onDismissRequest = { showStyleSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "阅读排版",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                OneUiWideSliderRow(
                    label = "字号大小",
                    valueText = "${settings.readerFontSizeSp.toInt()} sp",
                    value = settings.readerFontSizeSp,
                    valueRange = 14f..24f,
                    onValueChange = { v ->
                        scope.launch { repository.updateSettings { it.copy(readerFontSizeSp = v) } }
                    }
                )
                OneUiWideSliderRow(
                    label = "行间距",
                    valueText = "%.2f×".format(settings.readerLineHeightMultiplier),
                    value = settings.readerLineHeightMultiplier,
                    valueRange = 1.35f..2.1f,
                    onValueChange = { v ->
                        scope.launch { repository.updateSettings { it.copy(readerLineHeightMultiplier = v) } }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "阅读纸张主题",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReaderTheme.entries.forEach { theme ->
                        FilterChip(
                            selected = settings.readerTheme == theme,
                            onClick = {
                                scope.launch { repository.updateSettings { it.copy(readerTheme = theme) } }
                            },
                            label = { Text(theme.title, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    // Save Highlight Dialog
    if (highlightTargetText != null && article != null) {
        var noteText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { highlightTargetText = null },
            title = { Text("保存摘录笔记") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Text(
                            text = highlightTargetText.orEmpty().take(240),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("添加批注（可选）") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        repository.addHighlight(
                            articleId = article!!.id,
                            articleTitle = article!!.title,
                            quote = highlightTargetText.orEmpty(),
                            note = noteText
                        )
                        highlightTargetText = null
                    }
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { highlightTargetText = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun ReaderParagraphBlock(
    block: String,
    fontSizeSp: Float,
    lineHeightMultiplier: Float,
    textColor: Color,
    secondaryColor: Color,
    onTapHighlight: (String) -> Unit
) {
    when {
        block.startsWith("## ") -> {
            Text(
                text = block.removePrefix("## "),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = (fontSizeSp + 4f).sp,
                    fontWeight = FontWeight.Bold
                ),
                color = textColor,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        block.startsWith("### ") -> {
            Text(
                text = block.removePrefix("### "),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = (fontSizeSp + 2f).sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = textColor
            )
        }
        block.startsWith("> ") -> {
            val quote = block.removePrefix("> ")
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onTapHighlight(quote) }
            ) {
                Text(
                    text = quote,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = (fontSizeSp - 1f).sp,
                        lineHeight = ((fontSizeSp - 1f) * lineHeightMultiplier).sp
                    ),
                    color = secondaryColor,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
        else -> {
            Text(
                text = block,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * lineHeightMultiplier).sp
                ),
                color = textColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onTapHighlight(block) }
                    .padding(vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun AiCompanionBottomSheet(
    articleTitle: String,
    onDismiss: () -> Unit,
    onAsk: suspend (String, List<AiChatMessage>, Boolean) -> Result<com.pulsebrief.data.remote.ai.AiTextResult>
) {
    val scope = rememberCoroutineScope()
    val messages = remember { mutableStateListOf<AiChatMessage>() }
    var input by remember { mutableStateOf("") }
    var preferDeepSeek by remember { mutableStateOf(true) }
    var isThinking by remember { mutableStateOf(false) }

    fun submit(prompt: String) {
        if (prompt.isBlank() || isThinking) return
        val historySnapshot = messages.toList()
        messages += AiChatMessage(isUser = true, content = prompt)
        input = ""
        scope.launch {
            isThinking = true
            onAsk(prompt, historySnapshot, preferDeepSeek)
                .onSuccess { res ->
                    messages += AiChatMessage(isUser = false, content = res.text, provider = res.providerLabel)
                }
                .onFailure { err ->
                    messages += AiChatMessage(isUser = false, content = "请求失败：${err.message}", provider = "提示")
                }
            isThinking = false
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI 伴读助手", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = articleTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = preferDeepSeek,
                        onClick = { preferDeepSeek = true },
                        label = { Text("DeepSeek") }
                    )
                    FilterChip(
                        selected = !preferDeepSeek,
                        onClick = { preferDeepSeek = false },
                        label = { Text("Gemini") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            val quickPrompts = listOf("用三句话总结核心内容", "拆解关键观点与论据", "翻译成流畅中文", "这篇文章有哪些局限或反方视角？")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickPrompts) { p ->
                    AssistChip(onClick = { submit(p) }, label = { Text(p) })
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (msg.isUser) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                if (!msg.isUser && msg.provider.isNotBlank()) {
                                    Text(
                                        text = msg.provider,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                }
                                Text(text = msg.content, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                if (isThinking) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("正在思考…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("针对本文自由提问…") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    singleLine = true
                )
                IconButton(
                    onClick = { submit(input) },
                    enabled = input.isNotBlank() && !isThinking,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "发送",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}
