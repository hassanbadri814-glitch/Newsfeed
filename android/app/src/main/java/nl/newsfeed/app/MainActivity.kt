package nl.newsfeed.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import nl.newsfeed.app.ui.NewsAppRoot
import nl.newsfeed.app.ui.NewsViewModel
import nl.newsfeed.app.ui.map.MapViewModel
import nl.newsfeed.app.ui.theme.GlassBackdrop
import nl.newsfeed.app.ui.theme.NewsfeedTheme
import nl.newsfeed.app.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    private val viewModel: NewsViewModel by viewModels {
        val app = application as NewsApp
        NewsViewModel.factory(app.repository, app.translator)
    }
    private val mapViewModel: MapViewModel by viewModels {
        val app = application as NewsApp
        MapViewModel.factory(app.repository, app.mapRepository, app.translator)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val themePrefs = (application as NewsApp).themePreferences

        setContent {
            val themeMode by themePrefs.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.OLED)
            val scope = rememberCoroutineScope()
            val lightBars = themeMode == ThemeMode.LIGHT

            LaunchedEffect(lightBars) {
                WindowInsetsControllerCompat(window, window.decorView).apply {
                    isAppearanceLightStatusBars = lightBars
                    isAppearanceLightNavigationBars = lightBars
                }
            }

            NewsfeedTheme(themeMode = themeMode) {
                GlassBackdrop {
                    NewsAppRoot(
                        viewModel = viewModel,
                        mapViewModel = mapViewModel,
                        themeMode = themeMode,
                        onSetThemeMode = { mode -> scope.launch { themePrefs.setThemeMode(mode) } },
                    )
                }
            }
        }
    }
}
