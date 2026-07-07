package com.example.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Core rendering components for the Multi-Language Workspace Template Engine.
 */

// 1. MDX / MARKDOWN RENDERER
@Composable
fun MdxRenderer(code: String) {
    val lines = remember(code) { code.split("\n") }
    var insideCodeBlock by remember(code) { mutableStateOf(false) }
    var codeBlockLines = remember { mutableStateListOf<String>() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        lines.forEach { rawLine ->
            val line = rawLine.trim()

            // Code block logic
            if (line.startsWith("```")) {
                if (insideCodeBlock) {
                    // Close code block
                    insideCodeBlock = false
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E2E))
                    ) {
                        Text(
                            text = codeBlockLines.joinToString("\n"),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            color = Color(0xFFCDD6F4),
                            modifier = Modifier
                                .padding(12.dp)
                                .horizontalScroll(rememberScrollState())
                        )
                    }
                    codeBlockLines.clear()
                } else {
                    insideCodeBlock = true
                }
                return@forEach
            }

            if (insideCodeBlock) {
                codeBlockLines.add(rawLine)
                return@forEach
            }

            // Standard Markdown parser
            when {
                line.startsWith("# ") -> {
                    Text(
                        text = line.removePrefix("# "),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                    )
                }
                line.startsWith("## ") -> {
                    Text(
                        text = line.removePrefix("## "),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                    )
                }
                line.startsWith("### ") -> {
                    Text(
                        text = line.removePrefix("### "),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                line.startsWith("---") || line.startsWith("***") -> {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                        thickness = 2.dp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                line.startsWith("> ") -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(topStart = 0.dp, topEnd = 8.dp, bottomEnd = 8.dp, bottomStart = 0.dp))
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(32.dp)
                                .background(Color(0xFF6C5CE7))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = line.removePrefix("> "),
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                        )
                    }
                }
                line.startsWith("- [ ] ") || line.startsWith("- [x] ") -> {
                    val isChecked = line.startsWith("- [x] ")
                    var checkedState by remember { mutableStateOf(isChecked) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = checkedState,
                            onCheckedChange = { checkedState = it },
                            colors = CheckboxDefaults.colors(checkedColor = Color(0xFF6C5CE7))
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isChecked) line.removePrefix("- [x] ") else line.removePrefix("- [ ] "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (checkedState) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                line.startsWith("- ") || line.startsWith("* ") -> {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth().padding(start = 8.dp)
                    ) {
                        Text("•", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color(0xFF6C5CE7))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = line.substring(2),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                line.isNotBlank() -> {
                    // Inline bold/italic mapping
                    val styledText = remember(line) { parseInlineMarkdown(line) }
                    Text(
                        text = styledText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }
    }
}

// Simple inline markdown bold/italic parser helper
private fun parseInlineMarkdown(text: String): String {
    // Simple regex stripping or replacements for preview representation
    return text
        .replace("**", "")
        .replace("*", "")
        .replace("`", "")
}


// 2. TAILWIND CSS + HTML MODE RENDERER
@Composable
fun TailwindHtmlRenderer(code: String) {
    val elements = remember(code) { parseSimpleHtml(code) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (elements.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.LightGray.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Write HTML/Tailwind templates above to render real-time design assets.",
                    textAlign = TextAlign.Center,
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
        } else {
            elements.forEach { item ->
                RenderTailwindElement(item)
            }
        }
    }
}

data class HtmlElement(
    val tag: String,
    val classes: List<String>,
    val content: String,
    val children: List<HtmlElement> = emptyList()
)

// Simplified HTML structural parser for common template design nodes
private fun parseSimpleHtml(html: String): List<HtmlElement> {
    val results = mutableListOf<HtmlElement>()
    val cleanHtml = html.replace("\n", " ").trim()

    // Find custom tags like <div class="...">Content</div>
    val tagRegex = Regex("<(div|p|h1|h2|h3|button|span|a)\\s*(?:class=\"([^\"]*)\")?\\s*>(.*?)</\\1>", RegexOption.IGNORE_CASE)
    val matches = tagRegex.findAll(cleanHtml)

    for (match in matches) {
        val tag = match.groupValues[1].lowercase()
        val classAttr = match.groupValues[2]
        val content = match.groupValues[3].trim()

        val classes = classAttr.split(" ").map { it.trim() }.filter { it.isNotEmpty() }

        // Recursive parsing for inner elements if any
        val innerChildren = if (content.contains("<")) parseSimpleHtml(content) else emptyList()

        results.add(
            HtmlElement(
                tag = tag,
                classes = classes,
                content = if (innerChildren.isEmpty()) content else "",
                children = innerChildren
            )
        )
    }

    // Fallback if no matching tags are found but there is text content
    if (results.isEmpty() && html.isNotBlank() && !html.trim().startsWith("<")) {
        results.add(HtmlElement("p", emptyList(), html.trim()))
    }

    return results
}

@Composable
fun RenderTailwindElement(item: HtmlElement) {
    val context = LocalContext.current

    // Resolve tailwind configurations
    var bgColor = Color.Transparent
    var textColor = MaterialTheme.colorScheme.onSurface
    var padding = 0.dp
    var margin = 0.dp
    var isBold = false
    var isSemiBold = false
    var fontSize = 15.sp
    var roundedRadius = 0.dp
    var isFullRound = false
    var borderSize = 0.dp
    var borderColor = Color.Transparent
    var isCenter = false
    var isFullWidth = true
    var shadowElevation = 0.dp
    var layoutCol = false
    var layoutRow = false

    item.classes.forEach { cls ->
        val c = cls.lowercase()
        when {
            // Bg color mappings
            c == "bg-white" -> bgColor = Color.White
            c == "bg-black" -> bgColor = Color.Black
            c == "bg-blue-500" -> bgColor = Color(0xFF3B82F6)
            c == "bg-blue-100" -> bgColor = Color(0xFFDBEAFE)
            c == "bg-red-500" -> bgColor = Color(0xFFEF4444)
            c == "bg-red-100" -> bgColor = Color(0xFFFEE2E2)
            c == "bg-green-500" -> bgColor = Color(0xFF10B981)
            c == "bg-green-100" -> bgColor = Color(0xFFD1FAE5)
            c == "bg-purple-600" -> bgColor = Color(0xFF7C3AED)
            c == "bg-purple-100" -> bgColor = Color(0xFFF3E8FF)
            c == "bg-indigo-600" -> bgColor = Color(0xFF4F46E5)
            c == "bg-indigo-100" -> bgColor = Color(0xFFE0E7FF)
            c == "bg-yellow-500" -> bgColor = Color(0xFFF59E0B)
            c == "bg-yellow-100" -> bgColor = Color(0xFFFEF3C7)
            c == "bg-slate-100" -> bgColor = Color(0xFFF1F5F9)
            c == "bg-slate-800" -> bgColor = Color(0xFF1E293B)

            // Text color mappings
            c == "text-white" -> textColor = Color.White
            c == "text-black" -> textColor = Color.Black
            c == "text-gray-500" -> textColor = Color(0xFF6B7280)
            c == "text-blue-600" -> textColor = Color(0xFF2563EB)
            c == "text-red-600" -> textColor = Color(0xFFDC2626)
            c == "text-green-700" -> textColor = Color(0xFF047857)
            c == "text-purple-700" -> textColor = Color(0xFF6D28D9)
            c == "text-indigo-700" -> textColor = Color(0xFF4338CA)
            c == "text-slate-900" -> textColor = Color(0xFF0F172A)

            // Padding
            c == "p-1" -> padding = 4.dp
            c == "p-2" -> padding = 8.dp
            c == "p-4" -> padding = 16.dp
            c == "p-6" -> padding = 24.dp
            c == "px-4" -> padding = 12.dp // vertical fallback handling standard padding modifier
            c == "py-2" -> padding = 8.dp

            // Margin
            c == "m-1" -> margin = 4.dp
            c == "m-2" -> margin = 8.dp
            c == "m-4" -> margin = 16.dp

            // Font sizes
            c == "text-xs" -> fontSize = 11.sp
            c == "text-sm" -> fontSize = 13.sp
            c == "text-lg" -> fontSize = 18.sp
            c == "text-xl" -> fontSize = 21.sp
            c == "text-2xl" -> fontSize = 25.sp
            c == "text-3xl" -> fontSize = 30.sp

            // Weights
            c == "font-bold" -> isBold = true
            c == "font-semibold" -> isSemiBold = true

            // Shapes
            c == "rounded" -> roundedRadius = 4.dp
            c == "rounded-md" -> roundedRadius = 8.dp
            c == "rounded-lg" -> roundedRadius = 12.dp
            c == "rounded-xl" -> roundedRadius = 16.dp
            c == "rounded-2xl" -> roundedRadius = 24.dp
            c == "rounded-full" -> isFullRound = true

            // Borders
            c == "border" -> { borderSize = 1.dp; borderColor = Color(0xFFE2E8F0) }
            c == "border-2" -> { borderSize = 2.dp; borderColor = Color(0xFFE2E8F0) }
            c == "border-blue-500" -> borderColor = Color(0xFF3B82F6)
            c == "border-purple-300" -> borderColor = Color(0xFFD8B4FE)
            c == "border-red-300" -> borderColor = Color(0xFFFCA5A5)

            // Alignment / Width
            c == "text-center" -> isCenter = true
            c == "w-auto" -> isFullWidth = false

            // Shadows
            c == "shadow-sm" -> shadowElevation = 2.dp
            c == "shadow" || c == "shadow-md" -> shadowElevation = 4.dp
            c == "shadow-lg" -> shadowElevation = 8.dp

            // Layout models
            c == "flex-col" || c == "grid" -> layoutCol = true
            c == "flex-row" || c == "flex" -> layoutRow = true
        }
    }

    // Set defaults from tags
    if (item.tag == "h1") {
        fontSize = 28.sp
        isBold = true
    } else if (item.tag == "h2") {
        fontSize = 22.sp
        isSemiBold = true
    } else if (item.tag == "h3") {
        fontSize = 18.sp
        isSemiBold = true
    } else if (item.tag == "button") {
        if (bgColor == Color.Transparent) bgColor = Color(0xFF6C5CE7)
        if (textColor == MaterialTheme.colorScheme.onSurface) textColor = Color.White
        if (padding == 0.dp) padding = 12.dp
        if (roundedRadius == 0.dp && !isFullRound) roundedRadius = 8.dp
    }

    val finalShape = if (isFullRound) CircleShape else RoundedCornerShape(roundedRadius)

    // Base Modifier setup
    var elementModifier = Modifier
        .then(if (isFullWidth) Modifier.fillMaxWidth() else Modifier.wrapContentWidth())
        .padding(vertical = margin)

    if (bgColor != Color.Transparent) {
        elementModifier = elementModifier
            .background(bgColor, finalShape)
    }

    if (borderSize > 0.dp) {
        elementModifier = elementModifier
            .border(borderSize, borderColor, finalShape)
    }

    if (padding > 0.dp) {
        elementModifier = elementModifier.padding(padding)
    }

    // Handle container rendering
    if (item.tag == "div" || item.tag == "button" || layoutRow || layoutCol) {
        val clickAction = if (item.tag == "button" || item.classes.contains("cursor-pointer")) {
            Modifier.clickable {
                Toast.makeText(context, "Clicked: " + item.content.ifEmpty { "Tailwind Container" }, Toast.LENGTH_SHORT).show()
            }
        } else Modifier

        if (layoutRow && !layoutCol) {
            Row(
                modifier = elementModifier.then(clickAction),
                horizontalArrangement = if (isCenter) Arrangement.Center else Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.children.isNotEmpty()) {
                    item.children.forEach { child ->
                        Box(modifier = Modifier.padding(end = 8.dp)) {
                            RenderTailwindElement(child)
                        }
                    }
                } else {
                    Text(
                        text = item.content,
                        style = TextStyle(
                            fontSize = fontSize,
                            fontWeight = if (isBold) FontWeight.Bold else if (isSemiBold) FontWeight.SemiBold else FontWeight.Normal,
                            color = textColor,
                            textAlign = if (isCenter) TextAlign.Center else TextAlign.Start
                        )
                    )
                }
            }
        } else {
            Column(
                modifier = elementModifier.then(clickAction),
                horizontalAlignment = if (isCenter) Alignment.CenterHorizontally else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (item.children.isNotEmpty()) {
                    item.children.forEach { child ->
                        RenderTailwindElement(child)
                    }
                } else {
                    Text(
                        text = item.content,
                        style = TextStyle(
                            fontSize = fontSize,
                            fontWeight = if (isBold) FontWeight.Bold else if (isSemiBold) FontWeight.SemiBold else FontWeight.Normal,
                            color = textColor,
                            textAlign = if (isCenter) TextAlign.Center else TextAlign.Start
                        )
                    )
                }
            }
        }
    } else {
        // Individual Text Nodes
        Text(
            text = item.content,
            modifier = elementModifier,
            style = TextStyle(
                fontSize = fontSize,
                fontWeight = if (isBold) FontWeight.Bold else if (isSemiBold) FontWeight.SemiBold else FontWeight.Normal,
                color = textColor,
                textAlign = if (isCenter) TextAlign.Center else TextAlign.Start
            )
        )
    }
}


// 3. STREAMLIT (PYTHON) MODE SIMULATOR ENGINE
@Composable
fun StreamlitRenderer(code: String) {
    val context = LocalContext.current
    val lines = remember(code) { code.split("\n") }

    // Streamlit reactive state container mapped locally!
    val streamlitInputs = remember { mutableStateMapOf<String, Any>() }

    // Variable maps to link variable definitions (e.g., name = st.text_input("Name")) to their state key
    val variableBinding = remember { mutableMapOf<String, String>() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // App header banner
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(Color(0xFFFF4B4B), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = "Streamlit App Sandbox",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFF4B4B)
                )
            }
            Box(
                modifier = Modifier
                    .background(Color(0xFFE1F5FE), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text("Python 3.10 Sandboxed", fontSize = 10.sp, color = Color(0xFF0288D1), fontWeight = FontWeight.Bold)
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

        // Intercept bindings first
        lines.forEach { rawLine ->
            val line = rawLine.trim()
            if (line.contains("=") && line.contains("st.")) {
                val parts = line.split("=", limit = 2)
                val variableName = parts[0].trim()
                val rhs = parts[1].trim()

                // Extract label
                val labelMatch = Regex("st\\.[a-zA-Z0-9_]+\\(\\s*\"([^\"]*)\"").find(rhs)
                if (labelMatch != null) {
                    val label = labelMatch.groupValues[1]
                    variableBinding[variableName] = label
                }
            }
        }

        // Execute and render the script lines
        lines.forEach { rawLine ->
            val line = rawLine.trim()

            // Skip comments or import lines
            if (line.startsWith("#") || line.startsWith("import") || line.startsWith("from")) {
                return@forEach
            }

            // Extract function and parameters
            // Support: st.title("Label"), st.write("Text"), etc.
            val funcRegex = Regex("st\\.([a-zA-Z0-9_]+)\\((.*)\\)")
            val match = funcRegex.find(line)

            if (match != null) {
                val funcName = match.groupValues[1]
                val argsContent = match.groupValues[2]

                // Extract string label if present
                val stringMatch = Regex("\"([^\"]*)\"|'([^']*)'").find(argsContent)
                val strLabel = stringMatch?.groupValues?.get(1)?.ifEmpty { stringMatch.groupValues.getOrNull(2) } ?: argsContent

                // String interpolation helper using bound variables
                val interpolatedLabel = remember(strLabel, streamlitInputs) {
                    var out = strLabel
                    variableBinding.forEach { (varName, inputLabel) ->
                        val inputVal = streamlitInputs[inputLabel]?.toString() ?: ""
                        out = out.replace(varName, inputVal)
                        out = out.replace("f\"{${varName}}\"", inputVal)
                        out = out.replace("{${varName}}", inputVal)
                    }
                    out
                }

                when (funcName) {
                    "title" -> {
                        Text(
                            text = interpolatedLabel,
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    "header" -> {
                        Text(
                            text = interpolatedLabel,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    "subheader" -> {
                        Text(
                            text = interpolatedLabel,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    "text", "write" -> {
                        Text(
                            text = interpolatedLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    "success" -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                            border = BorderStroke(1.dp, Color(0xFF81C784))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32))
                                Text(text = interpolatedLabel, color = Color(0xFF1B5E20), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    "info" -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
                            border = BorderStroke(1.dp, Color(0xFF64B5F6))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF1565C0))
                                Text(text = interpolatedLabel, color = Color(0xFF0D47A1), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    "warning" -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDE7)),
                            border = BorderStroke(1.dp, Color(0xFFFFF176))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFFBC02D))
                                Text(text = interpolatedLabel, color = Color(0xFFF57F17), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    "error" -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                            border = BorderStroke(1.dp, Color(0xFFE57373))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Error, contentDescription = null, tint = Color(0xFFC62828))
                                Text(text = interpolatedLabel, color = Color(0xFFB71C1C), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    "button" -> {
                        val counterKey = "btn_clicks_$interpolatedLabel"
                        var clicks by remember { mutableStateOf(0) }
                        Button(
                            onClick = {
                                clicks++
                                streamlitInputs[counterKey] = clicks
                                Toast.makeText(context, "Streamlit Action Triggered: $interpolatedLabel ($clicks)", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4B4B)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.FlashOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "$interpolatedLabel ($clicks clicks)")
                        }
                    }
                    "checkbox" -> {
                        val key = interpolatedLabel
                        var isChecked by remember { mutableStateOf(false) }
                        
                        // Sync with global inputs
                        LaunchedEffect(isChecked) {
                            streamlitInputs[key] = isChecked
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { isChecked = it },
                                colors = CheckboxDefaults.colors(checkedColor = Color(0xFFFF4B4B))
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = interpolatedLabel, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    "text_input" -> {
                        val key = interpolatedLabel
                        var textValue by remember { mutableStateOf("") }

                        // Sync with global inputs
                        LaunchedEffect(textValue) {
                            streamlitInputs[key] = textValue
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(text = interpolatedLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = textValue,
                                onValueChange = { textValue = it },
                                textStyle = MaterialTheme.typography.bodyMedium,
                                placeholder = { Text("Type input parameter...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFFFF4B4B),
                                    focusedLabelColor = Color(0xFFFF4B4B)
                                )
                            )
                        }
                    }
                    "slider" -> {
                        val key = interpolatedLabel
                        // Parse slider limits (e.g. "Age", 0, 100)
                        val numbers = argsContent.split(",").map { it.replace(Regex("[^0-9.]"), "").toFloatOrNull() }.filterNotNull()
                        val min = numbers.getOrNull(0) ?: 0f
                        val max = numbers.getOrNull(1) ?: 100f
                        var sliderVal by remember { mutableStateOf((min + max) / 2f) }

                        // Sync with global inputs
                        LaunchedEffect(sliderVal) {
                            streamlitInputs[key] = sliderVal.toInt()
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(text = interpolatedLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(text = "${sliderVal.toInt()}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFF4B4B), fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = sliderVal,
                                onValueChange = { sliderVal = it },
                                valueRange = min..max,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(0xFFFF4B4B),
                                    activeTrackColor = Color(0xFFFF4B4B)
                                )
                            )
                        }
                    }
                    "line_chart", "bar_chart" -> {
                        // Renders a high quality visual canvas chart!
                        // Support raw lists like `[10, 30, 20, 55, 40]` inside arguments
                        val isBar = funcName == "bar_chart"
                        val dataPoints = remember(argsContent) {
                            val listMatch = Regex("\\[([^\\]]*)\\]").find(argsContent)
                            if (listMatch != null) {
                                listMatch.groupValues[1].split(",")
                                    .map { it.trim().toFloatOrNull() ?: 0f }
                            } else {
                                listOf(15f, 42f, 28f, 75f, 50f, 95f) // default preset
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (isBar) "📊 Reactive Streamlit Bar Chart" else "📈 Reactive Streamlit Line Chart",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray
                            )
                            CustomVectorChart(dataPoints = dataPoints, isBar = isBar)
                        }
                    }
                    "dataframe", "table" -> {
                        // Render a beautiful grid/dataframe!
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("st.dataframe() Matrix", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFFFF4B4B))
                                Spacer(modifier = Modifier.height(6.dp))
                                
                                val rows = listOf(
                                    listOf("Index", "Metric Name", "Script Value", "Active Status"),
                                    listOf("1", "User Streak", "24 days", "Operational"),
                                    listOf("2", "Template Revisions", "12 saved", "Synced"),
                                    listOf("3", "Sync Integrity", "AES-256", "Secure")
                                )

                                rows.forEachIndexed { rIndex, row ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                if (rIndex == 0) Color(0xFFFF4B4B).copy(alpha = 0.08f)
                                                else if (rIndex % 2 == 0) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                                                else Color.Transparent
                                            )
                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        row.forEach { col ->
                                            Text(
                                                text = col,
                                                style = if (rIndex == 0) MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodySmall,
                                                color = if (rIndex == 0) Color(0xFFFF4B4B) else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (rIndex < rows.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


// PREMIUM CUSTOM GRADIENT CANVAS CHART FOR LINE & BAR GRAPHS
@Composable
fun CustomVectorChart(
    dataPoints: List<Float>,
    isBar: Boolean,
    modifier: Modifier = Modifier
) {
    val maxVal = remember(dataPoints) { dataPoints.maxOrNull()?.coerceAtLeast(1f) ?: 1f }
    val accentColor = if (isBar) Color(0xFFFF4B4B) else Color(0xFF6C5CE7)
    val gridColor = Color.Gray.copy(alpha = 0.15f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp)
            .background(Color.Black.copy(alpha = 0.03f), RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        val width = size.width
        val height = size.height
        val stepX = width / (dataPoints.size - 1).coerceAtLeast(1)

        // Draw horizontal grid lines
        for (i in 0..4) {
            val y = height * (i / 4f)
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        if (isBar) {
            // Draw Bar Chart
            val barWidth = (width / dataPoints.size) * 0.6f
            val spacing = (width / dataPoints.size) * 0.4f

            dataPoints.forEachIndexed { index, point ->
                val barHeight = height * (point / maxVal)
                val x = index * (barWidth + spacing) + spacing / 2

                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(accentColor, accentColor.copy(alpha = 0.3f))
                    ),
                    topLeft = Offset(x, height - barHeight),
                    size = Size(barWidth, barHeight)
                )

                // Outline
                drawRect(
                    color = accentColor,
                    topLeft = Offset(x, height - barHeight),
                    size = Size(barWidth, barHeight),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        } else {
            // Draw Line Chart
            val path = Path()
            val fillPath = Path()

            dataPoints.forEachIndexed { index, point ->
                val x = index * stepX
                val y = height - (height * (point / maxVal))

                if (index == 0) {
                    path.moveTo(x, y)
                    fillPath.moveTo(x, height)
                    fillPath.lineTo(x, y)
                } else {
                    path.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }

                if (index == dataPoints.lastIndex) {
                    fillPath.lineTo(x, height)
                    fillPath.close()
                }

                // Draw bullet circles at points
                drawCircle(
                    color = accentColor,
                    radius = 4.dp.toPx(),
                    center = Offset(x, y)
                )
            }

            // Draw line curve
            drawPath(
                path = path,
                color = accentColor,
                style = Stroke(width = 2.dp.toPx())
            )

            // Draw translucent gradient background
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(accentColor.copy(alpha = 0.25f), Color.Transparent)
                )
            )
        }
    }
}
