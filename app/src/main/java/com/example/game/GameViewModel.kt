package com.example.game

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.WorldDao
import com.example.data.WorldDatabase
import com.example.data.WorldEntity
import com.example.data.WorldRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class Atmosphere(
    val displayName: String,
    val icon: String,
    val topColor: Long,
    val bottomColor: Long
) {
    DIA("Día Soleado ☀️", "☀️", 0xFF81D4FA, 0xFF0288D1),
    ATARDECER("Atardecer Cálido 🌅", "🌅", 0xFFFFA726, 0xFFE64A19),
    NOCHE("Noche Estrellada 🌙", "🌙", 0xFF1A237E, 0xFF070913),
    ESPACIO("Cosmos Profundo 🌌", "🌌", 0xFF4A148C, 0xFF020205)
}

enum class BrushMode(val displayName: String, val icon: String, val description: String) {
    SIMPLE("Simple ✏️", "✏️", "Coloca un solo bloque en la coordenada actual."),
    COLUMNA("Columna 🧱", "🧱", "Crea una columna desde el suelo hasta el cursor."),
    PLANO_3X3("Plano 3x3 ⬜", "⬜", "Crea una plataforma de 3x3 centrada en el cursor."),
    PINTAR("Pintar 🎨", "🎨", "Reemplaza el material de los bloques existentes bajo el cursor sin cambiar altura.")
}

