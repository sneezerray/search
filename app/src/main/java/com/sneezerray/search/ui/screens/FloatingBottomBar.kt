package com.sneezerray.search.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sneezerray.search.data.model.SuggestionItem
import com.sneezerray.search.data.model.TabUiState
import com.sneezerray.search.engine.UrlUtils
import com.sneezerray.search.ui.theme.SearchBrandColors

@Composable
fun FloatingBottomAddressBar(
    tab: TabUiState,
    tabCount: Int,
    expanded: Boolean,
    suggestions: List<SuggestionItem>,
    voiceSearchAvailable: Boolean,
    onExpandChange: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onHome: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenShield: () -> Unit,
    onShare: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onVoiceSearch: () -> Unit,
    onCopiedMessage: (String) -> Unit,
    progressBrush: Brush? = null
) {
    val clipboardManager = LocalClipboardManager.current
    val focusRequester = remember { FocusRequester() }
    var textState by remember { mutableStateOf(TextFieldValue(tab.url)) }

    LaunchedEffect(expanded, tab.id) {
        if (expanded) {
            val initial = if (tab.isHomePage) "" else tab.url
            textState = TextFieldValue(initial, TextRange(0, initial.length))
            onQueryChange(initial)
            runCatching { focusRequester.requestFocus() }
        }
    }

    val focusBrush = remember {
        Brush.linearGradient(
            listOf(
                SearchBrandColors.GoogleBlue.copy(alpha = 0.85f),
                SearchBrandColors.GoogleRed.copy(alpha = 0.65f),
                SearchBrandColors.GoogleGreen.copy(alpha = 0.85f)
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimatedVisibility(
            visible = expanded && suggestions.isNotEmpty(),
            enter = fadeIn() + slideInVertically { it / 2 } + expandVertically(),
            exit = fadeOut() + slideOutVertically { it / 3 } + shrinkVertically()
        ) {
            Surface(
                shape = RoundedCornerShape(30.dp),
                tonalElevation = 4.dp,
                shadowElevation = 10.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 264.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(30.dp))
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(SearchBrandColors.CoolBrush)
                    )
                    LazyColumn {
                        items(suggestions) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSubmitQuery(item.urlOrQuery) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (item.isSearchQuery) SearchBrandColors.SoftSignatureBrush
                                            else SearchBrandColors.SoftCoolBrush
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (item.isSearchQuery) Icons.Rounded.Search else Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.97f), RoundedCornerShape(34.dp))
                .liquidGlass(RoundedCornerShape(34.dp), elevation = 0.dp)
                .border(
                    width = if (expanded) 1.5.dp else 0.dp,
                    brush = if (expanded) focusBrush else SolidColor(Color.Transparent),
                    shape = RoundedCornerShape(34.dp)
                )
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (tab.isLoading && tab.progress in 1..99) {
                    GradientProgressIndicator(
                        progress = tab.progress,
                        brush = progressBrush ?: SearchBrandColors.SignatureBrush
                    )
                }

                AnimatedVisibility(
                    visible = expanded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SpringIconButton(onClick = { onExpandChange(false) }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close address editor")
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(BrandShape.Pill)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            BasicTextField(
                                value = textState,
                                onValueChange = {
                                    textState = it
                                    onQueryChange(it.text)
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(SearchBrandColors.GoogleBlue),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Go
                                ),
                                keyboardActions = KeyboardActions(
                                    onGo = { onSubmitQuery(textState.text) }
                                ),
                                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                                decorationBox = { inner ->
                                    if (textState.text.isEmpty()) {
                                        Text(
                                            text = "Search or type URL",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    inner()
                                }
                            )
                        }
                        if (textState.text.isNotEmpty()) {
                            SpringIconButton(
                                onClick = {
                                    textState = TextFieldValue("")
                                    onQueryChange("")
                                }
                            ) { Icon(Icons.Rounded.Close, contentDescription = "Clear text") }
                        } else if (voiceSearchAvailable) {
                            SpringIconButton(onClick = onVoiceSearch) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = "Voice search",
                                    tint = SearchBrandColors.GoogleRed
                                )
                            }
                        }
                        SpringIconButton(
                            onClick = {
                                val clip = clipboardManager.getText()?.text.orEmpty()
                                if (clip.isNotBlank()) {
                                    textState = TextFieldValue(clip, TextRange(clip.length))
                                    onQueryChange(clip)
                                }
                            }
                        ) { Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste") }
                        if (!tab.isHomePage && tab.url.isNotBlank()) {
                            SpringIconButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(tab.url))
                                    onCopiedMessage("URL copied")
                                }
                            ) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy URL") }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !expanded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 8.dp, end = 8.dp, top = 9.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SpringIconButton(onClick = onOpenMenu, modifier = Modifier.size(40.dp)) {
                                Text(
                                    "AA",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.semantics { contentDescription = "Page menu" }
                                )
                            }
                            SpringIconButton(onClick = onOpenShield, modifier = Modifier.size(38.dp)) {
                                when {
                                    tab.isIncognito -> Icon(
                                        Icons.Rounded.VisibilityOff,
                                        contentDescription = "Private protection",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    tab.sslFailure != null -> Icon(
                                        Icons.Rounded.Warning,
                                        contentDescription = "Certificate warning",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    !tab.isHomePage && tab.url.startsWith("https://") -> Icon(
                                        Icons.Rounded.Lock,
                                        contentDescription = "Secure HTTPS",
                                        tint = SearchBrandColors.GoogleGreen,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    else -> Icon(
                                        Icons.Rounded.Shield,
                                        contentDescription = "Privacy shield",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(BrandShape.Pill)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
                                    .clickable { onExpandChange(true) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (tab.isHomePage) "Search or enter website" else UrlUtils.extractDisplayDomain(tab.url),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (tab.isHomePage) FontWeight.Normal else FontWeight.Medium,
                                        color = if (tab.isHomePage) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (tab.blockedCount > 0) {
                                        Surface(
                                            shape = BrandShape.Pill,
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f)
                                        ) {
                                            Text(
                                                text = "${tab.blockedCount} blocked",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (tab.isHomePage && voiceSearchAvailable) {
                                SpringIconButton(onClick = onVoiceSearch, modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.Rounded.Mic, contentDescription = "Voice search", modifier = Modifier.size(20.dp))
                                }
                            }
                            if (!tab.isHomePage) {
                                SpringIconButton(onClick = onReloadOrStop, modifier = Modifier.size(38.dp)) {
                                    Icon(
                                        imageVector = if (tab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                        contentDescription = if (tab.isLoading) "Stop loading" else "Reload",
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NavAction(
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                label = "Back",
                                enabled = !tab.isHomePage,
                                selected = false,
                                onClick = onBack
                            )
                            NavAction(
                                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                                label = "Forward",
                                enabled = tab.canGoForward,
                                selected = false,
                                onClick = onForward
                            )
                            NavAction(
                                icon = Icons.Rounded.Home,
                                label = "Home",
                                enabled = true,
                                selected = tab.isHomePage,
                                onClick = onHome
                            )
                            NavAction(
                                icon = Icons.Rounded.IosShare,
                                label = "Share",
                                enabled = !tab.isHomePage,
                                selected = false,
                                onClick = onShare
                            )
                            NavAction(
                                icon = Icons.Rounded.MenuBook,
                                label = "Bookmarks",
                                enabled = true,
                                selected = false,
                                onClick = onOpenBookmarks
                            )
                            NavAction(
                                icon = Icons.Rounded.FilterNone,
                                label = "Tabs",
                                enabled = true,
                                selected = false,
                                badge = if (tabCount > 99) "99+" else tabCount.toString(),
                                onClick = onOpenTabs
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    selected: Boolean,
    badge: String? = null,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.bouncyClickable(enabled = enabled, onClick = onClick)
    ) {
        Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = when {
                    !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    selected -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.size(21.dp)
            )
            if (badge != null) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(22.dp).align(Alignment.BottomEnd)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        AnimatedNavIndicator(selected = selected, modifier = Modifier.width(22.dp))
    }
}
