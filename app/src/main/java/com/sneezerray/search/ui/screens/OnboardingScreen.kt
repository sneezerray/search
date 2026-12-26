package com.sneezerray.search.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sneezerray.search.data.model.SearchEngine
import com.sneezerray.search.data.preferences.BrowserSettings
import com.sneezerray.search.ui.theme.SearchBrandColors

private data class OnboardingPage(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val accent: androidx.compose.ui.graphics.Brush,
    val features: List<String>
)

private val onboardingPages = listOf(
    OnboardingPage(
        title = "A calmer way to browse",
        description = "A fast address bar, beautiful new tab page and thoughtful details that keep the web close.",
        icon = Icons.Rounded.Search,
        accent = SearchBrandColors.SignatureBrush,
        features = listOf("Search or type a URL", "Live suggestions", "Custom wallpapers")
    ),
    OnboardingPage(
        title = "Privacy stays in your hands",
        description = "Built-in blockers, HTTPS-first navigation, incognito tabs and clear site permissions.",
        icon = Icons.Rounded.Shield,
        accent = SearchBrandColors.CoolBrush,
        features = listOf("Ad & tracker blocking", "Invalid certificates blocked", "Reset saved decisions")
    ),
    OnboardingPage(
        title = "Local-first by design",
        description = "Bookmarks, history and tabs stay on your device. Encrypted export and WebDAV backup are entirely optional.",
        icon = Icons.Rounded.CloudSync,
        accent = SearchBrandColors.WarmBrush,
        features = listOf("No account or telemetry", "Optional encrypted exports", "Developed by Sneezer Ray")
    )
)

@Composable
fun OnboardingScreen(
    settings: BrowserSettings,
    onAcceptLegal: (Boolean, Boolean, Boolean) -> Unit,
    onEngineSelected: (SearchEngine) -> Unit,
    onOfferDefaultBrowser: () -> Unit,
    onFinish: () -> Unit
) {
    val legalAccepted = settings.termsAccepted && settings.privacyAccepted &&
        settings.legalAcceptedVersion == com.sneezerray.search.data.preferences.LEGAL_DOCUMENT_VERSION
    if (!legalAccepted) {
        BackHandler(enabled = false) {}
        LegalAcceptanceScreen(acceptedVersion = settings.legalAcceptedVersion, onAccept = onAcceptLegal)
        return
    }

    var pageIndex by remember { mutableIntStateOf(0) }
    val page = onboardingPages[pageIndex]
    val isLast = pageIndex == onboardingPages.lastIndex

    BackHandler { onFinish() }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onFinish) { Text("Skip") }
            }

            Crossfade(targetState = pageIndex, label = "onboarding_page") { index ->
                val current = onboardingPages[index]
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    BrandMark(size = 88.dp, rounded = 26.dp, showGlow = false)
                    Text(
                        text = current.title,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2
                    )
                    Text(
                        text = current.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shadowElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            current.features.forEachIndexed { featureIndex, feature ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(current.accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        androidx.compose.material3.Icon(
                                            imageVector = when (featureIndex) { 0 -> Icons.Rounded.Shield; 1 -> Icons.Rounded.Lock; else -> Icons.Rounded.Person },
                                            contentDescription = null,
                                            tint = androidx.compose.ui.graphics.Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(feature, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            if (isLast) {
                Text(
                    text = "Choose your search engine",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                SearchEngine.entries.forEach { engine ->
                    Surface(
                        shape = BrandShape.Tile,
                        color = if (settings.searchEngine == engine) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClickable { onEngineSelected(engine) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(engine.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            if (settings.searchEngine == engine) {
                                androidx.compose.material3.Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                TextButton(onClick = onOfferDefaultBrowser) {
                    Text("Set Search as default browser (optional)")
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                onboardingPages.forEachIndexed { index, _ ->
                    Box(
                        modifier = Modifier
                            .size(if (index == pageIndex) 24.dp else 8.dp, 8.dp)
                            .clip(CircleShape)
                            .conditionalBrushBackground(
                                useBrush = index == pageIndex,
                                brush = SearchBrandColors.SignatureBrush,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                    )
                    if (index != onboardingPages.lastIndex) {
                        Spacer(modifier = Modifier.width(7.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isLast) {
                    TextButton(onClick = { pageIndex++ }) { Text("Next") }
                }
                androidx.compose.material3.Button(
                    onClick = { if (isLast) onFinish() else pageIndex++ },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(if (isLast) "Get started" else "Continue", fontWeight = FontWeight.SemiBold)
                }
            }
            Text(
                text = "© 2026 Sneezer Ray. All rights reserved.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
