package com.example.game

import android.view.MotionEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.repeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs

@Composable
fun GameView(
    viewModel: GameViewModel,
    buildMode: Boolean, // true for Build, false for Destroy/Select
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "cursor_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    // Continuous float animation for atmospheric background particles
    val backgroundAnimTransition = rememberInfiniteTransition(label = "bg_particles")
    val bgAnimProgress by backgroundAnimTransition.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_anim_progress"
    )

    val activeBlocks = viewModel.activeBlocks
    val gridSize = viewModel.gridSize
    val maxHeight = viewModel.maxHeight
    val cameraAngleIndex = viewModel.cameraAngleIndex
    val scale = viewModel.scale
    val panX = viewModel.panX
    val panY = viewModel.panY
    val cursorX = viewModel.cursorX
    val cursorY = viewModel.cursorY
    val cursorZ = viewModel.cursorZ
    val selectedBlockType = viewModel.selectedBlockType
    val selectedAtmosphere = viewModel.selectedAtmosphere

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                // Handle Drag gestures to Pan the view
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    viewModel.panX += dragAmount.x
                    viewModel.panY += dragAmount.y
                }
            }
            .pointerInput(cameraAngleIndex, activeBlocks, buildMode, selectedBlockType) {
                // Handle Click/Tap gestures
                detectTapGestures { tapOffset ->
                    val width = size.width.toFloat()
                    val height = size.height.toFloat()
                    val centerX = width / 2f + viewModel.panX
                    val centerY = height / 2.3f + viewModel.panY

                    // Block dimensions based on screen width
                    val baseW = (width / (gridSize * 1.5f)) * viewModel.scale
                    val baseH = baseW * 0.5f
                    val baseSide = baseW * 0.5f

                    var tappedCellFound = false

                    // Iterate front-to-back (reverse of rendering) to find the first clicked block face
                    for (camX in (gridSize - 1) downTo 0) {
                        for (camY in (gridSize - 1) downTo 0) {
                            for (z in (maxHeight - 1) downTo 0) {
                                // Convert camera space back to grid space
                                val gridCoord = cameraToGrid(camX, camY, cameraAngleIndex, gridSize)
                                val gx = gridCoord.first
                                val gy = gridCoord.second

                                val hasBlock = activeBlocks.any { it.x == gx && it.y == gy && it.z == z }
                                val isCursor = gx == cursorX && gy == cursorY && z == cursorZ

                                if (hasBlock || isCursor) {
                                    val cx = centerX + (camX - camY) * (baseW / 2f)
                                    val cy = centerY + (camX + camY) * (baseH / 2f) - z * baseSide

                                    // Check faces
                                    val face = checkTapOnBlockFaces(tapOffset, cx, cy, baseW, baseH, baseSide)
                                    if (face != -1) {
                                        tappedCellFound = true
                                        if (buildMode) {
                                            // Place a block on the clicked face
                                            when (face) {
                                                0 -> viewModel.buildBlockAt(gx, gy, z + 1, selectedBlockType) // Top face
                                                1 -> { // Left face
                                                    val ncamY = camY + 1
                                                    if (ncamY < gridSize) {
                                                        val nGrid = cameraToGrid(camX, ncamY, cameraAngleIndex, gridSize)
                                                        viewModel.buildBlockAt(nGrid.first, nGrid.second, z, selectedBlockType)
                                                    }
                                                }
                                                2 -> { // Right face
                                                    val ncamX = camX + 1
                                                    if (ncamX < gridSize) {
                                                        val nGrid = cameraToGrid(ncamX, camY, cameraAngleIndex, gridSize)
                                                        viewModel.buildBlockAt(nGrid.first, nGrid.second, z, selectedBlockType)
                                                    }
                                                }
                                            }
                                        } else {
                                            // In Destroy/Select mode
                                            if (hasBlock) {
                                                viewModel.selectCell(gx, gy, z)
                                                viewModel.destroyBlockAt(gx, gy, z)
                                            } else {
                                                viewModel.selectCell(gx, gy, z)
                                            }
                                        }
                                        return@detectTapGestures
                                    }
                                }
                            }
                        }
                    }

                    // If we didn't tap any block, check if we tapped the floor tiles at Z = 0
                    if (!tappedCellFound) {
                        for (camX in (gridSize - 1) downTo 0) {
                            for (camY in (gridSize - 1) downTo 0) {
                                val gridCoord = cameraToGrid(camX, camY, cameraAngleIndex, gridSize)
                                val gx = gridCoord.first
                                val gy = gridCoord.second

                                val cx = centerX + (camX - camY) * (baseW / 2f)
                                val cy = centerY + (camX + camY) * (baseH / 2f) // Z = 0 floor level

                                // Rhombus at floor
                                val p0 = Offset(cx, cy - baseH / 2f)
                                val p1 = Offset(cx + baseW / 2f, cy)
                                val p2 = Offset(cx, cy + baseH / 2f)
                                val p3 = Offset(cx - baseW / 2f, cy)

                                if (isPointInQuad(tapOffset, p0, p1, p2, p3)) {
                                    viewModel.selectCell(gx, gy, 0)
                                    if (buildMode) {
                                        viewModel.buildBlockAt(gx, gy, 0, selectedBlockType)
                                    }
                                    return@detectTapGestures
                                }
                            }
                        }
                    }
                }
            }
    ) {
        val width = size.width
        val height = size.height

        // Canvas centers
        val centerX = width / 2f + panX
        val centerY = height / 2.3f + panY

        // Voxel scaling parameters
        val baseW = (width / (gridSize * 1.5f)) * scale
        val baseH = baseW * 0.5f
        val baseSide = baseW * 0.5f

        // ------------------ DYNAMIC BACKGROUND ATMOSPHERE PARTICLES ------------------
        if (selectedAtmosphere == Atmosphere.NOCHE || selectedAtmosphere == Atmosphere.ESPACIO) {
            // Draw 28 twinkling stars
            for (i in 0 until 28) {
                val starX = (abs(kotlin.math.sin(i * 123.456f)) * width)
                val starY = (abs(kotlin.math.cos(i * 789.101f)) * (height * 0.45f)) // Top sky area

                val scaleTwinkle = (kotlin.math.sin(bgAnimProgress * 0.4f + i) + 1f) / 2f
                val starAlpha = 0.3f + 0.7f * scaleTwinkle
                val starSize = 1.5f + 2.5f * scaleTwinkle

                val starColor = if (selectedAtmosphere == Atmosphere.ESPACIO) {
                    when (i % 4) {
                        0 -> Color(0xFF00E5FF) // neon cyan
                        1 -> Color(0xFFE040FB) // glowing violet
                        2 -> Color(0xFFFFEB3B) // warm spark
                        else -> Color.White
                    }
                } else {
                    Color.White
                }

                drawCircle(
                    color = starColor,
                    radius = starSize,
                    center = Offset(starX, starY),
                    alpha = starAlpha
                )
            }
        }

        if (selectedAtmosphere == Atmosphere.DIA) {
            // Draw 4 fluffy cloud clusters drifting
            for (i in 0 until 4) {
                val speedMultiplier = 1.0f + (i * 0.25f)
                val driftX = ((bgAnimProgress * 4.5f * speedMultiplier) + (i * (width / 3f))) % (width + 250f) - 125f
                val cloudY = 50f + (i * 45f)
                val cloudScale = 0.65f + (i * 0.12f)

                val cloudColor = Color.White.copy(alpha = 0.18f)
                drawCircle(color = cloudColor, radius = 35f * cloudScale, center = Offset(driftX, cloudY))
                drawCircle(color = cloudColor, radius = 25f * cloudScale, center = Offset(driftX - 22f * cloudScale, cloudY + 4f * cloudScale))
                drawCircle(color = cloudColor, radius = 25f * cloudScale, center = Offset(driftX + 22f * cloudScale, cloudY + 4f * cloudScale))
            }
        }

        if (selectedAtmosphere == Atmosphere.ATARDECER) {
            // Draw 18 floating sunset embers rising upward
            for (i in 0 until 18) {
                val startX = (abs(kotlin.math.sin(i * 456.789f)) * width)
                val speedMultiplier = 2.0f + (i * 0.4f)
                val driftY = (height - ((bgAnimProgress * speedMultiplier + i * 40f) % height))
                val driftX = startX + kotlin.math.sin(bgAnimProgress * 0.2f + i) * 15f

                val sizeEmber = 3.5f + (i % 3) * 2f
                val alphaEmber = 0.15f + 0.5f * (driftY / height)

                val colorEmber = when (i % 3) {
                    0 -> Color(0xFFFFB74D) // Gold Orange
                    1 -> Color(0xFFFF7043) // Red Coral
                    else -> Color(0xFFFFEE58) // Yellow
                }

                drawCircle(
                    color = colorEmber,
                    radius = sizeEmber,
                    center = Offset(driftX, driftY),
                    alpha = alphaEmber
                )
            }
        }
        // ------------------ END OF ATMOSPHERE PARTICLES ------------------

        // 1. Draw floor boundary/guide tiles
        for (camX in 0 until gridSize) {
            for (camY in 0 until gridSize) {
                val cx = centerX + (camX - camY) * (baseW / 2f)
                val cy = centerY + (camX + camY) * (baseH / 2f)

                drawFloorTile(cx, cy, baseW, baseH)
            }
        }

        // 2. Render blocks back-to-front (Depth Sorting)
        for (camX in 0 until gridSize) {
            for (camY in 0 until gridSize) {
                for (z in 0 until maxHeight) {
                    val gridCoord = cameraToGrid(camX, camY, cameraAngleIndex, gridSize)
                    val gx = gridCoord.first
                    val gy = gridCoord.second

                    val block = activeBlocks.find { it.x == gx && it.y == gy && it.z == z }
                    val isCursor = gx == cursorX && gy == cursorY && z == cursorZ

                    val cx = centerX + (camX - camY) * (baseW / 2f)
                    val cy = centerY + (camX + camY) * (baseH / 2f) - z * baseSide

                    if (block != null) {
                        draw3DBlock(
                            cx = cx,
                            cy = cy,
                            W = baseW,
                            H = baseH,
                            sideHeight = baseSide,
                            type = block.type,
                            atmosphere = selectedAtmosphere,
                            cameraAngleIndex = cameraAngleIndex,
                            outlineAlpha = 0.2f
                        )
                    }

                    if (isCursor) {
                        drawCursorBlock(cx, cy, baseW, baseH, baseSide, pulseAlpha)
                    }
                }
            }
        }
    }
}