data class GameChallenge(
    val id: Int,
    val title: String,
    val description: String,
    val icon: String,
    val validator: (List<Block>) -> Boolean
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: WorldRepository
    val savedWorlds: StateFlow<List<WorldEntity>>

    val gridSize = 10
    val maxHeight = 8

    // Game state
    var activeBlocks by mutableStateOf<List<Block>>(emptyList())
        private set

    var selectedBlockType by mutableStateOf(BlockType.LADRILLO)
    
    // 3D Cursor position
    var cursorX by mutableStateOf(5)
    var cursorY by mutableStateOf(5)
    var cursorZ by mutableStateOf(1)

    // Camera view adjustments
    var cameraAngleIndex by mutableStateOf(0) // 0 to 3
    var scale by mutableStateOf(1.0f)
    var panX by mutableStateOf(0f)
    var panY by mutableStateOf(0f)

    var selectedAtmosphere by mutableStateOf(Atmosphere.DIA)
    
    // Auto Day-Night cycle state
    var autoDayNightCycle by mutableStateOf(false)
    private var cycleJob: kotlinx.coroutines.Job? = null

    // Undo stack
    private val undoStack = mutableListOf<List<Block>>()

    // Challenges list
    val challenges = listOf(
        GameChallenge(
            id = 1,
            title = "La Gran Torre 🗼",
            description = "Construye una torre vertical que alcance al menos 7 bloques de altura en cualquier coordenada.",
            icon = "🗼",
            validator = { blocks ->
                blocks.groupBy { it.x to it.y }.any { (_, col) -> col.size >= 7 }
            }
        ),
        GameChallenge(
            id = 2,
            title = "El Puente Volador 🌉",
            description = "Construye una plataforma flotante o puente de al menos 5 bloques horizontales a una altura Z >= 3.",
            icon = "🌉",
            validator = { blocks ->
                val highBlocks = blocks.filter { it.z >= 3 }
                if (highBlocks.size < 5) return@GameChallenge false
                
                val byZ = highBlocks.groupBy { it.z }
                byZ.any { (_, zBlocks) ->
                    val rowsX = zBlocks.groupBy { it.x }.any { (_, col) -> col.size >= 5 }
                    val rowsY = zBlocks.groupBy { it.y }.any { (_, row) -> row.size >= 5 }
                    rowsX || rowsY
                }
            }
        ),
        GameChallenge(
            id = 3,
            title = "Templo de Oro 👑",
            description = "Acumula al menos 6 bloques de Oro en tu mundo para fundar un reino próspero.",
            icon = "👑",
            validator = { blocks ->
                blocks.count { it.type == BlockType.ORO } >= 6
            }
        ),
        GameChallenge(
            id = 4,
            title = "Invernadero de Vidrio 💎",
            description = "Construye un invernadero o estructura usando al menos 8 bloques de Vidrio.",
            icon = "💎",
            validator = { blocks ->
                blocks.count { it.type == BlockType.VIDRIO } >= 8
            }
        ),
        GameChallenge(
            id = 5,
            title = "La Cúpula Sagrada 🔺",
            description = "Crea un mini-templo: una base cuadrada de 3x3 de Piedra (Z=0) con un bloque de Oro en la cima (Z=1).",
            icon = "🔺",
            validator = { blocks ->
                val goldTops = blocks.filter { it.type == BlockType.ORO && it.z == 1 }
                goldTops.any { gold ->
                    val baseX = (gold.x - 1)..(gold.x + 1)
                    val baseY = (gold.y - 1)..(gold.y + 1)
                    var countBase = 0
                    for (bx in baseX) {
                        for (by in baseY) {
                            if (blocks.any { it.x == bx && it.y == by && it.z == 0 && it.type == BlockType.PIEDRA }) {
                                countBase++
                            }
                        }
                    }
                    countBase >= 9
                }
            }
        ),
        GameChallenge(
            id = 6,
            title = "Portal de Obsidiana 🌀",
            description = "Construye un arco místico de 3 de ancho por 4 de alto usando Obsidiana en los bordes y Neón en el centro.",
            icon = "🌀",
            validator = { blocks ->
                blocks.any { baseBlock ->
                    val bx = baseBlock.x
                    val by = baseBlock.y
                    val bz = baseBlock.z
                    val hasXFrame = (0..2).all { dx ->
                        blocks.any { it.x == bx + dx && it.y == by && it.z == bz && it.type == BlockType.OBSIDIANA } &&
                        blocks.any { it.x == bx + dx && it.y == by && it.z == bz + 3 && it.type == BlockType.OBSIDIANA }
                    } && (1..2).all { dz ->
                        blocks.any { it.x == bx && it.y == by && it.z == bz + dz && it.type == BlockType.OBSIDIANA } &&
                        blocks.any { it.x == bx + 2 && it.y == by && it.z == bz + dz && it.type == BlockType.OBSIDIANA }
                    } && (1..2).all { dz ->
                        blocks.any { it.x == bx + 1 && it.y == by && it.z == bz + dz && it.type == BlockType.NEON }
                    }

                    val hasYFrame = (0..2).all { dy ->
                        blocks.any { it.x == bx && it.y == by + dy && it.z == bz && it.type == BlockType.OBSIDIANA } &&
                        blocks.any { it.x == bx && it.y == by + dy && it.z == bz + 3 && it.type == BlockType.OBSIDIANA }
                    } && (1..2).all { dz ->
                        blocks.any { it.x == bx && it.y == by && it.z == bz + dz && it.type == BlockType.OBSIDIANA } &&
                        blocks.any { it.x == bx && it.y == by + 2 && it.z == bz + dz && it.type == BlockType.OBSIDIANA }
                    } && (1..2).all { dz ->
                        blocks.any { it.x == bx && it.y == by + 1 && it.z == bz + dz && it.type == BlockType.NEON }
                    }

                    hasXFrame || hasYFrame
                }
            }
        ),
        GameChallenge(
            id = 7,
            title = "Fuego y Hielo ☄️",
            description = "Une fuerzas elementales: coloca al menos 4 bloques de Lava ardiente y 4 bloques de Hielo gélido.",
            icon = "☄️",
            validator = { blocks ->
                blocks.count { it.type == BlockType.LAVA } >= 4 && blocks.count { it.type == BlockType.HIELO } >= 4
            }
        )
    )

    var completedChallenges by mutableStateOf<Set<Int>>(emptySet())
        private set

    // Alert event for successful challenge completion
    private val _challengeCompletedEvent = MutableSharedFlow<GameChallenge>()
    val challengeCompletedEvent: SharedFlow<GameChallenge> = _challengeCompletedEvent

    // JSON adapters for serialization
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val listType = Types.newParameterizedType(List::class.java, BlockData::class.java)
    private val jsonAdapter = moshi.adapter<List<BlockData>>(listType)

    init {
        val database = WorldDatabase.getDatabase(application)
        repository = WorldRepository(database.worldDao())
        savedWorlds = repository.allWorlds.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Load default garden starting world
        loadDefaultGarden()
    }

    private fun loadDefaultGarden() {
        val defaultList = mutableListOf<Block>()
        // Create 10x10 grass ground layer
        for (x in 0 until gridSize) {
            for (y in 0 until gridSize) {
                defaultList.add(Block(x, y, 0, BlockType.PASTO))
            }
        }
        // Place a tiny stone monument in the center to make it inviting
        defaultList.add(Block(4, 4, 1, BlockType.PIEDRA))
        defaultList.add(Block(5, 5, 1, BlockType.PIEDRA))
        defaultList.add(Block(4, 5, 1, BlockType.PIEDRA))
        defaultList.add(Block(5, 4, 1, BlockType.PIEDRA))
        
        activeBlocks = defaultList
        cursorX = 5
        cursorY = 5
        cursorZ = 2
        undoStack.clear()
        
        checkChallenges()
    }

    var brushMode by mutableStateOf(BrushMode.SIMPLE)

    // Pitch modulation counters
    private var lastBuildTimeMillis = 0L
    private var scaleIndex = 0

    fun toggleDayNightCycle() {
        autoDayNightCycle = !autoDayNightCycle
        if (autoDayNightCycle) {
            startDayNightCycle()
        } else {
            cycleJob?.cancel()
        }
        SoundPlayer.playClickSound()
    }

    private fun startDayNightCycle() {
        cycleJob?.cancel()
        cycleJob = viewModelScope.launch {
            while (autoDayNightCycle) {
                kotlinx.coroutines.delay(6000)
                val atmospheres = Atmosphere.values()
                val nextIndex = (selectedAtmosphere.ordinal + 1) % atmospheres.size
                selectedAtmosphere = atmospheres[nextIndex]
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        cycleJob?.cancel()
    }

    fun buildBlock() {
        if (cursorX !in 0 until gridSize || cursorY !in 0 until gridSize || cursorZ !in 0 until maxHeight) {
            return
        }

        saveToUndo()

        val currentTime = System.currentTimeMillis()
        if (currentTime - lastBuildTimeMillis < 1200) {
            scaleIndex = (scaleIndex + 1).coerceAtMost(5)
        } else {
            scaleIndex = 0
        }
        lastBuildTimeMillis = currentTime

        val currentList = activeBlocks.toMutableList()

        when (brushMode) {
            BrushMode.SIMPLE -> {
                currentList.removeAll { it.x == cursorX && it.y == cursorY && it.z == cursorZ }
                currentList.add(Block(cursorX, cursorY, cursorZ, selectedBlockType))
                activeBlocks = currentList
                SoundPlayer.playScaleSound(scaleIndex)
                if (cursorZ < maxHeight - 1) {
                    cursorZ++
                }
            }
            BrushMode.COLUMNA -> {
                for (z in 0..cursorZ) {
                    currentList.removeAll { it.x == cursorX && it.y == cursorY && it.z == z }
                    currentList.add(Block(cursorX, cursorY, z, selectedBlockType))
                }
                activeBlocks = currentList
                SoundPlayer.playScaleSound(scaleIndex)
            }
            BrushMode.PLANO_3X3 -> {
                for (dx in -1..1) {
                    for (dy in -1..1) {
                        val nx = cursorX + dx
                        val ny = cursorY + dy
                        if (nx in 0 until gridSize && ny in 0 until gridSize) {
                            currentList.removeAll { it.x == nx && it.y == ny && it.z == cursorZ }
                            currentList.add(Block(nx, ny, cursorZ, selectedBlockType))
                        }
                    }
                }
                activeBlocks = currentList
                SoundPlayer.playScaleSound(scaleIndex)
            }
            BrushMode.PINTAR -> {
                val blockToPaint = currentList.find { it.x == cursorX && it.y == cursorY && it.z == cursorZ }
                    ?: currentList.filter { it.x == cursorX && it.y == cursorY }.maxByOrNull { it.z }
                
                if (blockToPaint != null) {
                    currentList.remove(blockToPaint)
                    currentList.add(Block(blockToPaint.x, blockToPaint.y, blockToPaint.z, selectedBlockType))
                    activeBlocks = currentList
                    SoundPlayer.playScaleSound(scaleIndex)
                } else {
                    currentList.removeAll { it.x == cursorX && it.y == cursorY && it.z == cursorZ }
                    currentList.add(Block(cursorX, cursorY, cursorZ, selectedBlockType))
                    activeBlocks = currentList
                    SoundPlayer.playScaleSound(scaleIndex)
                }
            }
        }

        checkChallenges()
    }

    fun buildBlockAt(x: Int, y: Int, z: Int, type: BlockType) {
        if (x !in 0 until gridSize || y !in 0 until gridSize || z !in 0 until maxHeight) return

        saveToUndo()
        val currentList = activeBlocks.filterNot { it.x == x && it.y == y && it.z == z }.toMutableList()
        currentList.add(Block(x, y, z, type))
        activeBlocks = currentList

        SoundPlayer.playBuildSound()
        checkChallenges()
    }

    fun destroyBlock() {
        if (cursorX !in 0 until gridSize || cursorY !in 0 until gridSize || cursorZ !in 0 until maxHeight) {
            return
        }

        val hasBlock = activeBlocks.any { it.x == cursorX && it.y == cursorY && it.z == cursorZ }
        if (!hasBlock) return

        saveToUndo()
        activeBlocks = activeBlocks.filterNot { it.x == cursorX && it.y == cursorY && it.z == cursorZ }
        SoundPlayer.playDestroySound()
        checkChallenges()
    }

    fun destroyBlockAt(x: Int, y: Int, z: Int) {
        val hasBlock = activeBlocks.any { it.x == x && it.y == y && it.z == z }
        if (!hasBlock) return

        saveToUndo()
        activeBlocks = activeBlocks.filterNot { it.x == x && it.y == y && it.z == z }
        SoundPlayer.playDestroySound()
        checkChallenges()
    }

    fun selectCell(x: Int, y: Int, z: Int) {
        if (x in 0 until gridSize && y in 0 until gridSize && z in 0 until maxHeight) {
            cursorX = x
            cursorY = y
            cursorZ = z
            SoundPlayer.playClickSound()
        }
    }

    fun moveCursor(dx: Int, dy: Int, dz: Int) {
        val nx = (cursorX + dx).coerceIn(0, gridSize - 1)
        val ny = (cursorY + dy).coerceIn(0, gridSize - 1)
        val nz = (cursorZ + dz).coerceIn(0, maxHeight - 1)
        
        if (nx != cursorX || ny != cursorY || nz != cursorZ) {
            cursorX = nx
            cursorY = ny
            cursorZ = nz
            SoundPlayer.playClickSound()
        }
    }

    fun undo() {
        if (undoStack.isNotEmpty()) {
            activeBlocks = undoStack.removeLast()
            SoundPlayer.playClickSound()
            checkChallenges()
        }
    }

    fun canUndo(): Boolean = undoStack.isNotEmpty()

    private fun saveToUndo() {
        // Keep last 15 states
        if (undoStack.size >= 15) {
            undoStack.removeFirst()
        }
        undoStack.add(activeBlocks.toList())
    }

    fun clearWorld() {
        saveToUndo()
        activeBlocks = emptyList()
        cursorX = 5
        cursorY = 5
        cursorZ = 0
        checkChallenges()
    }

    fun resetToGarden() {
        saveToUndo()
        loadDefaultGarden()
    }

    fun loadTemplate(template: Templates.Template) {
        saveToUndo()
        activeBlocks = template.blocks.toList()
        cursorX = 5
        cursorY = 5
        cursorZ = 1
        checkChallenges()
        SoundPlayer.playSuccessSound()
    }

    fun rotateCamera() {
        cameraAngleIndex = (cameraAngleIndex + 1) % 4
        SoundPlayer.playClickSound()
    }

    fun zoomIn() {
        if (scale < 1.8f) {
            scale += 0.15f
            SoundPlayer.playClickSound()
        }
    }

    fun zoomOut() {
        if (scale > 0.6f) {
            scale -= 0.15f
            SoundPlayer.playClickSound()
        }
    }

    fun resetView() {
        scale = 1.0f
        panX = 0f
        panY = 0f
        SoundPlayer.playClickSound()
    }

    private fun checkChallenges() {
        challenges.forEach { challenge ->
            if (!completedChallenges.contains(challenge.id)) {
                if (challenge.validator(activeBlocks)) {
                    completedChallenges = completedChallenges + challenge.id
                    viewModelScope.launch {
                        _challengeCompletedEvent.emit(challenge)
                    }
                    SoundPlayer.playSuccessSound()
                }
            }
        }
    }

    fun saveWorld(name: String, onFinished: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val blockDatas = activeBlocks.map { it.toData() }
            val json = jsonAdapter.toJson(blockDatas)
            val entity = WorldEntity(
                name = name.ifBlank { "Mundo Desconocido" },
                blocksJson = json
            )
            repository.insertWorld(entity)
            viewModelScope.launch(Dispatchers.Main) {
                onFinished()
                SoundPlayer.playSuccessSound()
            }
        }
    }

    fun loadWorld(entity: WorldEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val blockDatas = jsonAdapter.fromJson(entity.blocksJson) ?: emptyList()
                val loadedBlocks = blockDatas.mapNotNull { it.toBlock() }
                viewModelScope.launch(Dispatchers.Main) {
                    saveToUndo()
                    activeBlocks = loadedBlocks
                    cursorX = 5
                    cursorY = 5
                    cursorZ = 1
                    checkChallenges()
                    SoundPlayer.playSuccessSound()
                }
            } catch (e: Exception) {
                // Silently log or handle
            }
        }
    }

    fun deleteWorld(entity: WorldEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteWorld(entity)
            viewModelScope.launch(Dispatchers.Main) {
                SoundPlayer.playDestroySound()
            }
        }
    }
}
