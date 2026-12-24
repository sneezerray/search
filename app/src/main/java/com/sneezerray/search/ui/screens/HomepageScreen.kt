package com.sneezerray.search.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.sneezerray.search.R
import com.sneezerray.search.data.local.FavoriteShortcutEntity
import com.sneezerray.search.data.local.HistoryEntity
import com.sneezerray.search.data.model.DiscoverArticle
import com.sneezerray.search.data.model.HomepageWallpaper
import com.sneezerray.search.data.preferences.BrowserSettings
import com.sneezerray.search.engine.UrlUtils
import com.sneezerray.search.ui.theme.SearchBrandColors
import com.sneezerray.search.ui.theme.SeasonalPalette
import com.sneezerray.search.ui.theme.isDarkTheme
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomepageScreen(
    isIncognito: Boolean,
    settings: BrowserSettings,
    shortcuts: List<FavoriteShortcutEntity>,
    browsingHistory: List<HistoryEntity>,
    bookmarkCount: Int,
    downloadCount: Int,
    discoverArticles: List<DiscoverArticle>,
    discoverLoading: Boolean,
    weather: com.sneezerray.search.data.model.WeatherSnapshot?,
    voiceSearchAvailable: Boolean,
    tabCount: Int,
    onEnableWeather: () -> Unit,
    onOpenGame: () -> Unit,
    onSearchTap: () -> Unit,
    onVoiceSearchTap: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onAddShortcut: (String, String) -> Unit,
    onDeleteShortcut: (String) -> Unit,
    onNewIncognitoTab: () -> Unit,
    onOpenTabOverview: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onRefreshDiscover: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit
) {
    var showAddShortcutDialog by remember { mutableStateOf(false) }
    var editingShortcuts by remember { mutableStateOf(false) }

    val frequentSites = remember(browsingHistory) {
        browsingHistory
            .groupBy { UrlUtils.extractHost(it.url).removePrefix("www.").ifBlank { it.title } }
            .map { (host, visits) ->
                val newest = visits.maxByOrNull { it.visitedAt } ?: visits.first()
                Triple(host, visits.size, newest)
            }
            .sortedByDescending { it.second }
            .take(8)
    }
    val recentSites = remember(browsingHistory) { browsingHistory.take(4) }

    Box(modifier = Modifier.fillMaxSize()) {
        HomeBackdrop(isIncognito = isIncognito, settings = settings)

        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 130.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            item {
                EnterAnimation {
                    HomeHeader(
                        isIncognito = isIncognito,
                        tabCount = tabCount,
                        onNewIncognitoTab = onNewIncognitoTab,
                        onOpenTabOverview = onOpenTabOverview,
                        onOpenWallpaperPicker = onOpenWallpaperPicker,
                        onOpenSettings = onOpenSettings
                    )
                }
            }

            item {
                EnterAnimation(delay = 60) {
                    HomeHero(
                        isIncognito = isIncognito,
                        settings = settings,
                        voiceSearchAvailable = voiceSearchAvailable,
                        onSearchTap = onSearchTap,
                        onVoiceSearchTap = onVoiceSearchTap
                    )
                }
            }

            item {
                EnterAnimation(delay = 110) {
                    QuickAccessRow(
                        bookmarkCount = bookmarkCount,
                        historyCount = browsingHistory.size,
                        downloadCount = downloadCount,
                        tabCount = tabCount,
                        onBookmarks = onOpenBookmarks,
                        onHistory = onOpenHistory,
                        onDownloads = onOpenDownloads,
                        onTabs = onOpenTabOverview
                    )
                }
            }

            if (!isIncognito) {
                item {
                    EnterAnimation(delay = 130) {
                        WeatherCard(
                            settings = settings,
                            weather = weather,
                            onEnableWeather = onEnableWeather
                        )
                    }
                }

                item {
                    EnterAnimation(delay = 140) {
                        PremiumCard(onClick = onOpenGame, accent = SearchBrandColors.WarmBrush) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.Icon(
                                    imageVector = Icons.Rounded.Extension,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.size(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Pipe Pathway · Offline Game", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("Rotate pipes to connect the flow. No network required.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                            }
                        }
                    }
                }

                item {
                    EnterAnimation(delay = 150) {
                        FavouritesSection(
                            shortcuts = shortcuts,
                            editing = editingShortcuts,
                            onEditingChange = { editingShortcuts = it },
                            onAdd = { showAddShortcutDialog = true },
                            onOpenUrl = onOpenUrl,
                            onDelete = onDeleteShortcut
                        )
                    }
                }

                if (frequentSites.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Frequently visited",
                            subtitle = "Your most-used corners of the web",
                            icon = Icons.Rounded.Search
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            frequentSites.take(3).forEach { (host, count, visit) ->
                                FrequentSiteChip(
                                    modifier = Modifier.weight(1f),
                                    host = host,
                                    visits = count,
                                    title = visit.title,
                                    url = visit.url,
                                    onClick = { onOpenUrl(visit.url) }
                                )
                            }
                        }
                    }
                }

                if (recentSites.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(
                                title = "Recently visited",
                                subtitle = "Pick up where you left off",
                                icon = Icons.Rounded.History,
                                actionLabel = "See all",
                                onAction = onOpenHistory
                            )
                            Card(
                                shape = BrandShape.Card,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    recentSites.forEachIndexed { index, item ->
                                        RecentSiteRow(item = item, onClick = { onOpenUrl(item.url) })
                                        if (index < recentSites.lastIndex) {
                                            androidx.compose.material3.HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (settings.showDiscoverFeed) {
                    item {
                        SectionHeader(
                            title = "Discover",
                            subtitle = "Headlines from around the web",
                            icon = Icons.Rounded.Newspaper,
                            actionLabel = if (discoverLoading) "Loading" else "Refresh",
                            onAction = onRefreshDiscover
                        )
                    }

                    if (discoverLoading && discoverArticles.isEmpty()) {
                        items(3) { SkeletonDiscoverCard() }
                    } else if (discoverArticles.isEmpty()) {
                        item {
                            PremiumCard {
                                EmptyState(
                                    icon = Icons.Rounded.Newspaper,
                                    title = "No headlines right now",
                                    message = "Connect to the internet to load Discover, or turn it off in Settings.",
                                    actionLabel = "Try again",
                                    onAction = onRefreshDiscover
                                )
                            }
                        }
                    } else {
                        items(discoverArticles, key = { it.id }) { article ->
                            DiscoverCard(article = article, onClick = { onOpenUrl(article.url) })
                        }
                    }
                }
            }
        }
    }

    if (showAddShortcutDialog) {
        AddShortcutDialog(
            onDismiss = { showAddShortcutDialog = false },
            onConfirm = { title, url ->
                onAddShortcut(title, url)
                showAddShortcutDialog = false
            }
        )
    }
}

@Composable
private fun HomeHeader(
    isIncognito: Boolean,
    tabCount: Int,
    onNewIncognitoTab: () -> Unit,
    onOpenTabOverview: () -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = BrandShape.Pill,
            color = if (isIncognito) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
            },
            shadowElevation = 2.dp,
            modifier = Modifier.bouncyClickable(onClick = onNewIncognitoTab)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VisibilityOff,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (isIncognito) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (isIncognito) "Private session" else "Incognito",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!isIncognito) {
                SpringIconButton(onClick = onOpenWallpaperPicker) {
                    Icon(Icons.Rounded.Palette, contentDescription = "Customise wallpaper")
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .bouncyClickable(onClick = onOpenTabOverview)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .border(2.dp, SearchBrandColors.GoogleBlue, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (tabCount > 99) "99+" else tabCount.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            SpringIconButton(onClick = onOpenSettings) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings")
            }
        }
    }
}