/**
 * Transforms isometric camera space to the absolute 3D grid index space based on camera rotation.
 */
fun cameraToGrid(camX: Int, camY: Int, angleIndex: Int, gridSize: Int): Pair<Int, Int> {
    return when (angleIndex) {
        0 -> Pair(camX, camY)
        1 -> Pair(gridSize - 1 - camY, camX)
        2 -> Pair(gridSize - 1 - camX, gridSize - 1 - camY)
        3 -> Pair(camY, gridSize - 1 - camX)
        else -> Pair(camX, camY)
    }
}

/**
 * Checks if a point lies within any of the 3 faces of an isometric block.
 * Returns 0 for Top, 1 for Left, 2 for Right, or -1 if no intersection.
 */
private fun checkTapOnBlockFaces(
    tap: Offset,
    cx: Float,
    cy: Float,
    W: Float,
    H: Float,
    sideHeight: Float
): Int {
    // Face 0: Top face Rhombus
    val t0 = Offset(cx, cy - H / 2f)
    val t1 = Offset(cx + W / 2f, cy)
    val t2 = Offset(cx, cy + H / 2f)
    val t3 = Offset(cx - W / 2f, cy)
    if (isPointInQuad(tap, t0, t1, t2, t3)) return 0

    // Face 1: Left face
    val l0 = Offset(cx - W / 2f, cy)
    val l1 = Offset(cx, cy + H / 2f)
    val l2 = Offset(cx, cy + H / 2f + sideHeight)
    val l3 = Offset(cx - W / 2f, cy + sideHeight)
    if (isPointInQuad(tap, l0, l1, l2, l3)) return 1

    // Face 2: Right face
    val r0 = Offset(cx, cy + H / 2f)
    val r1 = Offset(cx + W / 2f, cy)
    val r2 = Offset(cx + W / 2f, cy + sideHeight)
    val r3 = Offset(cx, cy + H / 2f + sideHeight)
    if (isPointInQuad(tap, r0, r1, r2, r3)) return 2

    return -1
}

