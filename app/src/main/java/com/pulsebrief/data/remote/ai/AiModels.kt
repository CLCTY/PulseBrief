package com.pulsebrief.data.remote.ai

import com.pulsebrief.domain.model.CandidateArticle
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class CuratedItemDto(
    val id: String,
    val title: String,
    val reason: String,
    val summary: String,
    val category: String = "科技前沿",
    val score: Int = 80,
    val readMinutes: Int = 4
)

@Serializable
data class CurationResponseDto(
    val headline: String = "今日精选简报",
    val briefPoints: List<String> = emptyList(),
    val items: List<CuratedItemDto> = emptyList()
)

data class AiCurationResult(
    val response: CurationResponseDto,
    val providerLabel: String,
    val tokensUsed: Long
)

data class AiTextResult(
    val text: String,
    val providerLabel: String,
    val tokensUsed: Long
)

object AiJsonHelper {
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    fun extractJsonBlock(raw: String): String {
        val trimmed = raw.trim()
        val fenceRegex = Regex("```(?:json)?\\s*([\\s\\S]*?)```")
        val fenced = fenceRegex.find(trimmed)?.groupValues?.getOrNull(1)?.trim()
        if (!fenced.isNullOrBlank()) return fenced

        val firstBrace = trimmed.indexOf('{')
        val lastBrace = trimmed.lastIndexOf('}')
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            return trimmed.substring(firstBrace, lastBrace + 1)
        }
        return trimmed
    }

    fun buildCurationPrompt(
        candidates: List<CandidateArticle>,
        interests: List<String>,
        blocked: List<String>,
        dislikedSources: List<String>,
        targetCount: Int
    ): String {
        val candidateLines = candidates.take(45).joinToString("\n") { c ->
            "- id: ${c.tempId} | source: ${c.sourceName} | category: ${c.category} | title: ${c.title} | snippet: ${c.snippet.take(140)}"
        }
        return """
你是一位顶级的中文科技与深度阅读主编。请从下面的真实候选文章列表中，结合用户兴趣，精选最有价值的 $targetCount 篇文章，并撰写「今日简报」。

用户兴趣方向：${interests.joinToString("、")}
用户屏蔽关键词：${blocked.joinToString("、").ifBlank { "无" }}
用户近期不感兴趣的来源（请降低权重）：${dislikedSources.distinct().joinToString("、").ifBlank { "无" }}

候选文章列表：
$candidateLines

严格要求：
1. 只能从上述候选列表中选择文章，必须原样保留每篇文章的 `id`，绝对不要编造不存在的文章。
2. 如果是英文文章，请把 `title` 翻译为自然凝练的中文标题。
3. 为每篇文章写一句有洞察力的 `reason`（推荐理由，20~45字）和一段简明 `summary`（60~120字）。
4. `headline` 是今日简报的一句话总标题（12~24字），`briefPoints` 是 3~4 条今日核心看点（每条 25~50 字）。
5. 仅输出合法 JSON，不要输出任何额外解释文字，格式如下：
{
  "headline": "今日焦点一句话标题",
  "briefPoints": ["看点1", "看点2", "看点3"],
  "items": [
    {
      "id": "候选文章原始id",
      "title": "中文标题",
      "reason": "推荐理由",
      "summary": "中文摘要",
      "category": "AI 与大模型",
      "score": 95,
      "readMinutes": 5
    }
  ]
}
        """.trimIndent()
    }
}
