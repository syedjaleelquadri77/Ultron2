package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AssistantDeviceActions
import com.example.ui.theme.CodeBackground
import com.example.ui.theme.CodeComment
import com.example.ui.theme.CodeKeyword
import com.example.ui.theme.CodeNumber
import com.example.ui.theme.CodePlain
import com.example.ui.theme.CodeString
import com.example.ui.theme.CodeType
import com.example.ui.theme.GlassBorderCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.UltronCyan
import kotlinx.coroutines.delay

private sealed interface MarkdownSegment {
    data class TextBlock(val text: String) : MarkdownSegment
    data class CodeBlock(val language: String, val code: String) : MarkdownSegment
}

private fun parseMarkdownSegments(input: String): List<MarkdownSegment> {
    val segments = mutableListOf<MarkdownSegment>()
    val regex = Regex("```([a-zA-Z0-9+#_-]*)\\n?([\\s\\S]*?)```")
    var lastIndex = 0
    for (match in regex.findAll(input)) {
        if (match.range.first > lastIndex) {
            val prose = input.substring(lastIndex, match.range.first).trim()
            if (prose.isNotEmpty()) segments.add(MarkdownSegment.TextBlock(prose))
        }
        val lang = match.groupValues[1].trim().ifBlank { "code" }
        val code = match.groupValues[2].trimEnd()
        segments.add(MarkdownSegment.CodeBlock(lang, code))
        lastIndex = match.range.last + 1
    }
    if (lastIndex < input.length) {
        val tail = input.substring(lastIndex).trim()
        if (tail.isNotEmpty()) segments.add(MarkdownSegment.TextBlock(tail))
    }
    if (segments.isEmpty() && input.isNotBlank()) {
        segments.add(MarkdownSegment.TextBlock(input))
    }
    return segments
}

@Composable
fun MarkdownMessageContent(
    text: String,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    val segments = remember(text) { parseMarkdownSegments(text) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        segments.forEach { segment ->
            when (segment) {
                is MarkdownSegment.TextBlock -> {
                    val lines = segment.text.lines()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        lines.forEach { line ->
                            val trimmed = line.trimStart()
                            when {
                                trimmed.startsWith("### ") -> {
                                    Text(
                                        text = buildInlineMarkdown(trimmed.removePrefix("### "), UltronCyan),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = UltronCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                trimmed.startsWith("## ") -> {
                                    Text(
                                        text = buildInlineMarkdown(trimmed.removePrefix("## "), textColor),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = textColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                trimmed.startsWith("# ") -> {
                                    Text(
                                        text = buildInlineMarkdown(trimmed.removePrefix("# "), textColor),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = textColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = UltronCyan
                                        )
                                        Text(
                                            text = buildInlineMarkdown(trimmed.drop(2), textColor),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = textColor
                                        )
                                    }
                                }
                                trimmed.isBlank() -> Spacer(modifier = Modifier.height(2.dp))
                                else -> {
                                    Text(
                                        text = buildInlineMarkdown(line, textColor),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = textColor
                                    )
                                }
                            }
                        }
                    }
                }
                is MarkdownSegment.CodeBlock -> {
                    SyntaxHighlightedCodeCard(
                        code = segment.code,
                        language = segment.language
                    )
                }
            }
        }
    }
}

private fun buildInlineMarkdown(line: String, baseColor: Color): AnnotatedString = buildAnnotatedString {
    val tokenRegex = Regex("(`[^`]+`|\\*\\*[^*]+\\*\\*|\\*[^*]+\\*)")
    var idx = 0
    for (match in tokenRegex.findAll(line)) {
        if (match.range.first > idx) {
            withStyle(SpanStyle(color = baseColor)) {
                append(line.substring(idx, match.range.first))
            }
        }
        val token = match.value
        when {
            token.startsWith("`") && token.endsWith("`") -> {
                withStyle(
                    SpanStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        color = UltronCyan,
                        background = Color(0xFF151C36),
                        fontSize = 13.sp
                    )
                ) {
                    append(" ${token.drop(1).dropLast(1)} ")
                }
            }
            token.startsWith("**") && token.endsWith("**") -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = baseColor)) {
                    append(token.drop(2).dropLast(2))
                }
            }
            token.startsWith("*") && token.endsWith("*") -> {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = baseColor)) {
                    append(token.drop(1).dropLast(1))
                }
            }
        }
        idx = match.range.last + 1
    }
    if (idx < line.length) {
        withStyle(SpanStyle(color = baseColor)) {
            append(line.substring(idx))
        }
    }
}