private fun isPointInQuad(p: Offset, p0: Offset, p1: Offset, p2: Offset, p3: Offset): Boolean {
    return isPointInTriangle(p, p0, p1, p2) || isPointInTriangle(p, p0, p2, p3)
}

private fun isPointInTriangle(p: Offset, a: Offset, b: Offset, c: Offset): Boolean {
    val d1 = (p.x - b.x) * (a.y - b.y) - (a.x - b.x) * (p.y - b.y)
    val d2 = (p.x - c.x) * (b.y - c.y) - (b.x - c.x) * (p.y - c.y)
    val d3 = (p.x - a.x) * (c.y - a.y) - (c.x - a.x) * (p.y - a.y)
    val hasNeg = (d1 < 0) || (d2 < 0) || (d3 < 0)
    val hasPos = (d1 > 0) || (d2 > 0) || (d3 > 0)
    return !(hasNeg && hasPos)
}

/**
 * Draws a subtle gray border floor tile at Z = 0
 */
private fun DrawScope.drawFloorTile(cx: Float, cy: Float, W: Float, H: Float) {
    val path = Path().apply {
        moveTo(cx, cy - H / 2f)
        lineTo(cx + W / 2f, cy)
        lineTo(cx, cy + H / 2f)
        lineTo(cx - W / 2f, cy)
        close()
    }
    // Simple light isometric border
    drawPath(
        path = path,
        color = Color(0xFFE2E8F0).copy(alpha = 0.35f),
        style = Stroke(width = 1f)
    )
}