@Composable
private fun HomeHero(
    isIncognito: Boolean,
    settings: BrowserSettings,
    voiceSearchAvailable: Boolean,
    onSearchTap: () -> Unit,
    onVoiceSearchTap: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isIncognito) {
            Box(modifier = Modifier.size(84.dp)) {
                AmbientGlow(
                    modifier = Modifier.matchParentSize(),
                    color = SearchBrandColors.GoogleBlue,
                    alpha = 0.22f
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.matchParentSize()
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Private Search",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Nothing here is saved to history or search suggestions",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp, bottom = 22.dp)
            )
        } else {
            BrandMark(size = 84.dp, rounded = 24.dp, showGlow = true)
            Spacer(modifier = Modifier.height(12.dp))
            GradientText(
                text = "Search",
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "Explore the web, beautifully.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 24.dp)
            )
        }

        val borderBrush = remember {
            Brush.linearGradient(
                listOf(
                    SearchBrandColors.GoogleBlue.copy(alpha = 0.65f),
                    SearchBrandColors.GoogleRed.copy(alpha = 0.5f),
                    SearchBrandColors.GoogleGreen.copy(alpha = 0.65f)
                )
            )
        }
        Surface(
            shape = RoundedCornerShape(30.dp),
            shadowElevation = 8.dp,
            tonalElevation = 2.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .border(1.5.dp, borderBrush, RoundedCornerShape(30.dp))
                .bouncyClickable(onClick = onSearchTap)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = SearchBrandColors.GoogleBlue,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Search ${settings.searchEngine.label} or type a URL",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (voiceSearchAvailable) {
                    SpringIconButton(onClick = onVoiceSearchTap) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Voice search",
                            tint = SearchBrandColors.GoogleRed
                        )
                    }
                }
            }
        }

        if (!isIncognito && (settings.adBlockingEnabled || settings.trackerBlockingEnabled)) {
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = BrandShape.Pill,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                modifier = Modifier.bouncyClickable(onClick = { })
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = SearchBrandColors.GoogleGreen,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${settings.totalAdsBlocked + settings.totalTrackersBlocked} ads & trackers blocked",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickAccessRow(
    bookmarkCount: Int,
    historyCount: Int,
    downloadCount: Int,
    tabCount: Int,
    onBookmarks: () -> Unit,
    onHistory: () -> Unit,
    onDownloads: () -> Unit,
    onTabs: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickAccessTile(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.Bookmarks,
            label = "Saved",
            count = bookmarkCount,
            tint = SearchBrandColors.GoogleBlue,
            onClick = onBookmarks
        )
        QuickAccessTile(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.History,
            label = "History",
            count = historyCount,
            tint = SearchBrandColors.GoogleRed,
            onClick = onHistory
        )
        QuickAccessTile(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.Download,
            label = "Files",
            count = downloadCount,
            tint = SearchBrandColors.GoogleGreen,
            onClick = onDownloads
        )
        QuickAccessTile(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.VisibilityOff,
            label = "Tabs",
            count = tabCount,
            tint = SearchBrandColors.GoogleYellow,
            onClick = onTabs
        )
    }
}

