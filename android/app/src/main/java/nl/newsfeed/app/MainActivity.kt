package nl.newsfeed.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import nl.newsfeed.app.ui.NewsAppRoot
import nl.newsfeed.app.ui.NewsViewModel
import nl.newsfeed.app.ui.map.MapViewModel
import nl.newsfeed.app.ui.theme.NewsfeedTheme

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
        setContent {
            NewsfeedTheme {
                nl.newsfeed.app.ui.theme.GlassBackdrop {
                    NewsAppRoot(viewModel, mapViewModel)
                }
            }
        }
    }
}
