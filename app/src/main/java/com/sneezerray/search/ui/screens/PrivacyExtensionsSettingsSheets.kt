package com.sneezerray.search.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sneezerray.search.BuildConfig
import com.sneezerray.search.data.local.AllowlistDomainEntity
import com.sneezerray.search.data.local.CustomBlockRuleEntity
import com.sneezerray.search.data.local.ExtensionScriptEntity
import com.sneezerray.search.data.local.SitePermissionEntity
import com.sneezerray.search.data.model.CookiePolicy
import com.sneezerray.search.data.model.HomepageWallpaper
import com.sneezerray.search.data.model.SearchEngine
import com.sneezerray.search.data.model.TabUiState
import com.sneezerray.search.data.model.ThemeMode
import com.sneezerray.search.data.preferences.BrowserSettings
import com.sneezerray.search.data.preferences.WebDavConfig
import com.sneezerray.search.engine.UrlUtils
import com.sneezerray.search.ui.theme.SearchBrandColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class SettingsDestination {
    ROOT, APPEARANCE, SEARCH_ENGINE, PRIVACY, SITE_SETTINGS, KIDS, REMINDERS, UPDATES, ABOUT, PRIVACY_POLICY, TERMS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteShieldSheet(
    tab: TabUiState,
    settings: BrowserSettings,
    customRules: List<CustomBlockRuleEntity>,
    allowlist: List<AllowlistDomainEntity>,
    sitePermissions: List<SitePermissionEntity>,
    onDismiss: () -> Unit,
    onToggleSiteAllowlist: (String) -> Unit,
    onAddCustomRule: (String) -> Unit,
    onDeleteCustomRule: (String) -> Unit,
    onDeleteSitePermission: (String) -> Unit
) {
    val currentHost = remember(tab.url) { UrlUtils.extractHost(tab.url).removePrefix("www.") }
    val isAllowlisted = currentHost.isNotBlank() && allowlist.any { it.domain == currentHost }
    var newRuleText by remember { mutableStateOf("") }
    var confirmReset by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = BrandShape.Sheet,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SheetHeader(
                    title = "Privacy shield",
                    subtitle = "Blockers and site permissions",
                    icon = Icons.Rounded.Shield,
                    onClose = onDismiss
                )
            }

            if (!tab.isHomePage && currentHost.isNotBlank()) {
                item {
                    PremiumCard(accent = SearchBrandColors.CoolBrush) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .conditionalBrushBackground(
                                        useBrush = !isAllowlisted,
                                        brush = SearchBrandColors.SoftCoolBrush,
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = if (isAllowlisted) MaterialTheme.colorScheme.onSurfaceVariant else SearchBrandColors.GoogleGreen,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(currentHost, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (isAllowlisted) "Protection paused for this site" else "${tab.blockedCount} requests blocked here",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            androidx.compose.material3.Switch(
                                checked = !isAllowlisted,
                                onCheckedChange = { onToggleSiteAllowlist(currentHost) }
                            )
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(modifier = Modifier.weight(1f), value = "${settings.totalAdsBlocked}", label = "Ads blocked", tint = SearchBrandColors.GoogleRed)
                    StatCard(modifier = Modifier.weight(1f), value = "${settings.totalTrackersBlocked}", label = "Trackers blocked", tint = SearchBrandColors.GoogleGreen)
                }
            }

            if (tab.blockedDomains.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionHeader(title = "Blocked on this page", icon = Icons.Rounded.Block)
                        tab.blockedDomains.take(8).forEach { domain ->
                            Text(
                                text = "• $domain",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "Custom block rules", icon = Icons.Rounded.Add)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newRuleText,
                            onValueChange = { newRuleText = it },
                            placeholder = { Text("e.g. ads.example.com") },
                            singleLine = true,
                            shape = BrandShape.Tile,
                            modifier = Modifier.weight(1f)
                        )
                        SpringIconButton(
                            onClick = {
                                if (newRuleText.isNotBlank()) {
                                    onAddCustomRule(newRuleText)
                                    newRuleText = ""
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add rule")
                        }
                    }
                }
            }

            items(customRules, key = { it.pattern }) { rule ->
                RuleRow(
                    title = rule.pattern,
                    subtitle = if (rule.enabled) "Active" else "Paused",
                    onDelete = { onDeleteCustomRule(rule.pattern) }
                )
            }

            if (sitePermissions.isNotEmpty()) {
                item { SectionHeader(title = "Saved site permissions", icon = Icons.Rounded.Lock) }
                items(sitePermissions, key = { it.origin }) { perm ->
                    RuleRow(
                        title = perm.origin,
                        subtitle = "Camera: ${perm.camera} • Mic: ${perm.microphone} • Location: ${perm.location}",
                        onDelete = { confirmReset = perm.origin }
                    )
                }
            }

            item {
                Surface(
                    shape = BrandShape.Tile,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "GeckoView navigation filtering blocks third-party ad, tracker, and custom-pattern hosts. First-party inline scripts are not blocked.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    confirmReset?.let { origin ->
        BrandConfirmDialog(
            title = "Reset site permissions?",
            message = "All saved camera, microphone and location decisions for $origin will be removed.",
            confirmLabel = "Reset",
            warning = true,
            onConfirm = {
                onDeleteSitePermission(origin)
                confirmReset = null
            },
            onDismiss = { confirmReset = null }
        )
    }
}

@Composable
private fun StatCard(
    modifier: Modifier,
    value: String,
    label: String,
    tint: Color
) {
    Surface(
        modifier = modifier,
        shape = BrandShape.Tile,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = tint)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RuleRow(title: String, subtitle: String, onDelete: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SpringIconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Rounded.Delete, contentDescription = "Remove", modifier = Modifier.size(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtensionsSheet(
    extensions: List<ExtensionScriptEntity>,
    onDismiss: () -> Unit,
    onToggleExtension: (ExtensionScriptEntity) -> Unit,
    onInstallExtension: (String) -> Unit,
    onDeleteExtension: (String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(
                title = "Extensions",
                subtitle = "Local UserScripts",
                icon = Icons.Rounded.Extension,
                onClose = onDismiss
            )

            Surface(shape = BrandShape.Tile, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Search has no browser extension marketplace. Chrome Web Store extensions and chrome.* APIs are not supported. Local UserScript definitions use @match and @run-at metadata.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = BrandShape.Pill,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.bouncyClickable { showAddDialog = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Install UserScript", style = MaterialTheme.typography.labelMedium)
                }
            }

            LazyColumn(
                modifier = Modifier.heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(extensions, key = { it.id }) { ext ->
                    PremiumCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .conditionalBrushBackground(
                                        useBrush = ext.enabled,
                                        brush = SearchBrandColors.SoftCoolBrush,
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Extension,
                                    contentDescription = null,
                                    tint = if (ext.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${ext.name} v${ext.version}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(ext.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "Match: ${ext.matchPatterns} • ${ext.runAt}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!ext.isBuiltIn) {
                                SpringIconButton(onClick = { onDeleteExtension(ext.id) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete script", modifier = Modifier.size(18.dp))
                                }
                            }
                            androidx.compose.material3.Switch(
                                checked = ext.enabled,
                                onCheckedChange = { onToggleExtension(ext) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var source by remember {
            mutableStateOf(
                "// ==UserScript==\n// @name Custom Helper\n// @version 1.0\n// @description Custom page enhancement\n// @match <all_urls>\n// @run-at document-end\n// ==/UserScript==\nconsole.log('Search UserScript active');"
            )
        }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Install UserScript", fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = source,
                    onValueChange = { source = it },
                    modifier = Modifier.fillMaxWidth().height(180.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = { onInstallExtension(source); showAddDialog = false }, enabled = source.isNotBlank()) {
                    Text("Install")
                }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: BrowserSettings,
    sitePermissions: List<SitePermissionEntity>,
    kidsAllowlist: Set<String>,
    onKidsModeToggle: (Boolean) -> Unit,
    onOpenKidsAllowlist: () -> Unit,
    onDailyReminderToggle: (Boolean) -> Unit,
    onWeatherToggle: (Boolean) -> Unit,
    onWeatherUnitChange: (Boolean) -> Unit,
    onLocalPersonalizationToggle: (Boolean) -> Unit,
    onAdaptiveProgressToggle: (Boolean) -> Unit,
    onOpenLegalDocument: (LegalDocument) -> Unit,
    onOpenFeedback: () -> Unit,
    onOfferDefaultBrowser: () -> Unit,
    onDismiss: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onSearchEngineChange: (SearchEngine) -> Unit,
    onDiscoverToggle: (Boolean) -> Unit,
    onSuggestionsToggle: (Boolean) -> Unit,
    onAdBlockingToggle: (Boolean) -> Unit,
    onTrackerBlockingToggle: (Boolean) -> Unit,
    onHttpsFirstToggle: (Boolean) -> Unit,
    onJavascriptToggle: (Boolean) -> Unit,
    onCookiePolicyChange: (CookiePolicy) -> Unit,
    onDeleteSitePermission: (String) -> Unit,
    onOpenWallpaper: () -> Unit,
    onOpenSync: () -> Unit,
    onOpenClearData: () -> Unit,
    updateCheckBusy: Boolean,
    onCheckForUpdates: () -> Unit
) {
    var destination by remember { mutableStateOf(SettingsDestination.ROOT) }
    var searchQuery by remember { mutableStateOf("") }

    BackHandler(enabled = destination != SettingsDestination.ROOT) {
        destination = SettingsDestination.ROOT
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = BrandShape.Sheet,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        when (destination) {
            SettingsDestination.ROOT -> {
                val categories = listOf(
                    SettingsCategory("Appearance", "Theme, wallpaper & home feed", Icons.Rounded.Palette, SearchBrandColors.GoogleBlue) {
                        destination = SettingsDestination.APPEARANCE
                    },
                    SettingsCategory("Search engine", "Choose where your queries go", Icons.Rounded.Search, SearchBrandColors.GoogleRed) {
                        destination = SettingsDestination.SEARCH_ENGINE
                    },
                    SettingsCategory("Privacy & security", "Blocking, HTTPS and JavaScript", Icons.Rounded.Security, SearchBrandColors.GoogleGreen) {
                        destination = SettingsDestination.PRIVACY
                    },
                    SettingsCategory("Site settings", "Permissions and stored decisions", Icons.Rounded.Lock, SearchBrandColors.ExtensionPurple) {
                        destination = SettingsDestination.SITE_SETTINGS
                    },
                    SettingsCategory("Kids Mode", "Ages 9–12 · parent-approved sites", Icons.Rounded.FamilyRestroom, SearchBrandColors.GoogleGreen) {
                        destination = SettingsDestination.KIDS
                    },
                    SettingsCategory("Reminders & weather", "Optional daily nudge and local weather", Icons.Rounded.Notifications, SearchBrandColors.GoogleYellow) {
                        destination = SettingsDestination.REMINDERS
                    },
                    SettingsCategory("Sync & backup", "Encrypted local and WebDAV backup", Icons.Rounded.CloudSync, SearchBrandColors.GoogleBlue) {
                        onOpenSync()
                    },
                    SettingsCategory("Software update", "Check GitHub for a newer release", Icons.Rounded.SystemUpdate, SearchBrandColors.GoogleGreen) {
                        destination = SettingsDestination.UPDATES
                    },
                    SettingsCategory("About & legal", "Developer, privacy policy and terms", Icons.Rounded.Info, SearchBrandColors.GoogleYellow) {
                        destination = SettingsDestination.ABOUT
                    }
                )
                val filtered = categories.filter {
                    searchQuery.isBlank() || it.title.contains(searchQuery, true) || it.subtitle.contains(searchQuery, true)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp)
                        .padding(bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SheetHeader(
                        title = "Settings",
                        subtitle = "Make Search feel like yours",
                        icon = Icons.Rounded.Settings,
                        onClose = onDismiss
                    )
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search settings") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = BrandShape.Tile,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (filtered.isEmpty()) {
                        EmptyState(
                            icon = Icons.Rounded.Search,
                            title = "No settings found",
                            message = "Try searching for theme, privacy, sync or permissions."
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 480.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filtered) { category ->
                                SettingsCategoryCard(category)
                            }
                        }
                    }
                    Text(
                        text = "Developed by Sneezer Ray",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }

            SettingsDestination.APPEARANCE -> SettingsSubPage(
                title = "Appearance",
                subtitle = "Theme and home screen",
                icon = Icons.Rounded.Palette,
                onBack = { destination = SettingsDestination.ROOT }
            ) {
                SectionHeader(title = "Colour theme", icon = Icons.Rounded.Palette)
                ThemeMode.entries.forEach { mode ->
                    ChoiceRow(title = mode.label, selected = settings.themeMode == mode) { onThemeChange(mode) }
                }
                Spacer(modifier = Modifier.height(8.dp))
                SectionHeader(title = "Homepage", icon = Icons.Rounded.Palette)
                SettingSwitchRow(
                    icon = Icons.Rounded.Search,
                    title = "Discover feed",
                    subtitle = "Show curated news on the new tab page",
                    checked = settings.showDiscoverFeed,
                    onCheckedChange = onDiscoverToggle
                )
                SettingSwitchRow(
                    icon = Icons.Rounded.Extension,
                    title = "Search suggestions",
                    subtitle = "Suggest pages and searches from your history",
                    checked = settings.showSearchSuggestions,
                    onCheckedChange = onSuggestionsToggle
                )
                SettingSwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Local personalization",
                    subtitle = "Rank Discover headlines using your on-device history only",
                    checked = settings.localPersonalizationEnabled,
                    onCheckedChange = onLocalPersonalizationToggle
                )
                SettingSwitchRow(
                    icon = Icons.Rounded.ColorLens,
                    title = "Adaptive loading colour",
                    subtitle = "Tint the loading bar from each site's theme colour",
                    checked = settings.adaptiveProgressColorEnabled,
                    onCheckedChange = onAdaptiveProgressToggle
                )
                Surface(
                    shape = BrandShape.Tile,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bouncyClickable(onClick = onOpenWallpaper)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Homepage wallpaper", style = MaterialTheme.typography.bodyLarge)
                            Text(settings.wallpaper.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            SettingsDestination.SEARCH_ENGINE -> SettingsSubPage(
                title = "Search engine",
                subtitle = "Default engine for the address bar",
                icon = Icons.Rounded.Search,
                onBack = { destination = SettingsDestination.ROOT }
            ) {
                SectionHeader(title = "Choose your engine", icon = Icons.Rounded.Language)
                SearchEngine.entries.forEach { engine ->
                    ChoiceRow(
                        title = engine.label,
                        subtitle = engine.homeUrl.removePrefix("https://").removePrefix("www."),
                        selected = settings.searchEngine == engine
                    ) { onSearchEngineChange(engine) }
                }
                Spacer(modifier = Modifier.height(10.dp))
                InfoNote("Changing the default engine affects new searches. Existing tabs and bookmarks are unchanged.")
            }

            SettingsDestination.PRIVACY -> SettingsSubPage(
                title = "Privacy & security",
                subtitle = "Protection while you browse",
                icon = Icons.Rounded.Security,
                onBack = { destination = SettingsDestination.ROOT }
            ) {
                SectionHeader(title = "Blocking", icon = Icons.Rounded.Shield)
                SettingSwitchRow(Icons.Rounded.Block, "Ad blocking", "Block known advertising hosts", settings.adBlockingEnabled, onAdBlockingToggle)
                SettingSwitchRow(Icons.Rounded.Security, "Tracker blocking", "Block analytics and cross-site trackers", settings.trackerBlockingEnabled, onTrackerBlockingToggle)
                Spacer(modifier = Modifier.height(8.dp))
                SectionHeader(title = "Connection", icon = Icons.Rounded.Lock)
                SettingSwitchRow(Icons.Rounded.Lock, "HTTPS-First", "Upgrade navigation to HTTPS when possible", settings.httpsFirstEnabled, onHttpsFirstToggle)
                SettingSwitchRow(Icons.Rounded.Extension, "JavaScript", "Allow pages to run scripts", settings.javascriptEnabled, onJavascriptToggle)
                Spacer(modifier = Modifier.height(8.dp))
                SectionHeader(title = "Cookies", icon = Icons.Rounded.Policy)
                CookiePolicy.entries.forEach { policy ->
                    ChoiceRow(
                        title = policy.label,
                        subtitle = policy.description,
                        selected = settings.cookiePolicy == policy
                    ) { onCookiePolicyChange(policy) }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = BrandShape.Tile,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bouncyClickable(onClick = onOpenClearData)
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(14.dp))
                        Text("Clear browsing data", style = MaterialTheme.typography.bodyLarge)
                    }
                }
                InfoNote("Invalid HTTPS certificates are always blocked. There is no certificate-bypass option.")
            }

            SettingsDestination.SITE_SETTINGS -> SettingsSubPage(
                title = "Site settings",
                subtitle = "Permissions stored on this device",
                icon = Icons.Rounded.Lock,
                onBack = { destination = SettingsDestination.ROOT }
            ) {
                SectionHeader(title = "Saved permissions", icon = Icons.Rounded.Lock)
                if (sitePermissions.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.Lock,
                        title = "No saved decisions",
                        message = "When a site asks for camera, microphone or location, your choice can be remembered here."
                    )
                } else {
                    sitePermissions.forEach { perm ->
                        PremiumCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(perm.origin, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        PermissionFlag(Icons.Rounded.CameraAlt, "Cam", perm.camera)
                                        PermissionFlag(Icons.Rounded.Mic, "Mic", perm.microphone)
                                        PermissionFlag(Icons.Rounded.LocationOn, "Loc", perm.location)
                                    }
                                }
                                SpringIconButton(onClick = { onDeleteSitePermission(perm.origin) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Reset permissions", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                InfoNote("Permissions are requested by GeckoView only when a page asks. You can reset them at any time.")
            }

            SettingsDestination.KIDS -> SettingsSubPage(
                title = "Kids Mode",
                subtitle = "Allowlist-only browsing for ages 9–12",
                icon = Icons.Rounded.FamilyRestroom,
                onBack = { destination = SettingsDestination.ROOT }
            ) {
                SettingSwitchRow(
                    icon = Icons.Rounded.FamilyRestroom,
                    title = "Kids Mode",
                    subtitle = if (settings.kidsModeEnabled) "On · only approved HTTPS sites" else "Off",
                    checked = settings.kidsModeEnabled,
                    onCheckedChange = onKidsModeToggle
                )
                SettingsLinkRow(
                    icon = Icons.Rounded.Lock,
                    title = "Manage approved sites",
                    subtitle = "${kidsAllowlist.size} parent-approved domains · biometric / device lock required",
                    onClick = onOpenKidsAllowlist
                )
                InfoNote(
                    "Parent authentication (biometrics or Android device credential) is required to change Kids Mode. " +
                        "Private tabs, downloads, unrestricted Discover and external app links are disabled. " +
                        "Filtering is best-effort and does not replace parental supervision."
                )
            }

            SettingsDestination.REMINDERS -> SettingsSubPage(
                title = "Reminders & weather",
                subtitle = "Optional, local and controllable",
                icon = Icons.Rounded.Notifications,
                onBack = { destination = SettingsDestination.ROOT }
            ) {
                SectionHeader(title = "Daily reminder", icon = Icons.Rounded.Notifications)
                SettingSwitchRow(
                    icon = Icons.Rounded.Alarm,
                    title = "Once-a-day reminder",
                    subtitle = "Opt-in around 6 PM, at most once per day",
                    checked = settings.dailyReminderEnabled,
                    onCheckedChange = onDailyReminderToggle
                )
                Spacer(modifier = Modifier.height(8.dp))
                SectionHeader(title = "Weather", icon = Icons.Rounded.WbSunny)
                SettingSwitchRow(
                    icon = Icons.Rounded.WbSunny,
                    title = "Weather card & widget",
                    subtitle = "Uses approximate location (~11 km) from Open-Meteo after you enable it",
                    checked = settings.weatherEnabled,
                    onCheckedChange = onWeatherToggle
                )
                if (settings.weatherEnabled) {
                    SettingSwitchRow(
                        icon = Icons.Rounded.Thermostat,
                        title = "Show Celsius",
                        subtitle = if (settings.weatherUseCelsius) "°C" else "°F",
                        checked = settings.weatherUseCelsius,
                        onCheckedChange = onWeatherUnitChange
                    )
                }
                InfoNote("Notifications and location permissions are requested only when you turn these features on, never at launch. You can disable sound per channel in Android system settings.")
            }

            SettingsDestination.UPDATES -> SettingsSubPage(
                title = "Software update",
                subtitle = "GitHub releases",
                icon = Icons.Rounded.SystemUpdate,
                onBack = { destination = SettingsDestination.ROOT }
            ) {
                Surface(
                    shape = BrandShape.Tile,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Installed version", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "Version ${BuildConfig.VERSION_NAME}  •  Build ${BuildConfig.VERSION_CODE}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                SettingsLinkRow(
                    icon = Icons.Rounded.SystemUpdate,
                    title = "Check for updates",
                    subtitle = if (updateCheckBusy) "Checking GitHub…" else "Check GitHub for a newer version",
                    onClick = { if (!updateCheckBusy) onCheckForUpdates() }
                )
                InfoNote("Updates download directly from the Search GitHub release. Every APK is verified with SHA-256 and your installed signing certificate before Android asks you to install it.")
            }

            SettingsDestination.ABOUT -> SettingsSubPage(
                title = "About",
                subtitle = "Search Browser",
                icon = Icons.Rounded.Info,
                onBack = { destination = SettingsDestination.ROOT }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BrandMark(size = 68.dp, rounded = 20.dp, showGlow = true)
                    Spacer(modifier = Modifier.height(4.dp))
                    GradientText("Search Browser", style = MaterialTheme.typography.titleLarge)
                    Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Developed by Sneezer Ray", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "© 2026 Sneezer Ray. All rights reserved.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                SettingsLinkRow(
                    icon = Icons.Rounded.SystemUpdate,
                    title = "Software update",
                    subtitle = "Check GitHub for the latest version"
                ) { destination = SettingsDestination.UPDATES }
                SettingsLinkRow(
                    icon = Icons.Rounded.Policy,
                    title = "Privacy Policy",
                    subtitle = "How your data stays on your device"
                ) { destination = SettingsDestination.PRIVACY_POLICY }
                SettingsLinkRow(
                    icon = Icons.Rounded.Description,
                    title = "Terms of Service",
                    subtitle = "Guidelines for using this browser"
                ) { destination = SettingsDestination.TERMS }
                LegalDocuments.ALL.drop(3).forEach { document ->
                    SettingsLinkRow(
                        icon = Icons.Rounded.Description,
                        title = document.title,
                        subtitle = "Read the full bundled document"
                    ) { onOpenLegalDocument(document) }
                }
                SettingsLinkRow(
                    icon = Icons.Rounded.Feedback,
                    title = "Send feedback",
                    subtitle = "Open the public issue tracker"
                ) { onOpenFeedback() }
                SettingsLinkRow(
                    icon = Icons.Rounded.Language,
                    title = "Set as default browser",
                    subtitle = "Open Android's default browser settings"
                ) { onOfferDefaultBrowser() }
                InfoNote(
                    "Legal version ${com.sneezerray.search.data.preferences.LEGAL_DOCUMENT_VERSION} accepted" +
                        (if (settings.legalAcceptedAt > 0L) " · ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(settings.legalAcceptedAt))}" else "") +
                        ". Built with Mozilla GeckoView. No analytics, no account, no hidden telemetry."
                )
            }

            SettingsDestination.PRIVACY_POLICY -> LegalSubPage(
                title = "Privacy Policy",
                onBack = { destination = SettingsDestination.ABOUT },
                sections = bundledLegalSections("privacy_policy.html")
            )

            SettingsDestination.TERMS -> LegalSubPage(
                title = "Terms of Service",
                onBack = { destination = SettingsDestination.ABOUT },
                sections = bundledLegalSections("terms_of_service.html")
            )
        }
    }
}

private data class SettingsCategory(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

@Composable
private fun SettingsCategoryCard(category: SettingsCategory) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable(onClick = category.onClick),
        shape = BrandShape.Tile,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(category.tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(category.icon, contentDescription = null, tint = category.tint, modifier = Modifier.size(21.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(category.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    category.subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSubPage(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    BackHandler(enabled = true, onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp)
            .padding(bottom = 22.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SheetHeader(title = title, subtitle = subtitle, icon = icon, onBack = onBack, onClose = null)
        Box(modifier = Modifier.fillMaxWidth().height(3.dp).clip(BrandShape.Pill).background(SearchBrandColors.SignatureBrush))
        EnterAnimation { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { content() } }
    }
}

@Composable
private fun PermissionFlag(icon: ImageVector, label: String, status: String) {
    val readable = runCatching {
        com.sneezerray.search.data.model.PermissionStatus.valueOf(status)
    }.getOrDefault(com.sneezerray.search.data.model.PermissionStatus.ASK).label
    val allowed = status.equals(com.sneezerray.search.data.model.PermissionStatus.ALLOW.name, ignoreCase = true)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = "$label: $readable",
            style = MaterialTheme.typography.labelSmall,
            color = if (allowed) SearchBrandColors.GoogleGreen else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().bouncyClickable(onClick = onClick),
        shape = BrandShape.Tile,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun InfoNote(text: String) {
    Surface(shape = BrandShape.Tile, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private data class LegalSection(val title: String, val body: String)

@Composable
private fun bundledLegalSections(assetName: String): List<LegalSection> {
    val context = androidx.compose.ui.platform.LocalContext.current
    return remember(assetName) {
        LegalDocuments.readSections(context, assetName).map { (title, body) ->
            LegalSection(title, body)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LegalSubPage(
    title: String,
    onBack: () -> Unit,
    sections: List<LegalSection>
) {
    BackHandler(enabled = true, onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp)
            .padding(bottom = 22.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SheetHeader(title = title, subtitle = "Search Browser", icon = Icons.Rounded.Description, onBack = onBack)
        Box(modifier = Modifier.fillMaxWidth().height(3.dp).clip(BrandShape.Pill).background(SearchBrandColors.CoolBrush))
        sections.forEach { section ->
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(section.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(section.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            text = "© 2026 Sneezer Ray. All rights reserved.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WallpaperSheet(
    currentWallpaper: HomepageWallpaper,
    onDismiss: () -> Unit,
    onSelectWallpaper: (HomepageWallpaper) -> Unit,
    onPickCustomPhoto: () -> Unit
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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SheetHeader(
                title = "Homepage wallpaper",
                subtitle = "Choose a calm backdrop",
                icon = Icons.Rounded.Palette,
                onClose = onDismiss
            )
            HomepageWallpaper.entries.filter { it != HomepageWallpaper.CUSTOM_IMAGE }.forEach { wp ->
                ChoiceRow(
                    title = wp.label,
                    selected = currentWallpaper == wp
                ) { onSelectWallpaper(wp) }
            }
            GradientActionButton(
                text = "Choose custom photo",
                icon = Icons.Rounded.PhotoLibrary,
                modifier = Modifier.fillMaxWidth(),
                onClick = onPickCustomPhoto
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncSheet(
    config: WebDavConfig,
    lastSyncTimestamp: Long,
    syncBusy: Boolean,
    onDismiss: () -> Unit,
    onSaveWebDav: (WebDavConfig) -> Unit,
    onClearWebDav: () -> Unit,
    onTestWebDav: () -> Unit,
    onPushWebDav: () -> Unit,
    onPullWebDav: () -> Unit,
    onExportEncryptedFile: (passphrase: String) -> Unit,
    onImportEncryptedFile: (passphrase: String) -> Unit
) {
    var serverUrl by remember(config) { mutableStateOf(config.serverUrl) }
    var username by remember(config) { mutableStateOf(config.username) }
    var password by remember(config) { mutableStateOf(config.password) }
    var passphrase by remember(config) { mutableStateOf(config.syncPassphrase) }
    var localPassphrase by remember { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }

    val dateStr = remember(lastSyncTimestamp) {
        if (lastSyncTimestamp <= 0L) "Never"
        else SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault()).format(Date(lastSyncTimestamp))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = BrandShape.Sheet,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SheetHeader(
                    title = "Sync & backup",
                    subtitle = "Last sync: $dateStr",
                    icon = Icons.Rounded.CloudSync,
                    onClose = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                if (syncBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                }
            }
            InfoNote("Search works offline without an account. Backups are encrypted locally with AES-256-GCM before export or upload.")

            PremiumCard(accent = SearchBrandColors.CoolBrush) {
                SectionHeader(title = "Local encrypted backup", icon = Icons.Rounded.Lock)
                OutlinedTextField(
                    value = localPassphrase,
                    onValueChange = { localPassphrase = it },
                    label = { Text("Passphrase (min 6 characters)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = BrandShape.Tile,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GradientActionButton(
                        text = "Export",
                        onClick = { onExportEncryptedFile(localPassphrase) },
                        modifier = Modifier.weight(1f),
                        enabled = !syncBusy && localPassphrase.length >= 6
                    )
                    OutlinedButton(
                        onClick = { onImportEncryptedFile(localPassphrase) },
                        enabled = !syncBusy && localPassphrase.length >= 6,
                        shape = BrandShape.Pill,
                        modifier = Modifier.weight(1f)
                    ) { Text("Import") }
                }
            }

            PremiumCard(accent = SearchBrandColors.SignatureBrush) {
                SectionHeader(title = "HTTPS WebDAV sync", icon = Icons.Rounded.CloudSync)
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    label = { Text("WebDAV folder URL") },
                    placeholder = { Text("https://cloud.example.com/dav/Search") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    shape = BrandShape.Tile,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username") },
                    singleLine = true,
                    shape = BrandShape.Tile,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("App password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = BrandShape.Tile,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("Encryption passphrase") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = BrandShape.Tile,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSaveWebDav(WebDavConfig(serverUrl, username, password, passphrase)) },
                        enabled = !syncBusy && serverUrl.startsWith("https://") && passphrase.length >= 6,
                        shape = BrandShape.Pill,
                        modifier = Modifier.weight(1f)
                    ) { Text("Save") }
                    OutlinedButton(
                        onClick = onTestWebDav,
                        enabled = !syncBusy && config.isConfigured,
                        shape = BrandShape.Pill,
                        modifier = Modifier.weight(1f)
                    ) { Text("Test") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GradientActionButton(
                        text = "Upload",
                        enabled = !syncBusy && config.isConfigured,
                        modifier = Modifier.weight(1f),
                        onClick = onPushWebDav
                    )
                    OutlinedButton(
                        onClick = onPullWebDav,
                        enabled = !syncBusy && config.isConfigured,
                        shape = BrandShape.Pill,
                        modifier = Modifier.weight(1f)
                    ) { Text("Restore") }
                }
                if (config.isConfigured) {
                    TextButton(onClick = { confirmClear = true }) {
                        Text("Remove stored credentials", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (confirmClear) {
        BrandConfirmDialog(
            title = "Remove credentials?",
            message = "Stored WebDAV server details and passphrase will be deleted from this device.",
            confirmLabel = "Remove",
            warning = true,
            onConfirm = {
                onClearWebDav()
                confirmClear = false
            },
            onDismiss = { confirmClear = false }
        )
    }
}

@Composable
fun ClearDataDialog(
    onDismiss: () -> Unit,
    onConfirm: (history: Boolean, searchHistory: Boolean, cookies: Boolean, cache: Boolean, permissions: Boolean) -> Unit
) {
    var history by remember { mutableStateOf(true) }
    var searchHistory by remember { mutableStateOf(true) }
    var cookies by remember { mutableStateOf(true) }
    var cache by remember { mutableStateOf(true) }
    var permissions by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf(false) }

    if (confirming) {
        BrandConfirmDialog(
            title = "Clear selected data?",
            message = "This cannot be undone. Bookmarks and saved tabs are not affected.",
            confirmLabel = "Clear",
            warning = true,
            onConfirm = {
                onConfirm(history, searchHistory, cookies, cache, permissions)
                confirming = false
            },
            onDismiss = { confirming = false }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
            }
        },
        title = { Text("Clear browsing data", fontWeight = FontWeight.SemiBold) },
        text = {
            Column {
                ClearCheckRow("Browsing history", history) { history = it }
                ClearCheckRow("Search history", searchHistory) { searchHistory = it }
                ClearCheckRow("Cookies & site storage", cookies) { cookies = it }
                ClearCheckRow("Cached images & files", cache) { cache = it }
                ClearCheckRow("Site permissions", permissions) { permissions = it }
            }
        },
        confirmButton = { TextButton(onClick = { confirming = true }) { Text("Clear") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ClearCheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}
