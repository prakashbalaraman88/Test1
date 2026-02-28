package com.dezignpool.crm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.dezignpool.crm.data.DemoDataSeeder
import com.dezignpool.crm.data.preferences.PreferencesRepository
import com.dezignpool.crm.presentation.navigation.DezignPoolNavGraph
import com.dezignpool.crm.presentation.theme.DezignPoolTheme
import com.dezignpool.crm.services.BootReceiver
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var preferencesRepository: PreferencesRepository
    @Inject lateinit var demoDataSeeder: DemoDataSeeder

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Read initial prefs synchronously to pick the right start destination
        val initialSettings = runBlocking { preferencesRepository.settings.first() }
        val startOnboarding = !initialSettings.onboardingCompleted

        // Seed demo data once after onboarding is done
        if (initialSettings.onboardingCompleted) {
            runBlocking { demoDataSeeder.seedIfEmpty() }
        }

        // Schedule background sync if Meta is configured
        if (initialSettings.autoSyncEnabled && initialSettings.metaPageId.isNotBlank()) {
            BootReceiver.schedulePeriodicSync(this)
        }

        setContent {
            DezignPoolTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = DezignPoolTheme.colors.backgroundPrimary
                ) {
                    DezignPoolNavGraph(
                        preferencesRepository = preferencesRepository,
                        startOnboarding = startOnboarding
                    )
                }
            }
        }
    }
}
