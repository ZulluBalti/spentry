package com.spentry.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spentry.app.domain.model.ThemeMode
import com.spentry.app.ui.SpentryNavHost
import com.spentry.app.ui.SpentryRootViewModel
import com.spentry.app.ui.theme.SpentryTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val quickAddSignal = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(0, 0),
            navigationBarStyle = SystemBarStyle.auto(0, 0),
        )
        super.onCreate(savedInstanceState)
        consumeQuickAdd(intent)
        setContent {
            val rootVm: SpentryRootViewModel = hiltViewModel()
            val rootState by rootVm.state.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (rootState.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val openAddTransaction by quickAddSignal.asStateFlow().collectAsState()
            SpentryTheme(darkTheme = darkTheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SpentryNavHost(
                        rootViewModel = rootVm,
                        openAddTransactionRequested = openAddTransaction,
                        onOpenAddTransactionConsumed = { quickAddSignal.value = false },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        consumeQuickAdd(intent)
    }

    private fun consumeQuickAdd(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(EXTRA_OPEN_ADD_TX, false)) {
            quickAddSignal.value = true
            intent.removeExtra(EXTRA_OPEN_ADD_TX)
        }
    }

    companion object {
        const val EXTRA_OPEN_ADD_TX = "com.spentry.app.extra.OPEN_ADD_TX"
    }
}