@Composable
private fun QuickAccessTile(
    modifier: Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    count: Int,
    tint: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.bouncyClickable(onClick = onClick),
        shape = BrandShape.Tile,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
            Text(
                text = if (count > 99) "99+" else count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FavouritesSection(
    shortcuts: List<FavoriteShortcutEntity>,
    editing: Boolean,
    onEditingChange: (Boolean) -> Unit,
    onAdd: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = "Favourites",
            subtitle = "Your shortcuts, one tap away",
            icon = Icons.Rounded.Search,
            actionLabel = if (editing) "Done" else if (shortcuts.isNotEmpty()) "Edit" else null,
            onAction = { onEditingChange(!editing) }
        )

        val items: List<FavoriteShortcutEntity?> = shortcuts.map { it } + null
        items.chunked(4).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { shortcut ->
                    if (shortcut == null) {
                        ShortcutTile(
                            modifier = Modifier.weight(1f),
                            title = "Add",
                            url = "",
                            accent = MaterialTheme.colorScheme.primary,
                            isAddTile = true,
                            showDelete = false,
                            onClick = onAdd,
                            onLongClick = {},
                            onDelete = {}
                        )
                    } else {
                        ShortcutTile(
                            modifier = Modifier.weight(1f),
                            title = shortcut.title,
                            url = shortcut.url,
                            accent = Color(shortcut.accentHex),
                            isAddTile = false,
                            showDelete = editing,
                            onClick = { onOpenUrl(shortcut.url) },
                            onLongClick = { onEditingChange(!editing) },
                            onDelete = { onDelete(shortcut.id) }
                        )
                    }
                }
                repeat(4 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShortcutTile(
    modifier: Modifier,
    title: String,
    url: String,
    accent: Color,
    isAddTile: Boolean,
    showDelete: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .bouncyClickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shadowElevation = 2.dp,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isAddTile) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add shortcut",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        SiteFavicon(url = url, label = title, size = 36.dp, accent = accent)
                    }
                }
            }
            if (showDelete) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .size(22.dp)
                        .align(Alignment.TopEnd)
                        .bouncyClickable(onClick = onDelete)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove shortcut",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FrequentSiteChip(
    modifier: Modifier,
    host: String,
    visits: Int,
    title: String,
    url: String,
    onClick: () -> Unit
) {
    Surface(
        shape = BrandShape.Tile,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shadowElevation = 1.dp,
        modifier = modifier.bouncyClickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SiteFavicon(url = url, label = host, size = 28.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = host,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$visits visits",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RecentSiteRow(item: HistoryEntity, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SiteFavicon(url = item.url, label = item.title, size = 32.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title.ifBlank { UrlUtils.extractDisplayDomain(item.url) },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = UrlUtils.extractDisplayDomain(item.url),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun DiscoverCard(article: DiscoverArticle, onClick: () -> Unit) {
    PremiumCard(onClick = onClick, accent = SearchBrandColors.CoolBrush) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .height(4.dp)
                            .width(24.dp)
                            .clip(RoundedCornerShape(50))
                            .background(SearchBrandColors.SignatureBrush)
                    )
                    Text(
                        text = listOf(article.source, article.publishedAt)
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (article.summary.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = article.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!article.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = article.imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 92.dp, height = 92.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }
        }
    }
}

