package app.flameproject.recorder

import android.app.Activity
import android.content.Context
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.flameproject.recorder.data.local.AppLanguage
import app.flameproject.recorder.data.local.DarkModePreference
import app.flameproject.recorder.data.local.SettingsRepository
import app.flameproject.recorder.ui.locale.localized
import app.flameproject.recorder.ui.screens.MainScreen
import app.flameproject.recorder.ui.theme.RecorderTheme
import app.flameproject.recorder.ui.viewmodel.RecorderViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {

    private val viewModel: RecorderViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        val language = runBlocking {
            runCatching { SettingsRepository(newBase).preferences.first().language }
                .getOrDefault(AppLanguage.SYSTEM)
        }
        super.attachBaseContext(newBase.localized(language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppRoot(viewModel)
        }
    }
}

@Composable
private fun AppRoot(viewModel: RecorderViewModel) {
    val preferences by viewModel.preferences.collectAsState()
    val baseContext = LocalContext.current
    val localizedContext = remember(preferences.language) {
        baseContext.localized(preferences.language)
    }
    val initialLanguage = remember { preferences.language }
    LaunchedEffect(preferences.language) {
        if (preferences.language != initialLanguage) {
            (baseContext as? Activity)?.recreate()
        }
    }

    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(baseContext, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedEvents by remember { mutableIntStateOf(0) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                micGranted = ContextCompat.checkSelfPermission(
                    baseContext,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val treeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                baseContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            viewModel.setCustomStorage(uri.toString())
        }
    }

    val recordPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        micGranted = granted
        if (granted) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(baseContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            permissionDeniedEvents += 1
        }
    }

    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (preferences.darkMode) {
        DarkModePreference.SYSTEM -> systemDark
        DarkModePreference.LIGHT -> false
        DarkModePreference.DARK -> true
    }
    CompositionLocalProvider(LocalContext provides localizedContext) {
        RecorderTheme(
            seed = preferences.paletteSeed,
            customHex = preferences.customColorHex,
            colorStyle = preferences.paletteStyle,
            pureBlack = preferences.pureBlack,
            darkTheme = darkTheme
        ) {
            MainScreen(
                viewModel = viewModel,
                micGranted = micGranted,
                permissionDeniedEvents = permissionDeniedEvents,
                onPermissionRequest = {
                    recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                onChooseStorageFolder = {
                    treeLauncher.launch(null)
                },
                onResetStorage = {
                    viewModel.setCustomStorage(null)
                }
            )
        }
    }
}