/**
 * Draws a glowing 3D wireframe cursor at the selected cell.
 */
private fun DrawScope.drawCursorBlock(
    cx: Float,
    cy: Float,
    W: Float,
    H: Float,
    sideHeight: Float,
    pulseAlpha: Float
) {
    val topPath = Path().apply {
        moveTo(cx, cy - H / 2f)
        lineTo(cx + W / 2f, cy)
        lineTo(cx, cy + H / 2f)
        lineTo(cx - W / 2f, cy)
        close()
    }

    val leftPath = Path().apply {
        moveTo(cx - W / 2f, cy)
        lineTo(cx, cy + H / 2f)
        lineTo(cx, cy + H / 2f + sideHeight)
        lineTo(cx - W / 2f, cy + sideHeight)
        close()
    }

    val rightPath = Path().apply {
        moveTo(cx, cy + H / 2f)
        lineTo(cx + W / 2f, cy)
        lineTo(cx + W / 2f, cy + sideHeight)
        lineTo(cx, cy + H / 2f + sideHeight)
        close()
    }

    // Semi-transparent neon fill
    val cursorColor = Color(0xFF00E5FF) // Cyber Neon Cyan
    drawPath(topPath, color = cursorColor.copy(alpha = pulseAlpha * 0.3f))
    drawPath(leftPath, color = cursorColor.copy(alpha = pulseAlpha * 0.15f))
    drawPath(rightPath, color = cursorColor.copy(alpha = pulseAlpha * 0.15f))

    // Strong cyan wireframe borders
    val strokeStyle = Stroke(width = 3.5f)
    drawPath(topPath, color = Color.White.copy(alpha = pulseAlpha), style = strokeStyle)
    drawPath(leftPath, color = cursorColor.copy(alpha = pulseAlpha), style = strokeStyle)
    drawPath(rightPath, color = cursorColor.copy(alpha = pulseAlpha), style = strokeStyle)
}

/**
 * Draws a fully-fledged 3D Isometric Voxel Cube, complete with face coloring,
 * light shades, outlines, and custom patterns based on block material type.
 */
