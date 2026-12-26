package com.sneezerray.search.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sneezerray.search.data.preferences.BrowserSettings
import com.sneezerray.search.engine.KidsModePolicy

@Composable
fun KidsModeHomeScreen(
    settings: BrowserSettings,
    onOpenUrl: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onParentControls: () -> Unit
) {
    var address by remember { mutableStateOf("") }
    var blockedMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Icon(
                Icons.Rounded.FamilyRestroom,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.size(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Kids Mode", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Ages 9–12 · approved sites only", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            SpringIconButton(onClick = onParentControls, modifier = Modifier.size(42.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = "Parent controls", modifier = Modifier.size(20.dp))
            }
        }

        Surface(shape = BrandShape.Card, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Go to an approved website", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        placeholder = { Text("pbskids.org") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = BrandShape.Tile,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Button(
                        onClick = {
                            val normalized = KidsModePolicy.normalizedHost(address)
                            if (normalized == null) {
                                blockedMessage = "Enter a website address from your parent-approved list."
                            } else {
                                val url = "https://$normalized/"
                                if (KidsModePolicy.isAllowed(url, settings.kidsAllowlist)) {
                                    blockedMessage = null
                                    address = ""
                                    onNavigate(url)
                                } else {
                                    blockedMessage = KidsModePolicy.blockedReason(url)
                                }
                            }
                        }
                    ) { Text("Go") }
                }
                blockedMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Text("Approved for you", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        KidsModePolicy.CURATED_SITES
            .filter { KidsModePolicy.isAllowed(it.url, settings.kidsAllowlist) }
            .forEach { site ->
                PremiumCard(onClick = { onOpenUrl(site.url) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(site.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(site.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(site.domain, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }

        val extraSites = settings.kidsAllowlist
            .map { it.lowercase().removePrefix("www.") }
            .filter { domain -> KidsModePolicy.CURATED_SITES.none { it.domain == domain } }
            .sorted()
        if (extraSites.isNotEmpty()) {
            Text("More parent-approved sites", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            extraSites.forEach { domain ->
                PremiumCard(onClick = { onOpenUrl("https://$domain/") }) {
                    Text(domain, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Surface(shape = BrandShape.Tile, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    "Only parent-approved HTTPS sites open here. Filtering is best-effort and does not replace parental supervision.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KidsAllowlistSheet(
    allowlist: Set<String>,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit
) {
    var domains by remember { mutableStateOf(allowlist.toMutableSet()) }
    var newDomain by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }

    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = BrandShape.Sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(
                title = "Parent controls · Allowed sites",
                subtitle = "Allowlist-only for Kids Mode (ages 9–12)",
                icon = Icons.Rounded.Lock,
                onClose = onDismiss
            )
            Text(
                "Kids Mode blocks every site not listed here, disables private tabs and downloads, and hides Discover. Content filtering is best-effort; please supervise your child.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            KidsModePolicy.CURATED_SITES.forEach { site ->
                val checked = domains.contains(site.domain)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Checkbox(
                        checked = checked,
                        onCheckedChange = { enabled ->
                            domains = domains.toMutableSet().apply {
                                if (enabled) add(site.domain) else remove(site.domain)
                            }
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(site.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(site.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newDomain,
                    onValueChange = { newDomain = it },
                    placeholder = { Text("example.org") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.size(8.dp))
                TextButton(onClick = {
                    val host = KidsModePolicy.normalizedHost(newDomain)
                    if (host == null) {
                        message = "Enter a domain such as pbskids.org"
                    } else {
                        domains = domains.toMutableSet().apply { add(host) }
                        newDomain = ""
                        message = null
                    }
                }) { Icon(Icons.Rounded.Add, contentDescription = "Add domain"); Text("Add") }
            }
            message?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            domains.sorted().forEach { domain ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(domain, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    SpringIconButton(onClick = { domains = domains.toMutableSet().apply { remove(domain) } }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Remove $domain", modifier = Modifier.size(18.dp))
                    }
                }
            }
            GradientActionButton(
                text = "Save approved sites",
                modifier = Modifier.fillMaxWidth(),
                onClick = { onSave(domains); onDismiss() }
            )
        }
    }
}

@Composable
fun KidsModeNoticeDialog(
    onDismiss: () -> Unit,
    onEnable: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Turn on Kids Mode?") },
        text = {
            Text(
                "Kids Mode (ages 9–12) allows only parent-approved HTTPS websites, disables private tabs and downloads, and hides Discover. " +
                    "Parent authentication with your device lock or biometrics is required to turn it off or edit the allowlist. " +
                    "Filtering is best-effort and does not replace adult supervision."
            )
        },
        confirmButton = { TextButton(onClick = { onDismiss(); onEnable() }) { Text("Continue") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