@Composable
private fun HomeBackdrop(isIncognito: Boolean, settings: BrowserSettings) {
    val isDark = isDarkTheme(settings.themeMode, isIncognito, isSystemInDarkTheme())

    if (settings.wallpaper == HomepageWallpaper.CUSTOM_IMAGE && !settings.customWallpaperPath.isNullOrBlank()) {
        val file = File(settings.customWallpaperPath)
        if (file.exists()) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = file,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = if (isDark) 0.68f else 0.48f))
                )
            }
            return
        }
    }

    AnimatedBrandBackdrop(modifier = Modifier.fillMaxSize(), incognito = isIncognito, alpha = 0.75f)
    val seasonal = SeasonalPalette.ambientColors(SeasonalPalette.current(), isDark)
    Box(modifier = Modifier.fillMaxSize()) {
        AmbientGlow(
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.TopStart),
            color = seasonal.first(),
            alpha = 1f
        )
        AmbientGlow(
            modifier = Modifier
                .size(260.dp)
                .align(Alignment.TopEnd),
            color = SearchBrandColors.GoogleRed,
            alpha = if (isDark) 0.10f else 0.12f
        )
        AmbientGlow(
            modifier = Modifier
                .size(300.dp)
                .align(Alignment.BottomCenter),
            color = seasonal.last(),
            alpha = 1f
        )
    }
}

@Composable
private fun WeatherCard(
    settings: BrowserSettings,
    weather: com.sneezerray.search.data.model.WeatherSnapshot?,
    onEnableWeather: () -> Unit
) {
    PremiumCard(onClick = if (settings.weatherEnabled) null else onEnableWeather, accent = SearchBrandColors.CoolBrush) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Icon(
                imageVector = Icons.Rounded.WbSunny,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                if (!settings.weatherEnabled) {
                    Text("Weather card", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Enable to use approximate location (about 11 km) for local weather.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (weather == null) {
                    Text("Weather", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Waiting for approximate location permission or a weather refresh.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val degrees = if (settings.weatherUseCelsius) {
                        "${weather.temperatureC.toInt()}°C"
                    } else {
                        "${(weather.temperatureC * 9 / 5 + 32).toInt()}°F"
                    }
                    Text("$degrees · ${weather.conditionLabel}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${weather.placeLabel} · Feels like ${weather.apparentTemperatureC.toInt()}°C · Humidity ${weather.humidityPercent}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AddShortcutDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add favourite", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Name") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Website URL") },
                    placeholder = { Text("https://example.com") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (url.isNotBlank()) onConfirm(title, url) },
                enabled = url.isNotBlank()
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
