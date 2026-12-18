package com.burixer85.minevera

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.burixer85.minevera.core.presentation.theme.MiNeveraTheme
import com.burixer85.minevera.image.data.UnusedImageCleaner
import com.burixer85.minevera.navigation.AppNavHost
import com.burixer85.minevera.widget.WidgetRefresher
import dagger.hilt.android.AndroidEntryPoint
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var clock: Clock
    @Inject lateinit var imageCleaner: UnusedImageCleaner
    @Inject lateinit var widgetRefresher: WidgetRefresher

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Only tidies up space: if it cannot run now it simply runs next time.
        lifecycleScope.launch { runCatching { imageCleaner.clean() } }
        setContent {
            MiNeveraTheme {
                AppNavHost(clock)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        widgetRefresher.refresh()
    }
}
