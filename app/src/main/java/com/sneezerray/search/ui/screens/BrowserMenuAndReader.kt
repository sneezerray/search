package com.sneezerray.search.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sneezerray.search.data.model.PageErrorInfo
import com.sneezerray.search.data.model.ReaderArticle
import com.sneezerray.search.data.model.SslFailureInfo
import com.sneezerray.search.data.model.TabUiState
import com.sneezerray.search.ui.BrowserSheet
import com.sneezerray.search.ui.theme.SearchBrandColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserMenuSheet(
    tab: TabUiState,
    isBookmarked: Boolean,
    pipSupported: Boolean,
    onDismiss: () -> Unit,
    onNewTab: () -> Unit,
    onNewIncognitoTab: () -> Unit,
    onToggleBookmark: () -> Unit,
    onSharePage: () -> Unit,
    onOpenFindInPage: () -> Unit,
    onOpenReaderMode: () -> Unit,
    onToggleDesktopSite: () -> Unit,
    onEnterPip: () -> Unit,
    onZoomChanged: (Int) -> Unit,
    onNavigateSheet: (BrowserSheet) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = BrandShape.Sheet,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SheetHeader(
                title = "Page actions",
                subtitle = if (tab.isHomePage) "New tab" else tab.title,
                icon = Icons.Rounded.Tune,
                onClose = onDismiss
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MenuTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Add,
                    label = "New tab",
                    tint = SearchBrandColors.GoogleBlue,
                    onClick = { onDismiss(); onNewTab() }
                )
                MenuTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.VisibilityOff,
                    label = "Incognito",
                    tint = SearchBrandColors.NeutralIcon,
                    onClick = { onDismiss(); onNewIncognitoTab() }
                )
                MenuTile(
                    modifier = Modifier.weight(1f),
                    icon = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    label = if (isBookmarked) "Saved" else "Bookmark",
                    tint = SearchBrandColors.GoogleYellow,
                    enabled = !tab.isHomePage,
                    highlighted = isBookmarked,
                    onClick = { onToggleBookmark(); onDismiss() }
                )
                MenuTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Share,
                    label = "Share",
                    tint = SearchBrandColors.GoogleGreen,
                    enabled = !tab.isHomePage,
                    onClick = { onDismiss(); onSharePage() }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MenuTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.FindInPage,
                    label = "Find",
                    tint = SearchBrandColors.GoogleBlue,
                    enabled = !tab.isHomePage,
                    onClick = onOpenFindInPage
                )
                MenuTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.AutoStories,
                    label = "Reader",
                    tint = SearchBrandColors.GoogleGreen,
                    enabled = !tab.isHomePage,
                    onClick = onOpenReaderMode
                )
                MenuTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.DesktopWindows,
                    label = "Desktop",
                    tint = SearchBrandColors.GoogleRed,
                    highlighted = tab.isDesktopMode,
                    onClick = { onToggleDesktopSite(); onDismiss() }
                )
                MenuTile(
                    modifier = Modifier.weight(1f),
                    icon = if (pipSupported) Icons.Rounded.PictureInPictureAlt else Icons.Rounded.Shield,
                    label = if (pipSupported) "PiP" else "Shield",
                    tint = SearchBrandColors.GoogleYellow,
                    enabled = !tab.isHomePage || !pipSupported,
                    onClick = {
                        if (pipSupported) {
                            onDismiss(); onEnterPip()
                        } else {
                            onNavigateSheet(BrowserSheet.SiteShield)
                        }
                    }
                )
            }

            AnimatedVisibility(visible = !tab.isHomePage, enter = fadeIn(), exit = fadeOut()) {
                PremiumCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Page zoom", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "${tab.zoomPercent}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Slider(
                        value = tab.zoomPercent.toFloat(),
                        onValueChange = { onZoomChanged((it / 5f).roundToInt() * 5) },
                        valueRange = 75f..200f
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MenuListRow(
                    icon = Icons.Rounded.Bookmarks,
                    title = "Bookmarks & folders",
                    tint = SearchBrandColors.GoogleBlue
                ) { onNavigateSheet(BrowserSheet.Bookmarks) }
                MenuListRow(
                    icon = Icons.Rounded.History,
                    title = "History & searches",
                    tint = SearchBrandColors.GoogleRed
                ) { onNavigateSheet(BrowserSheet.History) }
                MenuListRow(
                    icon = Icons.Rounded.Download,
                    title = "Downloads",
                    tint = SearchBrandColors.GoogleGreen
                ) { onNavigateSheet(BrowserSheet.Downloads) }
                MenuListRow(
                    icon = Icons.Rounded.Shield,
                    title = "Ad & tracker shield",
                    tint = SearchBrandColors.GoogleGreen
                ) { onNavigateSheet(BrowserSheet.SiteShield) }
                MenuListRow(
                    icon = Icons.Rounded.Extension,
                    title = "Extensions",
                    tint = SearchBrandColors.ExtensionPurple
                ) { onNavigateSheet(BrowserSheet.Extensions) }
                MenuListRow(
                    icon = Icons.Rounded.CloudSync,
                    title = "Sync & encrypted backup",
                    tint = SearchBrandColors.GoogleBlue
                ) { onNavigateSheet(BrowserSheet.Sync) }
                MenuListRow(
                    icon = Icons.Rounded.CleaningServices,
                    title = "Clear browsing data",
                    tint = SearchBrandColors.GoogleRed
                ) { onNavigateSheet(BrowserSheet.ClearData) }
                MenuListRow(
                    icon = Icons.Rounded.Settings,
                    title = "Settings",
                    tint = SearchBrandColors.GoogleYellow
                ) { onNavigateSheet(BrowserSheet.Settings) }
            }
        }
    }
}

