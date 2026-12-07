package com.victorenache.habito

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import android.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.victorenache.habito.reminders.ReminderIntents
import com.victorenache.habito.ui.DeepLink
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    /** Where to open, set when the app is launched from a notification. */
    private val deepLink = MutableStateFlow<DeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        // Only on a fresh start: after a rotation the back stack is already restored.
        if (savedInstanceState == null) deepLink.value = intent.toDeepLink()

        setContent {
            val link by deepLink.collectAsState()
            App(
                deepLink = link,
                onDeepLinkHandled = { deepLink.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.toDeepLink()?.let { deepLink.value = it }
    }

    private fun Intent.toDeepLink(): DeepLink? {
        val habitId = getLongExtra(ReminderIntents.EXTRA_OPEN_HABIT_ID, -1L)
        return when {
            habitId >= 0 -> DeepLink.Habit(habitId)
            getBooleanExtra(ReminderIntents.EXTRA_OPEN_TODAY, false) -> DeepLink.Today
            else -> null
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
