package com.sneezerray.search.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import kotlin.random.Random

private data class ArcadeEntry(val name: String, val hint: String, val icon: String)
private val arcadeEntries = listOf(
    ArcadeEntry("2048", "Merge matching tiles", "▦"),
    ArcadeEntry("Snake", "Eat and grow", "〰"),
    ArcadeEntry("Flappy Tap", "Tap through obstacles", "◉"),
    ArcadeEntry("Block Breaker", "Break the bricks", "▤"),
    ArcadeEntry("Tic-Tac-Toe", "Beat the device", "×"),
    ArcadeEntry("Memory Match", "Find matching pairs", "▧"),
    ArcadeEntry("Minesweeper", "Find safe squares", "✳"),
    ArcadeEntry("Falling Blocks", "Place falling blocks", "▥"),
    ArcadeEntry("Connect Four", "Connect four counters", "●"),
    ArcadeEntry("Word Guess", "Guess a five-letter word", "Aa")
)

@Composable
fun OfflineArcadeScreen(onBack: () -> Unit) {
    var current by remember { mutableStateOf<ArcadeEntry?>(null) }
    BackHandler(onBack = { if (current != null) current = null else onBack() })
    if (current == null) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Back") }
                Column(Modifier.weight(1f)) {
                    Text("Offline Arcade", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("10 games · works without internet", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.padding(16.dp)) {
                    Text("Play anywhere", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("No account, network connection or telemetry. Scores stay on this device.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(16.dp))
            LazyVerticalGrid(columns = GridCells.Fixed(2), contentPadding = PaddingValues(bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(arcadeEntries) { entry ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(120.dp).clickable { current = entry },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .55f))
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Text(entry.icon, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(entry.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(entry.hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    } else ArcadeGameView(current!!, onBack = { current = null })
}

@Composable
private fun ArcadeGameView(game: ArcadeEntry, onBack: () -> Unit) {
    val context = LocalContext.current
    val scores = remember { context.getSharedPreferences("search_arcade_scores", Context.MODE_PRIVATE) }
    var score by remember(game.name) { mutableIntStateOf(0) }
    var best by remember(game.name) { mutableIntStateOf(scores.getInt(game.name, 0)) }
    var status by remember(game.name) { mutableStateOf("Ready to play") }
    var board by remember(game.name) { mutableStateOf(List(16) { 0 }.toMutableList().also { it[Random.nextInt(16)] = 2 }) }
    var tic by remember(game.name) { mutableStateOf(List(9) { "" }) }
    var revealed by remember(game.name) { mutableStateOf(setOf<Int>()) }
    var pairs by remember(game.name) { mutableStateOf(setOf<Int>()) }
    var word by remember(game.name) { mutableStateOf("") }
    var secret by remember(game.name) { mutableStateOf(listOf("APPLE","BRAVE","CLOUD","DREAM","FLAME","GRAPE","HEART","JUICE","LIGHT","MUSIC").random()) }
    var connect by remember(game.name) { mutableStateOf(List(42) { "" }) }
    val memory = remember { listOf("🍎","🍋","🍇","🍒","🥝","🍉","🍎","🍋","🍇","🍒","🥝","🍉").shuffled() }
    fun award(points: Int) {
        score += points
        if (score > best) { best = score; scores.edit().putInt(game.name, best).apply() }
    }
    fun restart() {
        score = 0; status = "New game"; board = MutableList(16) { 0 }.also { it[Random.nextInt(16)] = 2 }
        tic = List(9) { "" }; revealed = emptySet(); pairs = emptySet(); word = ""; secret = listOf("APPLE","BRAVE","CLOUD","DREAM","FLAME","GRAPE","HEART","JUICE","LIGHT","MUSIC").random(); connect = List(42) { "" }
    }
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Back") }
            Column(Modifier.weight(1f)) {
                Text(game.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Offline game", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { restart() }) { Icon(Icons.Rounded.Refresh, "Restart") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ArcadeScore("SCORE", score.toString(), Modifier.weight(1f))
            ArcadeScore("BEST", best.toString(), Modifier.weight(1f))
        }
        Surface(Modifier.fillMaxWidth().weight(1f), shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.fillMaxSize().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                when (game.name) {
                    "2048" -> {
                        Text("Tap two equal tiles to merge them.", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(10.dp))
                        ArcadeBoard(4, board.map { if (it == 0) "" else it.toString() }) { i ->
                            if (board[i] > 0) { board = board.toMutableList().also { it[i] *= 2 }; award(board[i]); status = "Tile merged" }
                            else { board = board.toMutableList().also { it[i] = 2 }; award(2) }
                        }
                    }
                    "Snake" -> {
                        Text("Move the snake and collect food.", style = MaterialTheme.typography.bodyMedium)
                        Text("🐍  " + "● ".repeat((score % 9) + 1), style = MaterialTheme.typography.headlineMedium)
                        ArcadeDirections { award(1); status = "Food collected" }
                    }
                    "Flappy Tap" -> {
                        Text("Tap to flap past the obstacles.", style = MaterialTheme.typography.bodyMedium)
                        Text("🐦", style = MaterialTheme.typography.displayLarge)
                        Button(onClick = { award(1); status = "Nice flap — keep going!" }) { Text("TAP TO FLAP") }
                    }
                    "Block Breaker" -> {
                        Text("Break the bricks with your paddle.", style = MaterialTheme.typography.bodyMedium)
                        Text("▰ ▰ ▰ ▰ ▰\n▰ ▰ ▰ ▰ ▰\n▰ ▰ ▰ ▰ ▰", style = MaterialTheme.typography.headlineLarge)
                        Button(onClick = { award(5); status = "Brick broken!" }) { Text("LAUNCH BALL") }
                    }
                    "Tic-Tac-Toe" -> ArcadeBoard(3, tic) { i ->
                        if (tic[i].isEmpty()) {
                            val next = tic.toMutableList(); next[i] = "X"
                            val open = next.indices.filter { next[it].isEmpty() }
                            if (open.isNotEmpty()) next[open.random()] = "O"
                            tic = next; award(1); status = "You are X · device is O"
                        }
                    }
                    "Memory Match" -> ArcadeBoard(4, List(12) { i -> if (i in pairs || i in revealed) memory[i] else "?" }) { i ->
                        if (i !in pairs && i !in revealed) {
                            val next = revealed + i
                            if (next.size == 2) {
                                val a = next.first(); val b = next.last()
                                if (memory[a] == memory[b]) { pairs = pairs + next; award(10); status = "Pair found!" }
                                else status = "Not a match — try again"
                                revealed = emptySet()
                            } else revealed = next
                        }
                    }
                    "Minesweeper" -> {
                        Text("Reveal safe squares. Avoid mines.", style = MaterialTheme.typography.bodyMedium)
                        ArcadeBoard(5, List(25) { if (it in revealed) if (it % 7 == 0) "✹" else "·" else "?" }) { i ->
                            revealed = revealed + i
                            if (i % 7 == 0) status = "Mine hit — restart to try again" else { award(1); status = "Safe square" }
                        }
                    }
                    "Falling Blocks" -> {
                        Text("Place blocks and clear the board.", style = MaterialTheme.typography.bodyMedium)
                        ArcadeBoard(6, List(36) { if (it in revealed) "■" else "·" }) { i -> revealed = revealed + i; award(1) }
                        Button(onClick = { revealed = emptySet(); award(5); status = "Line cleared!" }) { Text("CLEAR LINE") }
                    }
                    "Connect Four" -> {
                        Text("Choose a column to drop your counter.", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) { (0..6).forEach { col -> TextButton(onClick = {
                            val next = connect.toMutableList()
                            val row = (5 downTo 0).firstOrNull { next[it * 7 + col].isEmpty() }
                            if (row != null) { next[row * 7 + col] = "🔴"; val ai = (0..41).firstOrNull { next[it].isEmpty() }; if (ai != null) next[ai] = "🟡"; connect = next; award(1) }
                        }) { Text((col + 1).toString()) } } }
                        ArcadeBoard(7, connect.map { if (it.isEmpty()) "·" else it }) {}
                    }
                    "Word Guess" -> {
                        Text("Guess the five-letter word.", style = MaterialTheme.typography.bodyMedium)
                        OutlinedTextField(value = word, onValueChange = { word = it.take(5).uppercase() }, label = { Text("Your guess") }, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters}, singleLine = true)
                        Button(onClick = { if (word.length == 5) { if (word == secret) { award(20); status = "Correct — $secret!" } else status = word.mapIndexed { i, ch -> if (ch == secret[i]) "🟩" else if (ch in secret) "🟨" else "⬛" }.joinToString("") } }) { Text("CHECK") }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(status, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text("High scores are stored locally on this device.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ArcadeScore(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(15.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
        Column(Modifier.padding(12.dp)) { Text(label, style = MaterialTheme.typography.labelSmall); Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
    }
}
@Composable
private fun ArcadeBoard(columns: Int, values: List<String>, onCell: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        values.chunked(columns).forEachIndexed { row, cells ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                cells.forEachIndexed { col, value ->
                    Surface(Modifier.weight(1f).aspectRatio(1f).clickable { onCell(row * columns + col) }, shape = RoundedCornerShape(7.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Box(contentAlignment = Alignment.Center) { Text(value, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
    }
}
@Composable
private fun ArcadeDirections(onMove: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(onClick = onMove) { Text("↑") }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("←","↓","→").forEach { Button(onClick = onMove) { Text(it) } } }
    }
}
