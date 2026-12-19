package com.pulsebrief.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulsebrief.data.repository.PulseBriefRepository
import com.pulsebrief.domain.model.Article
import com.pulsebrief.ui.components.OneUiCollapsingScaffold
import com.pulsebrief.ui.components.OneUiGroupedCard
import kotlinx.coroutines.launch

@Composable
fun LibraryScreen(
    repository: PulseBriefRepository,
    onOpenArticle: (String) -> Unit,
    onOpenBriefDate: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    val bookmarked by repository.observeBookmarked().collectAsState(initial = emptyList())
    val briefs by repository.observeAllBriefs().collectAsState(initial = emptyList())
    val highlights by repository.observeAllHighlights().collectAsState(initial = emptyList())
    val history by repository.observeReadHistory().collectAsState(initial = emptyList())
    val searchResults by repository.searchArticles(searchQuery).collectAsState(initial = emptyList())

    val tabs = listOf("收藏", "往期日报", "摘录笔记", "阅读历史")

    OneUiCollapsingScaffold(
        title = "归档与收藏",
        subtitle = "已收藏 ${bookmarked.size} 篇 · 摘录 ${highlights.size} 条"
    ) { topContentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topContentPadding, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "search_bar") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("搜索文章标题、摘要、来源或标签…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "清除")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (searchQuery.isNotBlank()) {
                if (searchResults.isEmpty()) {
                    item { EmptyLibraryHint("未找到包含「$searchQuery」的文章") }
                } else {
                    items(searchResults, key = { it.id }) { article ->
                        CompactArticleItem(
                            article = article,
                            onClick = { onOpenArticle(article.id) },
                            onToggleBookmark = {
                                scope.launch { repository.toggleBookmark(article.id, article.isBookmarked) }
                            }
                        )
                    }
                }
            } else {
                item(key = "tabs") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(tabs.indices.toList()) { idx ->
                            val selected = selectedTab == idx
                            FilterChip(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                label = { Text(tabs[idx], style = MaterialTheme.typography.labelLarge) },
                                shape = RoundedCornerShape(if (selected) 12.dp else 22.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                                ),
                                border = null
                            )
                        }
                    }
                }

                when (selectedTab) {
                    0 -> {
                        if (bookmarked.isEmpty()) {
                            item { EmptyLibraryHint("还没有收藏文章，在推荐流或阅读页点击书签即可收藏") }
                        } else {
                            items(bookmarked, key = { it.id }) { article ->
                                CompactArticleItem(
                                    article = article,
                                    onClick = { onOpenArticle(article.id) },
                                    onToggleBookmark = {
                                        scope.launch { repository.toggleBookmark(article.id, article.isBookmarked) }
                                    }
                                )
                            }
                        }
                    }
                    1 -> {
                        if (briefs.isEmpty()) {
                            item { EmptyLibraryHint("暂无往期日报，先去首页生成今日推荐吧") }
                        } else {
                            items(briefs, key = { it.dateKey }) { brief ->
                                OneUiGroupedCard(
                                    modifier = Modifier.clickable { onOpenBriefDate(brief.dateKey) }
                                ) {
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        Text(
                                            text = "第 ${brief.issueNumber} 期 · ${brief.dateKey}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = brief.headline,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        if (brief.summaryPoints.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = brief.summaryPoints.first(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        if (highlights.isEmpty()) {
                            item { EmptyLibraryHint("暂无摘录，在阅读页轻点任意段落即可保存灵感") }
                        } else {
                            items(highlights, key = { it.id }) { hl ->
                                OneUiGroupedCard {
                                    Column(modifier = Modifier.padding(18.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = hl.articleTitle,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { onOpenArticle(hl.articleId) }
                                            )
                                            IconButton(
                                                onClick = { scope.launch { repository.deleteHighlight(hl.id) } },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "删除",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "「${hl.quote}」",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (hl.note.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "批注：${hl.note}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    3 -> {
                        if (history.isEmpty()) {
                            item { EmptyLibraryHint("暂无阅读历史") }
                        } else {
                            items(history, key = { it.id }) { article ->
                                CompactArticleItem(
                                    article = article,
                                    onClick = { onOpenArticle(article.id) },
                                    onToggleBookmark = {
                                        scope.launch { repository.toggleBookmark(article.id, article.isBookmarked) }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactArticleItem(
    article: Article,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    OneUiGroupedCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${article.sourceName} · ${article.dateKey}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = article.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (article.isBookmarked) {
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = "取消收藏",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryHint(text: String) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(24.dp)
        )
    }
}