private fun modulateColor(color: Color, multiplier: Float, atmosphere: Atmosphere): Color {
    val r = (color.red * multiplier).coerceIn(0f, 1f)
    val g = (color.green * multiplier).coerceIn(0f, 1f)
    val b = (color.blue * multiplier).coerceIn(0f, 1f)

    return when (atmosphere) {
        Atmosphere.ATARDECER -> {
            Color(
                red = (r * 1.15f).coerceIn(0f, 1f),
                green = (g * 0.88f).coerceIn(0f, 1f),
                blue = (b * 0.65f).coerceIn(0f, 1f),
                alpha = color.alpha
            )
        }
        Atmosphere.NOCHE -> {
            Color(
                red = (r * 0.65f).coerceIn(0f, 1f),
                green = (g * 0.75f).coerceIn(0f, 1f),
                blue = (b * 1.15f).coerceIn(0f, 1f),
                alpha = color.alpha
            )
        }
        Atmosphere.ESPACIO -> {
            Color(
                red = (r * 0.95f).coerceIn(0f, 1f),
                green = (g * 0.70f).coerceIn(0f, 1f),
                blue = (b * 1.25f).coerceIn(0f, 1f),
                alpha = color.alpha
            )
        }
        else -> Color(red = r, green = g, blue = b, alpha = color.alpha)
    }
}

/**
 * Draws a fully-fledged 3D Isometric Voxel Cube, complete with face coloring,
 * light shades, outlines, and custom patterns based on block material type.
 */