@Composable
fun SyntaxHighlightedCodeCard(
    code: String,
    language: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800L)
            copied = false
        }
    }

    val highlighted = remember(code, language) {
        highlightCodeSyntax(code, language)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = CodeBackground,
        border = BorderStroke(1.dp, GlassBorderCyan)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E1428))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = null,
                        tint = UltronCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = language.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = UltronCyan
                    )
                }
                TextButton(
                    onClick = {
                        AssistantDeviceActions.copyToClipboard(context, "ULTRON Code", code)
                        copied = true
                    }
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = "Copy code",
                        tint = if (copied) SuccessMint else UltronCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = if (copied) "Copied" else "Copy",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (copied) SuccessMint else UltronCyan
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                Text(
                    text = highlighted,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp
                )
            }
        }
    }
}

private val COMMON_KEYWORDS = setOf(
    "fun", "val", "var", "class", "data", "object", "interface", "sealed", "enum", "override",
    "private", "public", "protected", "internal", "return", "if", "else", "when", "for", "while",
    "in", "is", "as", "import", "package", "suspend", "companion", "try", "catch", "finally",
    "def", "lambda", "from", "elif", "pass", "break", "continue", "with", "yield", "async", "await",
    "None", "True", "False", "self", "print", "function", "const", "let", "export", "default",
    "switch", "case", "new", "this", "static", "void", "final", "extends", "implements", "throws",
    "true", "false", "null", "int", "float", "double", "boolean", "string", "char"
)

private val COMMON_TYPES = setOf(
    "String", "Int", "Long", "Float", "Double", "Boolean", "List", "Map", "Set", "Unit",
    "Any", "Nothing", "Result", "Flow", "StateFlow", "ViewModel", "Composable", "Modifier",
    "Promise", "Array", "Object", "Integer", "System", "Math", "Exception", "Error"
)

private fun highlightCodeSyntax(code: String, language: String): AnnotatedString = buildAnnotatedString {
    val isHtmlOrCss = language.lowercase() in listOf("html", "xml", "css")
    val tokenPattern = if (isHtmlOrCss) {
        Regex("(<!--[\\s\\S]*?-->|/\\*[\\s\\S]*?\\*/|</?[a-zA-Z0-9_-]+|>|\"[^\"]*\"|'[^']*'|#[0-9a-fA-F]{3,8}|\\b\\d+(\\.\\d+)?(px|em|rem|%|vh|vw)?\\b|[a-zA-Z-]+(?=\\s*:))")
    } else {
        Regex("(//[^\\n]*|#[^\\n]*|/\\*[\\s\\S]*?\\*/|\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*'|\\b\\d+(\\.\\d+)?\\b|\\b[A-Za-z_][A-Za-z0-9_]*\\b)")
    }

    var cursor = 0
    for (m in tokenPattern.findAll(code)) {
        if (m.range.first > cursor) {
            withStyle(SpanStyle(color = CodePlain)) {
                append(code.substring(cursor, m.range.first))
            }
        }
        val tok = m.value
        val style = when {
            tok.startsWith("//") || tok.startsWith("/*") || tok.startsWith("<!--") ||
                (tok.startsWith("#") && !isHtmlOrCss) -> SpanStyle(color = CodeComment, fontStyle = FontStyle.Italic)
            tok.startsWith("\"") || tok.startsWith("'") -> SpanStyle(color = CodeString)
            isHtmlOrCss && (tok.startsWith("<") || tok == ">") -> SpanStyle(color = CodeKeyword, fontWeight = FontWeight.SemiBold)
            isHtmlOrCss && tok.startsWith("#") -> SpanStyle(color = CodeNumber)
            tok.firstOrNull()?.isDigit() == true -> SpanStyle(color = CodeNumber)
            tok in COMMON_KEYWORDS -> SpanStyle(color = CodeKeyword, fontWeight = FontWeight.SemiBold)
            tok in COMMON_TYPES || (isHtmlOrCss && !tok.startsWith("<")) -> SpanStyle(color = CodeType)
            else -> SpanStyle(color = CodePlain)
        }
        withStyle(style) { append(tok) }
        cursor = m.range.last + 1
    }
    if (cursor < code.length) {
        withStyle(SpanStyle(color = CodePlain)) {
            append(code.substring(cursor))
        }
    }
}
