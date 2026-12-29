package com.smartalarm.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartalarm.app.ui.SmartAlarmRoot
import com.smartalarm.app.ui.theme.SmartAlarmTheme
import com.smartalarm.app.ui.viewmodel.SmartAlarmViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: SmartAlarmViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { }

            LaunchedEffect(Unit) {
                val perms = mutableListOf<String>()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    perms.add(Manifest.permission.POST_NOTIFICATIONS)
                }
                if (perms.isNotEmpty()) {
                    permissionLauncher.launch(perms.toTypedArray())
                }
            }

            SmartAlarmTheme(
                themeMode = settings.themeMode,
                palette = settings.themePalette
            ) {
                SmartAlarmRoot(viewModel = viewModel)
            }
        }
    }
}