private fun DrawScope.draw3DBlock(
    cx: Float,
    cy: Float,
    W: Float,
    H: Float,
    sideHeight: Float,
    type: BlockType,
    atmosphere: Atmosphere,
    cameraAngleIndex: Int,
    outlineAlpha: Float = 0.25f
) {
    val topPath = Path().apply {
        moveTo(cx, cy - H / 2f)
        lineTo(cx + W / 2f, cy)
        lineTo(cx, cy + H / 2f)
        lineTo(cx - W / 2f, cy)
        close()
    }

    val leftPath = Path().apply {
        moveTo(cx - W / 2f, cy)
        lineTo(cx, cy + H / 2f)
        lineTo(cx, cy + H / 2f + sideHeight)
        lineTo(cx - W / 2f, cy + sideHeight)
        close()
    }

    val rightPath = Path().apply {
        moveTo(cx, cy + H / 2f)
        lineTo(cx + W / 2f, cy)
        lineTo(cx + W / 2f, cy + sideHeight)
        lineTo(cx, cy + H / 2f + sideHeight)
        close()
    }

    // Dynamic shading multipliers based on Atmosphere
    val (topLightMult, leftLightMult, rightLightMult) = when (atmosphere) {
        Atmosphere.DIA -> Triple(1.05f, 0.85f, 0.70f)
        Atmosphere.ATARDECER -> Triple(1.00f, 0.95f, 0.55f) // Warm horizontal rays
        Atmosphere.NOCHE -> Triple(0.60f, 0.40f, 0.30f) // Moonlight shadow
        Atmosphere.ESPACIO -> Triple(1.20f, 0.55f, 0.35f) // Glowing stars from top, dark sides
    }

    // Directional shading offset depending on camera rotation
    val cameraOffset = when (cameraAngleIndex) {
        0 -> 0.0f
        1 -> -0.1f
        2 -> 0.1f
        3 -> 0.05f
        else -> 0f
    }

    val finalTopMult = topLightMult
    val finalLeftMult = (leftLightMult + cameraOffset).coerceIn(0.2f, 1.3f)
    val finalRightMult = (rightLightMult - cameraOffset).coerceIn(0.2f, 1.3f)

    val shadedTopColor = modulateColor(type.topColor, finalTopMult, atmosphere)
    val shadedLeftColor = modulateColor(type.leftColor, finalLeftMult, atmosphere)
    val shadedRightColor = modulateColor(type.rightColor, finalRightMult, atmosphere)

    // 1. Fill solid colored faces
    val alpha = type.alpha
    drawPath(topPath, color = shadedTopColor, alpha = alpha)
    drawPath(leftPath, color = shadedLeftColor, alpha = alpha)
    drawPath(rightPath, color = shadedRightColor, alpha = alpha)

    // 2. Custom Textures and patterns
    if (type.hasTopGrassBand) {
        val bandH = sideHeight * 0.25f
        val leftBand = Path().apply {
            moveTo(cx - W / 2f, cy)
            lineTo(cx, cy + H / 2f)
            lineTo(cx, cy + H / 2f + bandH)
            lineTo(cx - W / 2f, cy + bandH)
            close()
        }
        val rightBand = Path().apply {
            moveTo(cx, cy + H / 2f)
            lineTo(cx + W / 2f, cy)
            lineTo(cx + W / 2f, cy + bandH)
            lineTo(cx, cy + H / 2f + bandH)
            close()
        }
        drawPath(leftBand, color = shadedTopColor, alpha = alpha)
        drawPath(rightBand, color = shadedTopColor, alpha = alpha)
    }

    if (type.hasBrickPattern) {
        val linesColor = Color.White.copy(alpha = 0.25f)
        val brickY1 = cy + sideHeight * 0.33f
        val brickY2 = cy + sideHeight * 0.66f

        drawLine(linesColor, Offset(cx - W / 2f, brickY1), Offset(cx, brickY1 + H / 2f), strokeWidth = 1.2f)
        drawLine(linesColor, Offset(cx - W / 2f, brickY2), Offset(cx, brickY2 + H / 2f), strokeWidth = 1.2f)

        drawLine(linesColor, Offset(cx - W * 0.25f, cy + H * 0.25f), Offset(cx - W * 0.25f, brickY1 + H * 0.25f), strokeWidth = 1f)
        drawLine(linesColor, Offset(cx - W * 0.35f, brickY1 + H * 0.15f), Offset(cx - W * 0.35f, brickY2 + H * 0.15f), strokeWidth = 1f)
        drawLine(linesColor, Offset(cx - W * 0.15f, brickY1 + H * 0.35f), Offset(cx - W * 0.15f, brickY2 + H * 0.35f), strokeWidth = 1f)

        drawLine(linesColor, Offset(cx, brickY1 + H / 2f), Offset(cx + W / 2f, brickY1), strokeWidth = 1.2f)
        drawLine(linesColor, Offset(cx, brickY2 + H / 2f), Offset(cx + W / 2f, brickY2), strokeWidth = 1.2f)
    }

    if (type.hasPlankLines) {
        val linesColor = Color(0xFF3E2723).copy(alpha = 0.25f)
        drawCircle(
            color = linesColor,
            radius = W * 0.15f,
            center = Offset(cx, cy),
            style = Stroke(width = 1f)
        )
        drawCircle(
            color = linesColor,
            radius = W * 0.3f,
            center = Offset(cx, cy),
            style = Stroke(width = 1f)
        )
        drawLine(linesColor, Offset(cx - W * 0.25f, cy + H * 0.25f), Offset(cx - W * 0.25f, cy + H * 0.25f + sideHeight), strokeWidth = 1f)
        drawLine(linesColor, Offset(cx + W * 0.25f, cy + H * 0.25f), Offset(cx + W * 0.25f, cy + H * 0.25f + sideHeight), strokeWidth = 1f)
    }

    // 3. Voxel block outlines to separate individual cubes beautifully
    val borderStroke = Stroke(width = 1.2f)
    val outlineColor = Color.Black.copy(alpha = outlineAlpha)
    drawPath(topPath, color = outlineColor, style = borderStroke)
    drawPath(leftPath, color = outlineColor, style = borderStroke)
    drawPath(rightPath, color = outlineColor, style = borderStroke)

    // Highlight top edge
    val highlightStyle = Stroke(width = 1.0f)
    val highlightPath = Path().apply {
        moveTo(cx - W / 2f, cy)
        lineTo(cx, cy - H / 2f)
        lineTo(cx + W / 2f, cy)
    }
    drawPath(highlightPath, color = Color.White.copy(alpha = 0.2f), style = highlightStyle)
}
