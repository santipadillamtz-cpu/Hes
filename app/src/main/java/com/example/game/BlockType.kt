package com.example.game

import androidx.compose.ui.graphics.Color

enum class BlockType(
    val id: String,
    val displayName: String,
    val topColor: Color,
    val leftColor: Color,
    val rightColor: Color,
    val isTransparent: Boolean = false,
    val alpha: Float = 1.0f,
    val hasTopGrassBand: Boolean = false,
    val hasBrickPattern: Boolean = false,
    val hasPlankLines: Boolean = false
) {
    PASTO(
        id = "pasto",
        displayName = "Pasto 🌿",
        topColor = Color(0xFF4CAF50), // Vibrant Green
        leftColor = Color(0xFF8D6E63), // Soil Brown
        rightColor = Color(0xFF6D4C41), // Darker Soil Brown
        hasTopGrassBand = true
    ),
    LADRILLO(
        id = "ladrillo",
        displayName = "Ladrillo 🧱",
        topColor = Color(0xFFE64A19), // Terracotta
        leftColor = Color(0xFFD84315),
        rightColor = Color(0xFFBF360C),
        hasBrickPattern = true
    ),
    MADERA(
        id = "madera",
        displayName = "Madera 🪵",
        topColor = Color(0xFFD7CCC8), // Light wood grain top
        leftColor = Color(0xFF8D6E63), // Bark Brown
        rightColor = Color(0xFF5D4037),
        hasPlankLines = true
    ),
    PIEDRA(
        id = "piedra",
        displayName = "Piedra 🪨",
        topColor = Color(0xFFB0BEC5), // Light Slate
        leftColor = Color(0xFF78909C), // Slate
        rightColor = Color(0xFF546E7A)
    ),
    VIDRIO(
        id = "vidrio",
        displayName = "Vidrio 💎",
        topColor = Color(0xFFE0F7FA), // Transparent Cyan
        leftColor = Color(0xFFB2EBF2),
        rightColor = Color(0xFF80DEEA),
        isTransparent = true,
        alpha = 0.5f
    ),
    AGUA(
        id = "agua",
        displayName = "Agua 💧",
        topColor = Color(0xFF4FC3F7), // Transparent Blue
        leftColor = Color(0xFF29B6F6),
        rightColor = Color(0xFF039BE5),
        isTransparent = true,
        alpha = 0.65f
    ),
    ARENA(
        id = "arena",
        displayName = "Arena 🏜️",
        topColor = Color(0xFFFFF59D), // Sand Yellow
        leftColor = Color(0xFFFFE082),
        rightColor = Color(0xFFFFD54F)
    ),
    ORO(
        id = "oro",
        displayName = "Oro 👑",
        topColor = Color(0xFFFFEB3B), // Shiny Yellow
        leftColor = Color(0xFFFBC02D),
        rightColor = Color(0xFFF57F17)
    ),
    HOJAS(
        id = "hojas",
        displayName = "Hojas 🍃",
        topColor = Color(0xFF2E7D32), // Forest Green
        leftColor = Color(0xFF1B5E20),
        rightColor = Color(0xFF0D5302),
        isTransparent = true,
        alpha = 0.85f
    ),
    LAVA(
        id = "lava",
        displayName = "Lava 🔥",
        topColor = Color(0xFFFF3D00), // Intense Red-Orange
        leftColor = Color(0xFFDD2C00),
        rightColor = Color(0xFFFF6D00)
    ),
    HIELO(
        id = "hielo",
        displayName = "Hielo 🧊",
        topColor = Color(0xFFE1F5FE), // Frosty Light Blue
        leftColor = Color(0xFFB3E5FC),
        rightColor = Color(0xFF81D4FA),
        isTransparent = true,
        alpha = 0.7f
    ),
    OBSIDIANA(
        id = "obsidiana",
        displayName = "Obsidiana 🌌",
        topColor = Color(0xFF311B92), // Deep Purple Black
        leftColor = Color(0xFF1A237E),
        rightColor = Color(0xFF0D1B2A)
    ),
    NEON(
        id = "neon",
        displayName = "Neón ⚡",
        topColor = Color(0xFF00E5FF), // Cyber Cyan Glow
        leftColor = Color(0xFF00B0FF),
        rightColor = Color(0xFF0091EA)
    ),
    LAMPARA(
        id = "lampara",
        displayName = "Lámpara 💡",
        topColor = Color(0xFFFFF9C4), // Warm glowing lamp
        leftColor = Color(0xFFFFF59D),
        rightColor = Color(0xFFFBC02D)
    ),
    HUESO(
        id = "hueso",
        displayName = "Mármol 🦴",
        topColor = Color(0xFFFAFAFA), // Ivory White
        leftColor = Color(0xFFF5F5F5),
        rightColor = Color(0xFFEEEEEE)
    )
}
