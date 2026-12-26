package com.sneezerray.search.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sneezerray.search.data.local.BookmarkEntity
import com.sneezerray.search.data.local.BookmarkFolderEntity
import com.sneezerray.search.data.local.DownloadRecordEntity
import com.sneezerray.search.data.local.HistoryEntity
import com.sneezerray.search.data.local.SearchHistoryEntity
import com.sneezerray.search.engine.UrlUtils
import com.sneezerray.search.ui.theme.SearchBrandColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksSheet(
    folders: List<BookmarkFolderEntity>,
    bookmarks: List<BookmarkEntity>,
    currentUrl: String,
    currentTitle: String,
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onCreateFolder: (name: String, parentId: String?) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onSaveBookmark: (title: String, url: String, folderId: String?) -> Unit,
    onDeleteBookmark: (String) -> Unit
) {
    var activeFolderId by remember { mutableStateOf<String?>(null) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showAddBookmarkDialog by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    val activeFolder = folders.find { it.id == activeFolderId }
    val visibleFolders = folders.filter { it.parentId == activeFolderId }
    val visibleBookmarks = bookmarks.filter { it.folderId == activeFolderId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = BrandShape.Sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(
                title = activeFolder?.name ?: "Bookmarks",
                subtitle = "${visibleBookmarks.size} saved pages",
                icon = Icons.Rounded.Bookmark,
                onBack = if (activeFolder != null) {
                    { activeFolderId = activeFolder.parentId }
                } else null,
                onClose = onDismiss
            )

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search bookmarks") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = BrandShape.Tile,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = BrandShape.Pill,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.bouncyClickable { showNewFolderDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("New folder", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Surface(
                    shape = BrandShape.Pill,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.bouncyClickable { showAddBookmarkDialog = true }
                ) {
                    Text(
                        text = "Add bookmark",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }

            val filtered = visibleBookmarks.filter {
                query.isBlank() || it.title.contains(query, true) || it.url.contains(query, true)
            }
            val filteredFolders = visibleFolders.filter { query.isBlank() || it.name.contains(query, true) }

            if (filtered.isEmpty() && filteredFolders.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.Bookmark,
                    title = if (query.isBlank()) "Nothing saved here yet" else "No matches",
                    message = if (query.isBlank()) {
                        "Bookmark pages you visit often and they will appear here."
                    } else {
                        "Try a different name or address."
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 440.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredFolders, key = { it.id }) { folder ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyClickable { activeFolderId = folder.id }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SearchBrandColors.SoftSignatureBrush),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(folder.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            SpringIconButton(onClick = { onDeleteFolder(folder.id) }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete folder", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    items(filtered, key = { it.id }) { bm ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyClickable { onOpenUrl(bm.url); onDismiss() }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SiteFavicon(url = bm.url, label = bm.title, size = 34.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    bm.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    bm.url,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            SpringIconButton(onClick = { onDeleteBookmark(bm.id) }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete bookmark", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewFolderDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("New folder", fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Folder name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { onCreateFolder(name, activeFolderId); showNewFolderDialog = false },
                    enabled = name.isNotBlank()
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddBookmarkDialog) {
        var title by remember { mutableStateOf(currentTitle) }
        var url by remember { mutableStateOf(currentUrl) }
        AlertDialog(
            onDismissRequest = { showAddBookmarkDialog = false },
            title = { Text("Add bookmark", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { onSaveBookmark(title, url, activeFolderId); showAddBookmarkDialog = false },
                    enabled = url.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddBookmarkDialog = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorySheet(
    browsingHistory: List<HistoryEntity>,
    searchHistory: List<SearchHistoryEntity>,
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onRunSearch: (String) -> Unit,
    onDeleteHistoryItem: (Long) -> Unit,
    onDeleteSearchItem: (String) -> Unit,
    onOpenClearData: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var filterText by remember { mutableStateOf("") }
    val dateFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = BrandShape.Sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(
                title = "History",
                subtitle = "Pages and searches on this device",
                icon = Icons.Rounded.History,
                onClose = onDismiss
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HistoryFilterChip(
                    label = "Pages (${browsingHistory.size})",
                    selected = selectedTab == 0,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 0 }
                )
                HistoryFilterChip(
                    label = "Searches (${searchHistory.size})",
                    selected = selectedTab == 1,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 1 }
                )
            }

            OutlinedTextField(
                value = filterText,
                onValueChange = { filterText = it },
                placeholder = { Text("Filter history") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = BrandShape.Tile,
                modifier = Modifier.fillMaxWidth()
            )

            val pages = browsingHistory.filter {
                filterText.isBlank() || it.title.contains(filterText, true) || it.url.contains(filterText, true)
            }
            val searches = searchHistory.filter { filterText.isBlank() || it.query.contains(filterText, true) }

            if ((selectedTab == 0 && pages.isEmpty()) || (selectedTab == 1 && searches.isEmpty())) {
                EmptyState(
                    icon = Icons.Rounded.History,
                    title = if (filterText.isBlank()) "No history yet" else "No matching entries",
                    message = if (filterText.isBlank()) {
                        "Pages you visit will appear here. Private browsing is never recorded."
                    } else {
                        "Try another search term."
                    },
                    actionLabel = "Clear browsing data",
                    onAction = onOpenClearData
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    if (selectedTab == 0) {
                        items(pages, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncyClickable { onOpenUrl(item.url); onDismiss() }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SiteFavicon(url = item.url, label = item.title, size = 32.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        item.title.ifBlank { UrlUtils.extractDisplayDomain(item.url) },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${dateFormat.format(Date(item.visitedAt))} • ${UrlUtils.extractDisplayDomain(item.url)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                SpringIconButton(onClick = { onDeleteHistoryItem(item.id) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete entry", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    } else {
                        items(searches, key = { it.query }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncyClickable { onRunSearch(item.query); onDismiss() }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(SearchBrandColors.SoftSignatureBrush),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.query, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = dateFormat.format(Date(item.searchedAt)),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                SpringIconButton(onClick = { onDeleteSearchItem(item.query) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete search", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
            TextButton(onClick = onOpenClearData, modifier = Modifier.align(Alignment.End)) {
                Text("Clear browsing data")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        modifier = modifier,
        shape = BrandShape.Pill,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsSheet(
    downloads: List<DownloadRecordEntity>,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onOpenFile: (DownloadRecordEntity) -> Unit,
    onShareFile: (DownloadRecordEntity) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onCancel: (String) -> Unit,
    onRetry: (String) -> Unit
) {
    LaunchedEffect(Unit) { onRefresh() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = BrandShape.Sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(
                title = "Downloads",
                subtitle = "${downloads.size} files on this device",
                icon = Icons.Rounded.Download,
                onClose = onDismiss
            )

            Surface(
                shape = BrandShape.Pill,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.bouncyClickable(onClick = onRefresh)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                    Text("Refresh status", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (downloads.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.Download,
                    title = "No downloads yet",
                    message = "Files you download while browsing will show up here."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 440.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(downloads, key = { it.id }) { item ->
                        PremiumCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(
                                            if (item.status == "COMPLETED") SearchBrandColors.SoftCoolBrush
                                            else SearchBrandColors.SoftSignatureBrush
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = if (item.status == "COMPLETED") SearchBrandColors.GoogleGreen
                                        else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        item.fileName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val progressText = when (item.status) {
                                        "RUNNING", "PAUSED" -> {
                                            val pct = if (item.totalBytes > 0) {
                                                " · ${(item.bytesDownloaded * 100 / item.totalBytes).toInt()}%"
                                            } else ""
                                            val speed = if (item.status == "RUNNING" && item.speedBytesPerSec > 0) {
                                                " · ${formatBytes(item.speedBytesPerSec)}/s"
                                            } else ""
                                            val eta = if (item.status == "RUNNING" && item.etaSeconds in 0..86_400) {
                                                " · ${item.etaSeconds}s left"
                                            } else ""
                                            "${formatBytes(item.bytesDownloaded)} / ${formatBytes(item.totalBytes)}$pct$speed$eta"
                                        }
                                        "COMPLETED" -> formatBytes(if (item.totalBytes > 0) item.totalBytes else item.bytesDownloaded)
                                        else -> formatBytes(item.totalBytes)
                                    }
                                    Text(
                                        text = "${item.status.replace('_', ' ').lowercase()} • $progressText",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (item.errorMessage != null && item.status != "COMPLETED") {
                                        Text(
                                            text = item.errorMessage,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                            if (item.status == "RUNNING" || item.status == "PAUSED") {
                                androidx.compose.material3.LinearProgressIndicator(
                                    progress = {
                                        if (item.totalBytes > 0) {
                                            (item.bytesDownloaded.toFloat() / item.totalBytes).coerceIn(0f, 1f)
                                        } else 0f
                                    },
                                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                when (item.status) {
                                    "RUNNING" -> TextButton(onClick = { onPause(item.id) }) { Text("Pause") }
                                    "PAUSED" -> TextButton(onClick = { onResume(item.id) }) { Text("Resume") }
                                    "FAILED", "CANCELLED" -> TextButton(onClick = { onRetry(item.id) }) { Text("Retry") }
                                }
                                if (item.status == "RUNNING" || item.status == "PENDING" || item.status == "PAUSED") {
                                    TextButton(onClick = { onCancel(item.id) }) { Text("Cancel") }
                                }
                                if (item.status == "COMPLETED") {
                                    SpringIconButton(onClick = { onOpenFile(item) }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Rounded.OpenInNew, contentDescription = "Open file", modifier = Modifier.size(19.dp))
                                    }
                                    SpringIconButton(onClick = { onShareFile(item) }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Share file", modifier = Modifier.size(19.dp))
                                    }
                                }
                                TextButton(onClick = { onDeleteRecord(item.id) }) {
                                    Text("Remove", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "Size unknown"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb) else String.format(Locale.US, "%.0f KB", kb)
}
