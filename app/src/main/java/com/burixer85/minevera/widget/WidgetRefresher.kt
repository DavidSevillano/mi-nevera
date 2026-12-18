package com.burixer85.minevera.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** Redraws the home-screen widgets, e.g. when the user leaves the app after changing something. */
@Singleton
class WidgetRefresher @Inject constructor(@ApplicationContext private val context: Context) {

    // Its own scope: the screen that asks may be closing already.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun refresh() {
        scope.launch { runCatching { ExpiryWidget().updateAll(context) } }
    }
}
