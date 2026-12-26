package com.sneezerray.search.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sneezerray.search.data.local.TabGroupEntity
import com.sneezerray.search.data.model.ClosedTabRecord
import com.sneezerray.search.data.model.TabUiState
import com.sneezerray.search.engine.UrlUtils
import com.sneezerray.search.ui.theme.SearchBrandColors

private enum class TabFilterMode { NORMAL, GROUPS, INCOGNITO }

@Composable
fun TabOverviewScreen(
    tabs: List<TabUiState>,
    activeTabId: String,
    tabGroups: List<TabGroupEntity>,
    closedTabStack: List<ClosedTabRecord>,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onDuplicateTab: (String) -> Unit,
    onCreateTab: (isIncognito: Boolean, groupId: String?) -> Unit,
    onRestoreClosedTab: () -> Unit,
    onCreateGroup: (name: String, colorHex: Long) -> Unit,
    onRenameGroup: (groupId: String, name: String) -> Unit,
    onDeleteGroup: (groupId: String) -> Unit,
    onMoveTabToGroup: (tabId: String, groupId: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var filterMode by remember { mutableStateOf(TabFilterMode.NORMAL) }
    var selectedGroupId by remember { mutableStateOf<String?>(null) }
    var showNewGroupDialog by remember { mutableStateOf(false) }
    var renamingGroup by remember { mutableStateOf<TabGroupEntity?>(null) }

    val displayedTabs = remember(tabs, filterMode, selectedGroupId) {
        when (filterMode) {
            TabFilterMode.NORMAL -> tabs.filter { !it.isIncognito }
            TabFilterMode.INCOGNITO -> tabs.filter { it.isIncognito }
            TabFilterMode.GROUPS -> {
                if (selectedGroupId != null) {
                    tabs.filter { !it.isIncognito && it.groupId == selectedGroupId }
                } else {
                    tabs.filter { !it.isIncognito }
                }
            }
        }
    }
    val isPrivate = filterMode == TabFilterMode.INCOGNITO

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedBrandBackdrop(modifier = Modifier.fillMaxSize(), incognito = isPrivate)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .conditionalBrushBackground(
                                useBrush = !isPrivate,
                                brush = SearchBrandColors.SignatureBrush,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = if (isPrivate) MaterialTheme.colorScheme.primary else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Tabs",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${tabs.size} open ${if (tabs.size == 1) "tab" else "tabs"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedVisibility(visible = closedTabStack.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                        SpringIconButton(onClick = onRestoreClosedTab) {
                            Icon(Icons.Rounded.Restore, contentDescription = "Restore closed tab")
                        }
                    }
                    SpringIconButton(onClick = { showNewGroupDialog = true }) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New tab group")
                    }
                    TextButton(onClick = onDismiss) { Text("Done") }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .liquidGlass(BrandShape.Pill, elevation = 5.dp)
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TabFilterChip(
                    label = "Tabs (${tabs.count { !it.isIncognito }})",
                    selected = filterMode == TabFilterMode.NORMAL,
                    icon = Icons.Rounded.Layers,
                    onClick = { filterMode = TabFilterMode.NORMAL; selectedGroupId = null },
                    modifier = Modifier.weight(1f)
                )
                TabFilterChip(
                    label = "Groups (${tabGroups.size})",
                    selected = filterMode == TabFilterMode.GROUPS,
                    icon = Icons.Rounded.Folder,
                    onClick = { filterMode = TabFilterMode.GROUPS },
                    modifier = Modifier.weight(1f)
                )
                TabFilterChip(
                    label = "Private (${tabs.count { it.isIncognito }})",
                    selected = isPrivate,
                    icon = Icons.Rounded.VisibilityOff,
                    onClick = { filterMode = TabFilterMode.INCOGNITO; selectedGroupId = null },
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedVisibility(visible = filterMode == TabFilterMode.GROUPS) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (tabGroups.isEmpty()) {
                        PremiumCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "No groups yet. Organise tabs by topic.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { showNewGroupDialog = true }) { Text("Create") }
                            }
                        }
                    } else {
                        tabGroups.forEach { group ->
                            val selected = selectedGroupId == group.id
                            val count = tabs.count { it.groupId == group.id }
                            Surface(
                                shape = BrandShape.Tile,
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncyClickable {
                                        selectedGroupId = if (selected) null else group.id
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .clip(CircleShape)
                                            .background(Color(group.colorHex))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "${group.name} ($count)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    SpringIconButton(onClick = { onCreateTab(false, group.id) }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Add tab to group", modifier = Modifier.size(18.dp))
                                    }
                                    SpringIconButton(onClick = { renamingGroup = group }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Rename group", modifier = Modifier.size(17.dp))
                                    }
                                    SpringIconButton(onClick = { onDeleteGroup(group.id) }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete group", modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (displayedTabs.isEmpty()) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    EmptyState(
                        icon = if (isPrivate) Icons.Rounded.VisibilityOff else Icons.Rounded.Layers,
                        title = if (isPrivate) "No private tabs" else "No tabs here yet",
                        message = if (isPrivate) {
                            "Private tabs never appear in history or search suggestions."
                        } else {
                            "Open a new tab to start browsing."
                        },
                        actionLabel = "New tab",
                        onAction = { onCreateTab(isPrivate, selectedGroupId) }
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 168.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(displayedTabs, key = { _, tab -> tab.id }) { index, tab ->
                        val group = tabGroups.find { it.id == tab.groupId }
                        EnterAnimation(delay = (index * 28).coerceAtMost(140)) {
                            TabPreviewCard(
                                tab = tab,
                                group = group,
                                allGroups = tabGroups,
                                isActive = tab.id == activeTabId,
                                onSelect = { onSelectTab(tab.id) },
                                onClose = { onCloseTab(tab.id) },
                                onDuplicate = { onDuplicateTab(tab.id) },
                                onMoveToGroup = { grpId -> onMoveTabToGroup(tab.id, grpId) }
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .liquidGlass(RoundedCornerShape(34.dp), elevation = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { onCreateTab(isPrivate, selectedGroupId) },
                        modifier = Modifier.weight(1f),
                        shape = BrandShape.Pill,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(BrandShape.Pill)
                                    .background(if (isPrivate) BrandGradientsPrivate else SearchBrandColors.SignatureBrush)
                            )
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isPrivate) "New private tab" else "New tab", color = Color.White)
                        }
                    }
                    if (!isPrivate) {
                        Surface(
                            shape = BrandShape.Pill,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.bouncyClickable { onCreateTab(true, null) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.VisibilityOff,
                                    contentDescription = "New private tab",
                                    modifier = Modifier.size(18.dp)
                                )
                                Text("Private", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewGroupDialog) {
        GroupNameDialog(
            title = "New tab group",
            initialName = "",
            onDismiss = { showNewGroupDialog = false },
            onConfirm = { name, color ->
                onCreateGroup(name, color)
                showNewGroupDialog = false
            }
        )
    }

    renamingGroup?.let { grp ->
        GroupNameDialog(
            title = "Rename group",
            initialName = grp.name,
            onDismiss = { renamingGroup = null },
            onConfirm = { name, _ ->
                onRenameGroup(grp.id, name)
                renamingGroup = null
            }
        )
    }
}

private val BrandGradientsPrivate: Brush = SearchBrandColors.PrivateBrush

@Composable
private fun TabFilterChip(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        shape = BrandShape.Pill
    )
}

@Composable
private fun TabPreviewCard(
    tab: TabUiState,
    group: TabGroupEntity?,
    allGroups: List<TabGroupEntity>,
    isActive: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    onDuplicate: () -> Unit,
    onMoveToGroup: (String?) -> Unit
) {
    var showMoveMenu by remember { mutableStateOf(false) }
    val activeBorder = remember {
        Brush.linearGradient(
            listOf(
                SearchBrandColors.GoogleBlue,
                SearchBrandColors.GoogleRed,
                SearchBrandColors.GoogleGreen
            )
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(196.dp)
            .border(
                width = if (isActive) 2.dp else 1.dp,
                brush = if (isActive) activeBorder
                else SolidColor(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                shape = BrandShape.Card
            )
            .bouncyClickable(onClick = onSelect),
        shape = BrandShape.Card,
        colors = CardDefaults.cardColors(
            containerColor = if (tab.isIncognito) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 6.dp else 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (tab.favicon != null) {
                    androidx.compose.foundation.Image(
                        bitmap = tab.favicon.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp).clip(RoundedCornerShape(5.dp))
                    )
                } else {
                    SiteFavicon(
                        url = tab.url,
                        label = tab.title,
                        size = 20.dp,
                        accent = if (tab.isIncognito) MaterialTheme.colorScheme.primary else SearchBrandColors.GoogleBlue
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tab.title.ifBlank { "New Tab" },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                SpringIconButton(onClick = onClose, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close tab", modifier = Modifier.size(16.dp))
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .conditionalBrushBackground(
                        useBrush = !tab.isIncognito,
                        brush = SearchBrandColors.SoftCoolBrush,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (tab.isHomePage) {
                    BrandMark(size = 36.dp, rounded = 12.dp)
                } else {
                    Icon(
                        imageVector = if (tab.isIncognito) Icons.Rounded.VisibilityOff else Icons.Rounded.Public,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (tab.isHomePage) "Search homepage" else UrlUtils.extractDisplayDomain(tab.url),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (group != null) {
                        Surface(shape = BrandShape.Pill, color = Color(group.colorHex).copy(alpha = 0.16f)) {
                            Text(
                                text = group.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (tab.isDesktopMode) {
                        Icon(
                            Icons.Rounded.DesktopWindows,
                            contentDescription = "Desktop mode",
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    SpringIconButton(onClick = onDuplicate, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate tab", modifier = Modifier.size(15.dp))
                    }
                    if (!tab.isIncognito && allGroups.isNotEmpty()) {
                        Box {
                            SpringIconButton(onClick = { showMoveMenu = true }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.DriveFileMove, contentDescription = "Move to group", modifier = Modifier.size(16.dp))
                            }
                            DropdownMenu(
                                expanded = showMoveMenu,
                                onDismissRequest = { showMoveMenu = false },
                                shape = BrandShape.Tile
                            ) {
                                DropdownMenuItem(
                                    text = { Text("No group") },
                                    onClick = { onMoveToGroup(null); showMoveMenu = false }
                                )
                                allGroups.forEach { g ->
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = Color(g.colorHex))
                                        },
                                        text = { Text(g.name) },
                                        onClick = { onMoveToGroup(g.id); showMoveMenu = false }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupNameDialog(
    title: String,
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String, Long) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    val palette = SearchBrandColors.GroupPalette.map { it.toArgb().toLong() }
    var selectedColor by remember { mutableLongStateOf(palette.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Group name") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    palette.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selectedColor == hex) 3.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name.ifBlank { "Group" }, selectedColor) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
