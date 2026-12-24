package com.sneezerray.search.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sneezerray.search.ui.theme.SearchBrandColors
import kotlin.random.Random

private const val GRID = 4
private const val N = 1
private const val E = 2
private const val S = 4
private const val W = 8
private val DIRECTION_BITS = intArrayOf(N, E, S, W)
private val DELTA_ROW = intArrayOf(-1, 0, 1, 0)
private val DELTA_COL = intArrayOf(0, 1, 0, -1)

private data class PipeGame(
    val masks: List<Int>,
    val moves: Int = 0,
    val seed: Int = 0
)

private fun rotateMask(mask: Int): Int {
    var rotated = 0
    for (dir in 0..3) {
        if (mask and DIRECTION_BITS[dir] != 0) {
            rotated = rotated or DIRECTION_BITS[(dir + 1) % 4]
        }
    }
    return rotated
}

private fun generatePuzzle(seed: Int): PipeGame {
    val random = Random(seed)
    val size = GRID * GRID
    val solution = IntArray(size) { 0 }
    val visited = BooleanArray(size)
    val start = 0
    val end = size - 1

    // Carve a guaranteed connected route from top-left to bottom-right.
    fun carve(index: Int): Boolean {
        visited[index] = true
        if (index == end) return true
        val row = index / GRID
        val col = index % GRID
        val dirs = (0..3).shuffled(random)
        for (dir in dirs) {
            val nr = row + DELTA_ROW[dir]
            val nc = col + DELTA_COL[dir]
            if (nr !in 0 until GRID || nc !in 0 until GRID) continue
            val next = nr * GRID + nc
            if (visited[next]) continue
            solution[index] = solution[index] or DIRECTION_BITS[dir]
            solution[next] = solution[next] or DIRECTION_BITS[(dir + 2) % 4]
            if (carve(next)) return true
            solution[index] = solution[index] and DIRECTION_BITS[dir].inv()
            solution[next] = solution[next] and DIRECTION_BITS[(dir + 2) % 4].inv()
            visited[next] = false
        }
        return false
    }
    carve(start)

    val shapes = intArrayOf(N or S, E or W, N or E, E or S, S or W, W or N)
    val scrambled = IntArray(size) { index ->
        val base = if (solution[index] != 0) solution[index] else shapes[random.nextInt(shapes.size)]
        var mask = base
        val turns = if (solution[index] != 0) random.nextInt(1, 4) else random.nextInt(0, 4)
        repeat(turns) { mask = rotateMask(mask) }
        mask
    }
    return PipeGame(masks = scrambled.toList(), seed = seed)
}

private fun connectedTiles(masks: List<Int>): Set<Int> {
    val connected = mutableSetOf<Int>()
    val queue = ArrayDeque<Int>()
    queue.add(0)
    connected.add(0)
    while (queue.isNotEmpty()) {
        val index = queue.removeFirst()
        val row = index / GRID
        val col = index % GRID
        for (dir in 0..3) {
            if (masks[index] and DIRECTION_BITS[dir] == 0) continue
            val nr = row + DELTA_ROW[dir]
            val nc = col + DELTA_COL[dir]
            if (nr !in 0 until GRID || nc !in 0 until GRID) continue
            val next = nr * GRID + nc
            if (next in connected) continue
            if (masks[next] and DIRECTION_BITS[(dir + 2) % 4] != 0) {
                connected.add(next)
                queue.add(next)
            }
        }
    }
    return connected
}

/** One offline, creative interactive puzzle: rotate pipe tiles to link the spring to the destination. */
@Composable
fun OfflinePipePuzzleScreen(onBack: () -> Unit) {
    var game by remember { mutableStateOf(generatePuzzle(Random.nextInt(1_000_000))) }
    val connected = remember(game.masks) { connectedTiles(game.masks) }
    val solved = GRID * GRID - 1 in connected

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Back") }
            Column(modifier = Modifier.weight(1f)) {
                Text("Pipe Pathway", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Offline puzzle · no network, no tracking", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { game = generatePuzzle(Random.nextInt(1_000_000)) }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "New puzzle")
            }
        }

        Surface(shape = BrandShape.Card, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Tap a tile to rotate it. Connect the blue source in the top-left to the gold target in the bottom-right.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Moves: ${game.moves}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Text("Connected: ${connected.size}/${GRID * GRID}", style = MaterialTheme.typography.labelLarge)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                        .padding(10.dp)
                ) {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (row in 0 until GRID) {
                            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (col in 0 until GRID) {
                                    val index = row * GRID + col
                                    val isLit = index in connected
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .background(
                                                if (isLit) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .bouncyClickable {
                                                if (solved) return@bouncyClickable
                                                val updated = game.masks.toMutableList()
                                                updated[index] = rotateMask(updated[index])
                                                game = game.copy(masks = updated, moves = game.moves + 1)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Canvas(modifier = Modifier.size(72.dp)) {
                                            val center = Offset(size.width / 2, size.height / 2)
                                            val reach = size.width / 2
                                            val pipeColor = when {
                                                index == 0 -> SearchBrandColors.GoogleBlue
                                                index == GRID * GRID - 1 -> SearchBrandColors.GoogleYellow
                                                isLit -> SearchBrandColors.GoogleGreen
                                                else -> Color(0xFF8A94A8)
                                            }
                                            val mask = game.masks[index]
                                            for (dir in 0..3) {
                                                if (mask and DIRECTION_BITS[dir] == 0) continue
                                                val end = center + Offset(
                                                    x = DELTA_COL[dir] * reach,
                                                    y = DELTA_ROW[dir] * reach
                                                )
                                                drawLine(pipeColor, center, end, strokeWidth = 10.dp.toPx(), cap = StrokeCap.Round)
                                            }
                                            drawCircle(pipeColor, radius = 8.dp.toPx(), center = center)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (solved) {
                    Text(
                        "Flow connected in ${game.moves} moves!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SearchBrandColors.GoogleGreen
                    )
                    Button(onClick = { game = generatePuzzle(Random.nextInt(1_000_000)) }) {
                        Text("Play a new puzzle")
                    }
                } else {
                    Spacer(modifier = Modifier.size(2.dp))
                    Text("Puzzle #${game.seed}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
