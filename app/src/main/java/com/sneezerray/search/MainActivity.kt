package com.sneezerray.search

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.sneezerray.search.ui.BrowserViewModel
import com.sneezerray.search.ui.screens.SearchBrowserApp
import com.sneezerray.search.updates.UpdateEvent
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: BrowserViewModel by viewModels()

    private var inPictureInPicture by mutableStateOf(false)
    private var pendingBackupPassphrase: String = ""
    private var pendingPermissionCallback: ((Boolean) -> Unit)? = null

    private val voiceSearchLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                val spoken = matches?.firstOrNull().orEmpty()
                if (spoken.isNotBlank()) {
                    viewModel.submitOmniboxInput(spoken)
                }
            }
        }

    private val fileChooserLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode != RESULT_OK || result.data == null) {
                viewModel.deliverFileChooserResult(null)
                return@registerForActivityResult
            }
            val data = result.data!!
            val uris = mutableListOf<Uri>()
            data.clipData?.let { clip ->
                for (i in 0 until clip.itemCount) {
                    clip.getItemAt(i).uri?.let { uris.add(it) }
                }
            } ?: data.data?.let { uris.add(it) }
            viewModel.deliverFileChooserResult(if (uris.isEmpty()) null else uris.toTypedArray())
        }

    private val wallpaperPickerLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                viewModel.importCustomWallpaper(uri)
            }
        }

    private val exportBackupLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            val phrase = pendingBackupPassphrase
            pendingBackupPassphrase = ""
            if (uri != null && phrase.length >= 6) {
                viewModel.exportEncryptedBackup(uri, phrase)
            }
        }

    private val importBackupLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            val phrase = pendingBackupPassphrase
            pendingBackupPassphrase = ""
            if (uri != null && phrase.length >= 6) {
                viewModel.importEncryptedBackup(uri, phrase)
            }
        }

    private val runtimePermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            val allGranted = results.values.all { it }
            pendingPermissionCallback?.invoke(allGranted)
            pendingPermissionCallback = null
        }

    private val installLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            viewModel.onInstallerResult(result.resultCode == RESULT_OK)
        }

    private val installSettingsLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            viewModel.onInstallPermissionReturned()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (!viewModel.goBack()) {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                        isEnabled = true
                    }
                }
            }
        )

        lifecycleScope.launch {
            viewModel.pendingFileChooserTrigger.collect { acceptTypes ->
                val primaryType = acceptTypes.firstOrNull()?.takeIf { it.contains('/') } ?: "*/*"
                val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = primaryType
                    if (acceptTypes.size > 1) {
                        putExtra(Intent.EXTRA_MIME_TYPES, acceptTypes)
                    }
                    addCategory(Intent.CATEGORY_OPENABLE)
                }
                runCatching { fileChooserLauncher.launch(intent) }
                    .onFailure { viewModel.deliverFileChooserResult(null) }
            }
        }

        lifecycleScope.launch {
            viewModel.fullscreenVideoView.collect { customView ->
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                if (customView != null) {
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
            }
        }

        lifecycleScope.launch {
            viewModel.updateEvents.collect { event ->
                when (event) {
                    is UpdateEvent.Install -> installLauncher.launch(event.intent)
                    is UpdateEvent.OpenInstallSettings -> installSettingsLauncher.launch(event.intent)
                }
            }
        }

        requestNotificationPermissionIfNeeded()
        handleIncomingIntent(intent)

        val voiceAvailable = isVoiceSearchSupported()
        val pipSupported = packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

        viewModel.androidPermissionRequester = { perms, callback ->
            val missing = perms.filter {
                ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
            }
            if (missing.isEmpty()) {
                callback(true)
            } else {
                pendingPermissionCallback = callback
                runtimePermissionLauncher.launch(missing.toTypedArray())
            }
        }

        setContent {
            SearchBrowserApp(
                viewModel = viewModel,
                voiceSearchAvailable = voiceAvailable,
                pipSupported = pipSupported,
                inPictureInPicture = inPictureInPicture,
                onVoiceSearchClick = { launchVoiceSearch() },
                onSharePage = { title, url -> shareCurrentPage(title, url) },
                onEnterPip = { enterBrowserPipMode() },
                onPickWallpaperPhoto = { wallpaperPickerLauncher.launch("image/*") },
                onExportEncryptedBackup = { phrase ->
                    pendingBackupPassphrase = phrase
                    exportBackupLauncher.launch("search_backup_${System.currentTimeMillis()}.json")
                },
                onImportEncryptedBackup = { phrase ->
                    pendingBackupPassphrase = phrase
                    importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.resumePendingInstallIfAllowed()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPictureInPicture = isInPictureInPictureMode
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                intent.dataString?.takeIf { it.isNotBlank() }?.let {
                    viewModel.openUrlFromExternalIntent(it)
                }
            }
            Intent.ACTION_WEB_SEARCH -> {
                val query = intent.getStringExtra("query")
                    ?: intent.getStringExtra(android.app.SearchManager.QUERY)
                if (!query.isNullOrBlank()) {
                    viewModel.openUrlFromExternalIntent(query)
                }
            }
            Intent.ACTION_SEND -> {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (!sharedText.isNullOrBlank()) {
                    viewModel.openUrlFromExternalIntent(sharedText)
                }
            }
        }
    }

    private fun isVoiceSearchSupported(): Boolean {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        return intent.resolveActivity(packageManager) != null
    }

    private fun launchVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Search with Search 🔎")
        }
        runCatching { voiceSearchLauncher.launch(intent) }
    }

    private fun shareCurrentPage(title: String, url: String) {
        if (url.isBlank()) return
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, url)
        }
        startActivity(Intent.createChooser(share, "Share link"))
    }

    private fun enterBrowserPipMode() {
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return
        val params = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .build()
        enterPictureInPictureMode(params)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                runtimePermissionLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
            }
        }
    }
}
