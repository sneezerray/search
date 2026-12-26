package com.sneezerray.search.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.text.HtmlCompat
import com.sneezerray.search.data.preferences.LEGAL_DOCUMENT_VERSION
import com.sneezerray.search.ui.theme.SearchBrandColors

data class LegalDocument(val title: String, val assetName: String, val required: Boolean = false)

object LegalDocuments {
    val ALL = listOf(
        LegalDocument("Terms of Service", "terms_of_service.html", required = true),
        LegalDocument("Privacy Policy", "privacy_policy.html", required = true),
        LegalDocument("Software Notice", "software_notice.html", required = true),
        LegalDocument("Proprietary License", "proprietary_license.html"),
        LegalDocument("Third-Party Licenses", "third_party_licenses.html"),
        LegalDocument("Security Disclaimer", "security_disclaimer.html")
    )

    fun readSections(context: Context, assetName: String): List<Pair<String, String>> {
        val html = runCatching {
            context.assets.open("legal/$assetName").bufferedReader().use { it.readText() }
        }.getOrElse { return listOf("Document unavailable" to "Could not load legal/$assetName.") }

        val withoutStyle = html.replace(Regex("(?is)<style.*?</style>"), "")
            .replace(Regex("(?is)<head.*?</head>"), "")
            .replace(Regex("(?is)<body[^>]*>"), "")
            .replace(Regex("(?is)</body>"), "")

        val sections = mutableListOf<Pair<String, String>>()
        val blockRegex = Regex("(?is)<(h1|h2|p|li)[^>]*>(.*?)</\\1>")
        var lastHeading = ""
        for (match in blockRegex.findAll(withoutStyle)) {
            val tag = match.groupValues[1].lowercase()
            val plain = plainText(match.groupValues[2])
            if (plain.isBlank()) continue
            when (tag) {
                "h1", "h2" -> {
                    lastHeading = plain
                    sections.add(plain to "")
                }
                "li" -> {
                    val bullet = "• $plain"
                    if (sections.isEmpty() || sections.last().first != lastHeading) {
                        sections.add(lastHeading to bullet)
                    } else {
                        val previous = sections.removeAt(sections.lastIndex)
                        sections.add(previous.first to (previous.second + "\n" + bullet).trim())
                    }
                }
                else -> {
                    if (sections.isEmpty() || sections.last().first != lastHeading) {
                        sections.add(lastHeading to plain)
                    } else {
                        val previous = sections.removeAt(sections.lastIndex)
                        sections.add(previous.first to (previous.second + "\n\n" + plain).trim())
                    }
                }
            }
        }
        return sections.ifEmpty { listOf("Legal text" to plainText(withoutStyle)) }
    }

    private fun plainText(raw: String): String {
        return HtmlCompat.fromHtml(raw, HtmlCompat.FROM_HTML_MODE_LEGACY).toString()
            .replace(Regex("[ \\t]+"), " ")
            .replace(Regex("\\n\\s*\\n+"), "\n")
            .trim()
    }
}

@Composable
fun LegalDocumentViewer(
    document: LegalDocument,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val sections = remember(document.assetName) {
        LegalDocuments.readSections(context, document.assetName)
    }
    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.IconButton(onClick = onBack) {
                androidx.compose.material3.Icon(Icons.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(document.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
        sections.forEach { (heading, body) ->
            if (heading.isNotBlank()) {
                Text(heading, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            if (body.isNotBlank()) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

/** Mandatory first-launch legal review: separate, unchecked boxes and full scrollable documents. */
@Composable
fun LegalAcceptanceScreen(
    acceptedVersion: Int,
    onAccept: (Boolean, Boolean, Boolean) -> Unit
) {
    var selected by remember { mutableStateOf(LegalDocuments.ALL.first()) }
    var viewingDocument by remember { mutableStateOf<LegalDocument?>(null) }
    var termsChecked by remember { mutableStateOf(false) }
    var privacyChecked by remember { mutableStateOf(false) }
    var noticeChecked by remember { mutableStateOf(false) }

    if (viewingDocument != null) {
        LegalDocumentViewer(document = viewingDocument!!, onBack = { viewingDocument = null })
        return
    }

    val context = LocalContext.current
    val sections = remember(selected.assetName) {
        LegalDocuments.readSections(context, selected.assetName)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Review & accept legal documents",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            "Legal version $LEGAL_DOCUMENT_VERSION" +
                if (acceptedVersion > 0) " · previously accepted version $acceptedVersion" else "",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LegalDocuments.ALL.take(3).forEach { doc ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected == doc) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .weight(1f)
                        .bouncyClickable { selected = doc }
                ) {
                    Text(
                        doc.title.removeSuffix(" of Service").removeSuffix(" Policy").removeSuffix(" Notice"),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Surface(
            shape = BrandShape.Card,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                sections.forEach { (heading, body) ->
                    if (heading.isNotBlank()) {
                        Text(heading, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    if (body.isNotBlank()) {
                        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = androidx.compose.foundation.BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        ) {
            Column {
                (LegalDocuments.ALL.drop(3) + selected).distinctBy { it.assetName }.forEachIndexed { index, doc ->
                    Row(
                        modifier = Modifier.fillMaxWidth().bouncyClickable { viewingDocument = doc }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (doc in LegalDocuments.ALL.drop(3)) "Read full ${doc.title}" else "Open full ${doc.title}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleLarge)
                    }
                    if (index < (LegalDocuments.ALL.drop(3) + selected).distinctBy { it.assetName }.lastIndex) {
                        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    }
                }
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = androidx.compose.foundation.BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        ) {
            Column {
                LegalCheckBox("I have read and accept the Terms of Service", termsChecked) { termsChecked = it }
                LegalCheckBox("I have read and accept the Privacy Policy", privacyChecked) { privacyChecked = it }
                LegalCheckBox("I have read and accept the Software Notice", noticeChecked) { noticeChecked = it }
            }
        }
        androidx.compose.material3.Button(
            onClick = { onAccept(termsChecked, privacyChecked, noticeChecked) },
            enabled = termsChecked && privacyChecked && noticeChecked,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) { Text("Accept & Continue", fontWeight = FontWeight.SemiBold) }
        Text(
            text = "Search is proprietary freeware developed by Sneezer Ray. No account, telemetry, or cloud sync is required.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LegalCheckBox(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}
