package com.jarvis.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jarvis.ui.JarvisScreen
import com.jarvis.ui.theme.JarvisTheme

class MainActivity : ComponentActivity() {
    private val viewModel: JarvisViewModel by viewModels()

    private var microphonePermissionGranted by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        microphonePermissionGranted = hasMicrophonePermission()
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            var hasRequestedMicrophonePermission by rememberSaveable { mutableStateOf(false) }

            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { granted ->
                microphonePermissionGranted = granted
                if (granted) {
                    viewModel.dismissError()
                } else {
                    viewModel.onMicrophonePermissionDenied()
                }
            }

            val permissionPermanentlyDenied = hasRequestedMicrophonePermission &&
                !microphonePermissionGranted &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    this,
                    Manifest.permission.RECORD_AUDIO,
                )

            LaunchedEffect(microphonePermissionGranted) {
                if (microphonePermissionGranted) {
                    viewModel.dismissError()
                }
            }

            JarvisTheme {
                JarvisScreen(
                    state = uiState.interactionState,
                    transcript = uiState.transcript,
                    partialTranscript = uiState.partialTranscript,
                    audioLevel = uiState.audioLevel,
                    retryLabel = if (permissionPermanentlyDenied) {
                        "Abrir configurações"
                    } else {
                        "Tentar novamente"
                    },
                    onPushToTalkStart = {
                        if (microphonePermissionGranted) {
                            viewModel.startListening()
                        } else {
                            hasRequestedMicrophonePermission = true
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onPushToTalkEnd = viewModel::stopListening,
                    onCancel = viewModel::cancelListening,
                    onDiscardTranscript = viewModel::discardTranscript,
                    onRetry = {
                        viewModel.dismissError()
                        if (permissionPermanentlyDenied) {
                            openAppSettings()
                        } else if (!microphonePermissionGranted) {
                            hasRequestedMicrophonePermission = true
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        microphonePermissionGranted = hasMicrophonePermission()
    }

    private fun hasMicrophonePermission(): Boolean =
        ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

    private fun openAppSettings() {
        startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", packageName, null),
            ),
        )
    }
}
