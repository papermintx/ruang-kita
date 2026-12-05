package com.papermintx.ruangkita

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.papermintx.ruangkita.navigation.RuangKitaNavHost
import com.papermintx.ruangkita.ui.common.AppLanguageManager
import com.papermintx.ruangkita.ui.theme.RuangKitaTheme
import com.papermintx.ruangkita.widget.FriendPostWidgetProvider
import dagger.hilt.android.AndroidEntryPoint

data class WidgetDeepLinkTarget(
    val roomId: String? = null,
    val memoryId: String? = null,
    val tabIndex: Int? = null
)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private var widgetDeepLink by mutableStateOf<WidgetDeepLinkTarget?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguageManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        parseWidgetIntent(intent)
        setContent {
            RuangKitaTheme {
                RuangKitaNavHost(
                    widgetDeepLink = widgetDeepLink,
                    onConsumeWidgetDeepLink = { widgetDeepLink = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseWidgetIntent(intent)
    }

    private fun parseWidgetIntent(intent: Intent?) {
        intent ?: return
        val roomId = intent.getStringExtra(FriendPostWidgetProvider.EXTRA_WIDGET_ROOM_ID)
        val memoryId = intent.getStringExtra(FriendPostWidgetProvider.EXTRA_WIDGET_MEMORY_ID)
        val tabIndex = if (intent.hasExtra(FriendPostWidgetProvider.EXTRA_WIDGET_TAB)) {
            intent.getIntExtra(FriendPostWidgetProvider.EXTRA_WIDGET_TAB, 0)
        } else {
            null
        }
        if (!roomId.isNullOrBlank() && !memoryId.isNullOrBlank()) {
            widgetDeepLink = WidgetDeepLinkTarget(roomId = roomId, memoryId = memoryId)
        } else if (tabIndex != null) {
            widgetDeepLink = WidgetDeepLinkTarget(tabIndex = tabIndex)
        }
    }
}
