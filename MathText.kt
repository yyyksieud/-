package com.solverai.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun FormattedSolutionView(
    markdown: String,
    fontScale: Float,
    modifier: Modifier = Modifier
) {
    val sections = parseSections(markdown)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        sections.forEach { (title, body) ->
            val isAnswer = title.contains("Ответ", ignoreCase = true)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (isAnswer)
                        MaterialTheme.colorScheme.primaryContainer
                    else
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    if (title.isNotBlank()) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = (16f * fontScale).sp
                            ),
                            color = if (isAnswer)
                                MaterialTheme.colorScheme.onPrimaryContainer
                            else
                                MaterialTheme.colorScheme.primary
                        )
                    }
                    if (body.isNotBlank()) {
                        Text(
                            text = prettifyMath(body),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = (15f * fontScale).sp,
                                lineHeight = (22f * fontScale).sp
                            ),
                            color = if (isAnswer)
                                MaterialTheme.colorScheme.onPrimaryContainer
                            else
                                MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = if (title.isNotBlank()) 6.dp else 0.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun parseSections(text: String): List<Pair<String, String>> {
    val lines = text.lines()
    val result = mutableListOf<Pair<String, String>>()
    var currentTitle = ""
    val buffer = StringBuilder()

    for (raw in lines) {
        val trimmed = raw.trim()
        if (trimmed.startsWith("## ") || trimmed.startsWith("### ")) {
            if (currentTitle.isNotBlank() || buffer.isNotBlank()) {
                result.add(currentTitle to buffer.toString().trim())
            }
            currentTitle = trimmed.removePrefix("### ").removePrefix("## ").trim()
            buffer.clear()
        } else {
            buffer.appendLine(raw)
        }
    }
    if (currentTitle.isNotBlank() || buffer.isNotBlank()) {
        result.add(currentTitle to buffer.toString().trim())
    }
    return if (result.isEmpty()) listOf("" to text) else result
}

private fun prettifyMath(input: String): String {
    return input
        .replace("**", "")
        .replace("$$", "")
        .replace("\\cdot", "·")
        .replace("\\times", "×")
        .replace("\\div", "÷")
        .replace("\\sqrt", "√")
        .replace("\\pi", "π")
        .replace("\\alpha", "α")
        .replace("\\beta", "β")
        .replace("\\gamma", "γ")
        .replace("\\Delta", "Δ")
        .replace("\\leq", "≤")
        .replace("\\geq", "≥")
        .replace("\\neq", "≠")
        .replace("\\approx", "≈")
        .replace("\\rightarrow", "→")
        .replace("\\infty", "∞")
}
