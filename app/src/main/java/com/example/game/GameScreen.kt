package com.example.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(viewModel: GameViewModel) {
    val context = LocalContext.current
    val savedWorlds by viewModel.savedWorlds.collectAsStateWithLifecycle()
    val completedChallenges = viewModel.completedChallenges

    // UI state
    var activeTab by remember { mutableStateOf(0) } // 0: Retos, 1: Plantillas, 2: Mis Mundos
    var buildMode by remember { mutableStateOf(true) } // true: Construir, false: Destruir/Seleccionar
    var showSaveDialog by remember { mutableStateOf(false) }
    var saveNameText by remember { mutableStateOf("") }
    var alertChallenge by remember { mutableStateOf<GameChallenge?>(null) }

    // Sound alert when a challenge is completed
    LaunchedEffect(Unit) {
        viewModel.challengeCompletedEvent.collectLatest { challenge ->
            alertChallenge = challenge
        }
    }

    // Sky Background gradient
    val skyTopColor = Color(viewModel.selectedAtmosphere.topColor)
    val skyBottomColor = Color(viewModel.selectedAtmosphere.bottomColor)
    val animatedSkyTop by animateColorAsState(skyTopColor, animationSpec = tween(800), label = "sky_top")
    val animatedSkyBottom by animateColorAsState(skyBottomColor, animationSpec = tween(800), label = "sky_bottom")

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(animatedSkyTop, animatedSkyBottom)
                    )
                )
        ) {
            // 1. App Header with Retro Styling
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Constructor 3D",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    )
                    Text(
                        text = "Voxel Sandbox Isométrico",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    )
                }

                // Quick Tool Controls
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledIconButton(
                        onClick = { viewModel.undo() },
                        enabled = viewModel.canUndo(),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color.White.copy(alpha = 0.25f),
                            contentColor = Color.White,
                            disabledContainerColor = Color.White.copy(alpha = 0.05f),
                            disabledContentColor = Color.White.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("undo_button")
                    ) {
                        Icon(Icons.Default.Undo, contentDescription = "Deshacer")
                    }

                    FilledIconButton(
                        onClick = { viewModel.resetToGarden() },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Color.White.copy(alpha = 0.25f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("reset_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reiniciar")
                    }
                }
            }

            // 2. Central 3D Viewport Card
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .shadow(16.dp, RoundedCornerShape(24.dp))
                    .background(Color.Black.copy(alpha = 0.15f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
            ) {
                // The interactive isometric 3D game view
                GameView(
                    viewModel = viewModel,
                    buildMode = buildMode,
                    modifier = Modifier.fillMaxSize()
                )

                // Flating Camera control shortcuts
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FloatingActionButton(
                        onClick = { viewModel.rotateCamera() },
                        containerColor = Color(0xFF1E293B).copy(alpha = 0.85f),
                        contentColor = Color.White,
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape
                    ) {
                        Icon(Icons.Default.Autorenew, contentDescription = "Rotar Cámara")
                    }

                    FloatingActionButton(
                        onClick = { viewModel.zoomIn() },
                        containerColor = Color(0xFF1E293B).copy(alpha = 0.85f),
                        contentColor = Color.White,
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Acercar")
                    }

                    FloatingActionButton(
                        onClick = { viewModel.zoomOut() },
                        containerColor = Color(0xFF1E293B).copy(alpha = 0.85f),
                        contentColor = Color.White,
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Alejar")
                    }

                    FloatingActionButton(
                        onClick = { viewModel.resetView() },
                        containerColor = Color(0xFF1E293B).copy(alpha = 0.85f),
                        contentColor = Color.White,
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = "Centrar")
                    }
                }

                // Selected block type preview / cursor coordinates at the bottom corner of viewport
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF0F172A).copy(alpha = 0.82f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(viewModel.selectedBlockType.topColor)
                        )
                        Text(
                            text = "Cursor: X:${viewModel.cursorX} Y:${viewModel.cursorY} Z:${viewModel.cursorZ}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color.White.copy(alpha = 0.9f),
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                // Atmosphere sky background triggers on viewport top left
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .background(Color(0xFF0F172A).copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Atmosphere.values().forEach { atm ->
                            val isSelected = viewModel.selectedAtmosphere == atm
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) Color.White.copy(alpha = 0.25f) else Color.Transparent)
                                    .clickable {
                                        viewModel.selectedAtmosphere = atm
                                        SoundPlayer.playClickSound()
                                    }
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(atm.icon, fontSize = 14.sp)
                            }
                        }
                    }

                    // Auto cycle toggle pill button
                    Box(
                        modifier = Modifier
                            .height(32.dp)
                            .background(
                                if (viewModel.autoDayNightCycle) Color(0xFF4CAF50).copy(alpha = 0.85f)
                                else Color(0xFF0F172A).copy(alpha = 0.7f),
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { viewModel.toggleDayNightCycle() }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (viewModel.autoDayNightCycle) "Auto ⏱️" else "Manual 🛑",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // 3. Horizontal Block Material Selector
            Text(
                text = "Material de Construcción:",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                ),
                modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BlockType.values().forEach { type ->
                    val isSelected = viewModel.selectedBlockType == type
                    Card(
                        modifier = Modifier
                            .width(105.dp)
                            .testTag("block_type_${type.id}")
                            .clickable {
                                viewModel.selectedBlockType = type
                                SoundPlayer.playClickSound()
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) Color.White else Color(0xFF1E293B).copy(alpha = 0.85f),
                            contentColor = if (isSelected) Color(0xFF0F172A) else Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        border = if (isSelected) BorderStroke(2.dp, Color(0xFF00E5FF)) else null
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // 3D Miniature Box representation
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .shadow(2.dp, RoundedCornerShape(4.dp))
                                    .background(type.topColor)
                                    .border(0.5.dp, Color.Black.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                            )
                            Text(
                                text = type.displayName,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 3.5. Brush Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Modo de Pincel 🖌️:",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
                // Small badge showing active brush description in a scrollable way or just text
                Text(
                    text = viewModel.brushMode.description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 10.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp).weight(1f),
                    textAlign = TextAlign.End
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BrushMode.values().forEach { mode ->
                    val isSelected = viewModel.brushMode == mode
                    Card(
                        modifier = Modifier
                            .clickable {
                                viewModel.brushMode = mode
                                SoundPlayer.playClickSound()
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) Color(0xFF00E5FF) else Color(0xFF1E293B).copy(alpha = 0.85f),
                            contentColor = if (isSelected) Color(0xFF0F172A) else Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        border = if (isSelected) BorderStroke(1.5.dp, Color.White) else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(mode.icon, fontSize = 13.sp)
                            Text(
                                text = mode.displayName,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }
                }
            }

            // 4. Retro tactile Game Controller / Control Panel
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Tactile D-Pad Controller for precise mobile movement
                Card(
                    modifier = Modifier
                        .weight(1.3f)
                        .height(136.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF0F172A).copy(alpha = 0.9f)
                    ),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                    ) {
                        // Up Button
                        IconButton(
                            onClick = { viewModel.moveCursor(0, -1, 0) },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .size(36.dp)
                                .background(Color.White.copy(alpha = 0.15f), CircleShape)
                        ) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "Adelante", tint = Color.White)
                        }
                        // Left Button
                        IconButton(
                            onClick = { viewModel.moveCursor(-1, 0, 0) },
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .size(36.dp)
                                .background(Color.White.copy(alpha = 0.15f), CircleShape)
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Izquierda", tint = Color.White)
                        }
                        // Center Reset or Height display
                        Text(
                            text = "PLAN",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.4f),
                                fontSize = 8.sp
                            ),
                            modifier = Modifier.align(Alignment.Center)
                        )
                        // Right Button
                        IconButton(
                            onClick = { viewModel.moveCursor(1, 0, 0) },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(36.dp)
                                .background(Color.White.copy(alpha = 0.15f), CircleShape)
                        ) {
                            Icon(Icons.Default.ArrowForward, contentDescription = "Derecha", tint = Color.White)
                        }
                        // Down Button
                        IconButton(
                            onClick = { viewModel.moveCursor(0, 1, 0) },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .size(36.dp)
                                .background(Color.White.copy(alpha = 0.15f), CircleShape)
                        ) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "Atrás", tint = Color.White)
                        }
                    }
                }

                // Vertical (Z) Axis controllers
                Card(
                    modifier = Modifier
                        .width(60.dp)
                        .height(136.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF0F172A).copy(alpha = 0.9f)
                    ),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { viewModel.moveCursor(0, 0, 1) },
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color.White.copy(alpha = 0.15f), CircleShape)
                        ) {
                            Icon(Icons.Default.KeyboardDoubleArrowUp, contentDescription = "Subir Z", tint = Color.White)
                        }

                        Text(
                            text = "ALT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.4f),
                                fontSize = 8.sp
                            )
                        )

                        IconButton(
                            onClick = { viewModel.moveCursor(0, 0, -1) },
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color.White.copy(alpha = 0.15f), CircleShape)
                        ) {
                            Icon(Icons.Default.KeyboardDoubleArrowDown, contentDescription = "Bajar Z", tint = Color.White)
                        }
                    }
                }

                // Heavy-Weight Action Buttons (Colocar/Destruir/Modos)
                Column(
                    modifier = Modifier
                        .weight(1.5f)
                        .height(136.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Switch Mode (Construir vs Destruir)
                    TabRow(
                        selectedTabIndex = if (buildMode) 0 else 1,
                        containerColor = Color(0xFF0F172A).copy(alpha = 0.9f),
                        contentColor = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(22.dp)),
                        indicator = @Composable { tabPositions ->
                            // Simple invisible indicator to let standard tab items manage coloring
                        }
                    ) {
                        Tab(
                            selected = buildMode,
                            onClick = {
                                buildMode = true
                                SoundPlayer.playClickSound()
                            },
                            text = { Text("Poner 🧱", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        )
                        Tab(
                            selected = !buildMode,
                            onClick = {
                                buildMode = false
                                SoundPlayer.playClickSound()
                            },
                            text = { Text("Quitar 💣", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        )
                    }

                    // Main Action Buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Place Block
                        Button(
                            onClick = {
                                if (buildMode) {
                                    viewModel.buildBlock()
                                } else {
                                    viewModel.destroyBlock()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("primary_action_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (buildMode) Color(0xFF4CAF50) else Color(0xFFD32F2F),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(24.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
                        ) {
                            Icon(
                                if (buildMode) Icons.Default.AddCircleOutline else Icons.Default.DeleteOutline,
                                contentDescription = "Acción Principal",
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        // Save World trigger
                        Button(
                            onClick = {
                                saveNameText = ""
                                showSaveDialog = true
                            },
                            modifier = Modifier
                                .width(56.dp)
                                .fillMaxHeight(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFFB300),
                                contentColor = Color(0xFF0F172A)
                            ),
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = "Guardar Mundo")
                        }
                    }
                }
            }

            // 5. Tabs & Lists Area (Retos, Plantillas, Mis Mundos)
            Card(
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF0F172A).copy(alpha = 0.82f)
                ),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
            ) {
                TabRow(
                    selectedTabIndex = activeTab,
                    containerColor = Color.Transparent,
                    contentColor = Color.White,
                    indicator = { tabPositions ->
                        TabRowDefaults.Indicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                            color = Color(0xFF00E5FF)
                        )
                    }
                ) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text("🏆 Retos (${completedChallenges.size}/7)", fontSize = 11.sp, maxLines = 1) }
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("📐 Plantillas", fontSize = 11.sp, maxLines = 1) }
                    )
                    Tab(
                        selected = activeTab == 2,
                        onClick = { activeTab = 2 },
                        text = { Text("📁 Mundos", fontSize = 11.sp, maxLines = 1) }
                    )
                    Tab(
                        selected = activeTab == 3,
                        onClick = { activeTab = 3 },
                        text = { Text("📊 Estadísticas", fontSize = 11.sp, maxLines = 1) }
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                ) {
                    when (activeTab) {
                        0 -> { // Challenges
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(viewModel.challenges) { challenge ->
                                    val isCompleted = completedChallenges.contains(challenge.id)
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isCompleted) Color(0xFF1B5E20).copy(alpha = 0.6f) else Color.White.copy(alpha = 0.06f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(challenge.icon, fontSize = 28.sp)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = challenge.title,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
                                                    )
                                                )
                                                Text(
                                                    text = challenge.description,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        color = Color.White.copy(alpha = 0.75f)
                                                    )
                                                )
                                            }
                                            if (isCompleted) {
                                                Text("¡Hecho! 🎉", color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            } else {
                                                Text("Pendiente", color = Color.White.copy(alpha = 0.4f), fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        1 -> { // Templates Blueprints
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(Templates.list) { template ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { viewModel.loadTemplate(template) },
                                        colors = CardDefaults.cardColors(
                                            containerColor = Color.White.copy(alpha = 0.06f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(template.icon, fontSize = 28.sp)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = template.name,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
                                                    )
                                                )
                                                Text(
                                                    text = template.description,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        color = Color.White.copy(alpha = 0.75f)
                                                    )
                                                )
                                            }
                                            Icon(Icons.Default.Download, contentDescription = "Cargar", tint = Color(0xFF00E5FF))
                                        }
                                    }
                                }
                            }
                        }
                        2 -> { // Saved worlds from Room database
                            if (savedWorlds.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No has guardado ningún mundo aún.\n¡Crea tu diseño y presiona el botón naranja de guardado!",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = Color.White.copy(alpha = 0.5f),
                                            textAlign = TextAlign.Center
                                        )
                                    )
                                }
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(savedWorlds) { world ->
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(
                                                containerColor = Color.White.copy(alpha = 0.06f)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Icon(Icons.Default.Folder, contentDescription = "Mundo Guardado", tint = Color(0xFFFFB300))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = world.name,
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White
                                                        )
                                                    )
                                                    val partsCount = world.blocksJson.count { it == '{' }
                                                    Text(
                                                        text = "$partsCount bloques construidos",
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            color = Color.White.copy(alpha = 0.6f)
                                                        )
                                                    )
                                                }
                                                // Load button
                                                IconButton(
                                                    onClick = { viewModel.loadWorld(world) }
                                                ) {
                                                    Icon(Icons.Default.CloudDownload, contentDescription = "Cargar Mundo", tint = Color(0xFF00E5FF))
                                                }
                                                // Delete button
                                                IconButton(
                                                    onClick = { viewModel.deleteWorld(world) }
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = Color(0xFFD32F2F))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        3 -> { // Statistics and inventory grid
                            val activeBlocks = viewModel.activeBlocks
                            val total = activeBlocks.size
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.05f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Bloques Activos:", color = Color.White.copy(alpha = 0.8f))
                                        Text("$total", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, color = Color(0xFF00E5FF)))
                                    }
                                }

                                Text("Materiales Usados en Escena:", style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.5f)))

                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val blockTypesWithCount = BlockType.values().map { type ->
                                        type to activeBlocks.count { it.type == type }
                                    }.filter { it.second > 0 } // only show types actually placed!

                                    if (blockTypesWithCount.isEmpty()) {
                                        item {
                                            Box(
                                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("Aún no has colocado bloques.", color = Color.White.copy(alpha = 0.4f), fontSize = 12.sp)
                                            }
                                        }
                                    } else {
                                        items(blockTypesWithCount) { (type, count) ->
                                            Card(
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.04f))
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(16.dp)
                                                                .clip(RoundedCornerShape(3.dp))
                                                                .background(type.topColor)
                                                        )
                                                        Text(type.displayName, color = Color.White, fontSize = 13.sp)
                                                    }
                                                    Text("$count bloques", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
        }
    }

    // A. Save World Dialog Modal
    if (showSaveDialog) {
        Dialog(onDismissRequest = { showSaveDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Guardar Creación 💾",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                    OutlinedTextField(
                        value = saveNameText,
                        onValueChange = { saveNameText = it },
                        label = { Text("Nombre de tu mundo") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF00E5FF),
                            focusedLabelColor = Color(0xFF00E5FF),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                            unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showSaveDialog = false }) {
                            Text("Cancelar", color = Color.White.copy(alpha = 0.6f))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                viewModel.saveWorld(saveNameText) {
                                    showSaveDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                        ) {
                            Text("Guardar")
                        }
                    }
                }
            }
        }
    }

    // B. Celebrate Challenge Accomplished Dialog
    alertChallenge?.let { challenge ->
        Dialog(onDismissRequest = { alertChallenge = null }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(2.dp, Color(0xFFFFEB3B)),
                modifier = Modifier.shadow(24.dp, RoundedCornerShape(28.dp))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "¡RETO COMPLETADO! 🏆🎉",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFFEB3B),
                            letterSpacing = 1.sp
                        )
                    )
                    Text(
                        text = challenge.icon,
                        fontSize = 72.sp,
                        modifier = Modifier.padding(8.dp)
                    )
                    Text(
                        text = challenge.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                    Text(
                        text = challenge.description,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = Color.White.copy(alpha = 0.8f)
                        ),
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { alertChallenge = null },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F), contentColor = Color(0xFF0F172A)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("¡Genial!", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
