package com.example.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class ComposeCssStyle(
    val color: Color? = null,
    val fontSize: TextUnit? = null,
    val fontWeight: FontWeight? = null,
    val fontStyle: FontStyle? = null,
    val fontFamily: FontFamily? = null,
    val backgroundColor: Color? = null,
    val borderRadius: Dp? = null,
    val borderSize: Dp? = null,
    val borderColor: Color? = null,
    val padding: Dp? = null
)

object CssEngine {
    /**
     * Minimal CSS parser that extracts classes (e.g. ".my-class { color: #6C5CE7; font-size: 18sp; }")
     */
    fun parseCss(cssText: String): Map<String, ComposeCssStyle> {
        val stylesMap = mutableMapOf<String, ComposeCssStyle>()
        
        // Remove comments
        val cleanCss = cssText.replace(Regex("/\\*[\\s\\S]*?\\*/"), "")
        
        // Match selectors and their rules: selector { rules }
        val classRegex = Regex("(\\.?[a-zA-Z0-9_-]+)\\s*\\{([^}]+)\\}")
        val matches = classRegex.findAll(cleanCss)
        
        for (match in matches) {
            val rawSelector = match.groupValues[1].trim()
            // Clean class name (remove starting dot)
            val selector = if (rawSelector.startsWith(".")) rawSelector.substring(1) else rawSelector
            val rulesContent = match.groupValues[2].trim()
            
            val style = parseRules(rulesContent)
            stylesMap[selector] = style
        }
        
        return stylesMap
    }
    
    private fun parseRules(rulesString: String): ComposeCssStyle {
        var color: Color? = null
        var fontSize: TextUnit? = null
        var fontWeight: FontWeight? = null
        var fontStyle: FontStyle? = null
        var fontFamily: FontFamily? = null
        var backgroundColor: Color? = null
        var borderRadius: Dp? = null
        var borderSize: Dp? = null
        var borderColor: Color? = null
        var padding: Dp? = null
        
        val rules = rulesString.split(";")
        for (rule in rules) {
            if (rule.isBlank() || !rule.contains(":")) continue
            val parts = rule.split(":", limit = 2)
            val property = parts[0].trim().lowercase()
            val value = parts[1].trim().lowercase()
            
            try {
                when (property) {
                    "color" -> {
                        color = parseColor(value)
                    }
                    "font-size" -> {
                        val numeric = value.replace(Regex("[^0-9.]"), "").toFloatOrNull()
                        if (numeric != null) {
                            fontSize = numeric.sp
                        }
                    }
                    "font-weight" -> {
                        if (value == "bold" || value == "700" || value == "800") {
                            fontWeight = FontWeight.Bold
                        } else if (value == "semibold" || value == "600") {
                            fontWeight = FontWeight.SemiBold
                        } else if (value == "light" || value == "300") {
                            fontWeight = FontWeight.Light
                        } else {
                            fontWeight = FontWeight.Normal
                        }
                    }
                    "font-style" -> {
                        if (value == "italic") {
                            fontStyle = FontStyle.Italic
                        }
                    }
                    "font-family" -> {
                        if (value.contains("monospace") || value.contains("code") || value.contains("courier")) {
                            fontFamily = FontFamily.Monospace
                        } else if (value.contains("serif")) {
                            fontFamily = FontFamily.Serif
                        } else {
                            fontFamily = FontFamily.SansSerif
                        }
                    }
                    "background", "background-color" -> {
                        backgroundColor = parseColor(value)
                    }
                    "border-radius" -> {
                        val numeric = value.replace(Regex("[^0-9.]"), "").toFloatOrNull()
                        if (numeric != null) {
                            borderRadius = numeric.dp
                        }
                    }
                    "border" -> {
                        // Support standard syntax: "1dp solid #HEX"
                        val numeric = value.replace(Regex("[^0-9.]"), "").toFloatOrNull()
                        if (numeric != null) {
                            borderSize = numeric.dp
                        }
                        // Try to find a hex color in it
                        val hexMatch = Regex("#[0-9a-fA-F]{6}").find(value)
                        if (hexMatch != null) {
                            borderColor = parseColor(hexMatch.value)
                        }
                    }
                    "padding" -> {
                        val numeric = value.replace(Regex("[^0-9.]"), "").toFloatOrNull()
                        if (numeric != null) {
                            padding = numeric.dp
                        }
                    }
                }
            } catch (e: Exception) {
                // Gracefully ignore parse errors for a single property
            }
        }
        
        return ComposeCssStyle(
            color = color,
            fontSize = fontSize,
            fontWeight = fontWeight,
            fontStyle = fontStyle,
            fontFamily = fontFamily,
            backgroundColor = backgroundColor,
            borderRadius = borderRadius,
            borderSize = borderSize,
            borderColor = borderColor,
            padding = padding
        )
    }
    
    private fun parseColor(colorValue: String): Color? {
        val hex = colorValue.trim()
        if (hex.startsWith("#")) {
            return try {
                val fullHex = if (hex.length == 4) {
                    // Short form #f00 -> #ff0000
                    "#" + hex[1] + hex[1] + hex[2] + hex[2] + hex[3] + hex[3]
                } else {
                    hex
                }
                Color(android.graphics.Color.parseColor(fullHex))
            } catch (e: Exception) {
                null
            }
        }
        // Named color helpers
        return when (hex) {
            "red" -> Color(0xFFFF7675)
            "blue" -> Color(0xFF0984E3)
            "green" -> Color(0xFF00B894)
            "purple" -> Color(0xFF6C5CE7)
            "pink" -> Color(0xFFFD79A8)
            "yellow" -> Color(0xFFFDCB6E)
            "white" -> Color.White
            "black" -> Color.Black
            "gray" -> Color.Gray
            "transparent" -> Color.Transparent
            else -> null
        }
    }
}
