package com.ironlog.fitnesstracker

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ironlog.fitnesstracker.data.repository.SettingsRepository
import com.ironlog.fitnesstracker.ui.navigation.IronLogRootApp
import com.ironlog.fitnesstracker.ui.theme.IronLogTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.parseColor("#FF131A26"))
        )
        setContent {
            val settings by settingsRepository.observeSettings().collectAsStateWithLifecycle(
                initialValue = com.ironlog.fitnesstracker.data.local.entity.UserSettingsEntity()
            )
            IronLogTheme(useAmoledBlack = settings.useAmoledBlack) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    IronLogRootApp()
                }
            }
        }
    }
}