@Composable
private fun MenuTile(
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    tint: Color,
    enabled: Boolean = true,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.bouncyClickable(enabled = enabled, onClick = onClick),
        shape = BrandShape.Tile,
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (enabled) 0.6f else 0.3f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = if (enabled) 0.15f else 0.06f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (enabled) tint else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
private fun MenuListRow(
    icon: ImageVector,
    title: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(tint.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun FindInPageBar(
    matchInfo: Pair<Int, Int>,
    onQueryChange: (String) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    Surface(
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        shape = BrandShape.Pill,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(SearchBrandColors.CoolBrush))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        onQueryChange(it)
                    },
                    placeholder = { Text("Find in page") },
                    singleLine = true,
                    shape = BrandShape.Pill,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                if (query.isNotBlank()) {
                    Surface(shape = BrandShape.Pill, color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)) {
                        Text(
                            text = "${matchInfo.first}/${matchInfo.second}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
                SpringIconButton(onClick = onPrevious) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Previous match")
                }
                SpringIconButton(onClick = onNext) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Next match")
                }
                SpringIconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close find")
                }
            }
        }
    }
}

@Composable
fun ReaderModeOverlay(
    article: ReaderArticle,
    onClose: () -> Unit
) {
    var fontSizeSp by remember { mutableIntStateOf(18) }
    var sepiaMode by remember { mutableStateOf(false) }

    val bg = if (sepiaMode) Color(0xFFF6EFDE) else MaterialTheme.colorScheme.background
    val fg = if (sepiaMode) Color(0xFF33291A) else MaterialTheme.colorScheme.onBackground

    Surface(modifier = Modifier.fillMaxSize(), color = bg) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(SearchBrandColors.SignatureBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Reader", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = fg)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SpringIconButton(onClick = { fontSizeSp = (fontSizeSp - 2).coerceAtLeast(14) }) {
                        Text("A-", color = fg, style = MaterialTheme.typography.labelLarge)
                    }
                    SpringIconButton(onClick = { fontSizeSp = (fontSizeSp + 2).coerceAtMost(26) }) {
                        Text("A+", color = fg, style = MaterialTheme.typography.labelLarge)
                    }
                    SpringIconButton(onClick = { sepiaMode = !sepiaMode }) {
                        Text(if (sepiaMode) "Day" else "Sepia", color = fg, style = MaterialTheme.typography.labelMedium)
                    }
                    SpringIconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Exit reader", tint = fg)
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(SearchBrandColors.CoolBrush))
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    if (article.siteName.isNotBlank()) {
                        Text(
                            text = article.siteName.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(modifier = Modifier.size(width = 42.dp, height = 4.dp).clip(BrandShape.Pill).background(SearchBrandColors.SignatureBrush))
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = fg,
                        fontWeight = FontWeight.Bold
                    )
                    if (article.byline.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(article.byline, style = MaterialTheme.typography.bodyMedium, color = fg.copy(alpha = 0.7f))
                    }
                }
                items(article.paragraphs) { para ->
                    Text(
                        text = para,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.55f).sp,
                        color = fg
                    )
                }
            }
        }
    }
}

@Composable
fun SslBlockedOverlay(
    info: SslFailureInfo,
    onGoBackSafe: () -> Unit,
    onGoHome: () -> Unit
) {
    StatusScreen(
        icon = Icons.Rounded.Security,
        tint = MaterialTheme.colorScheme.error,
        title = "Connection not private",
        message = "${info.host}\n${info.reason}\n\nSearch blocks invalid certificates and never bypasses them.",
        primaryLabel = "Back to safety",
        onPrimary = onGoBackSafe,
        secondaryLabel = "Return home",
        onSecondary = onGoHome
    )
}

@Composable
fun PageErrorOverlay(
    error: PageErrorInfo,
    onRetry: () -> Unit,
    onGoHome: () -> Unit
) {
    StatusScreen(
        icon = Icons.Rounded.WifiOff,
        tint = SearchBrandColors.GoogleBlue,
        title = "Can't reach this site",
        message = "${error.description} (${error.errorCode})\n${error.url}",
        primaryLabel = "Reload",
        onPrimary = onRetry,
        secondaryLabel = "Home",
        onSecondary = onGoHome
    )
}

@Composable
private fun StatusScreen(
    icon: ImageVector,
    tint: Color,
    title: String,
    message: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String,
    onSecondary: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(42.dp))
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(26.dp))
            Button(
                onClick = onPrimary,
                shape = BrandShape.Pill,
                colors = ButtonDefaults.buttonColors(containerColor = tint)
            ) { Text(primaryLabel) }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(onClick = onSecondary, shape = BrandShape.Pill) { Text(secondaryLabel) }
        }
    }
}
