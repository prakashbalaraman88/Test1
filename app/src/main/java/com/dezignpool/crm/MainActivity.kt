package com.dezignpool.crm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.dezignpool.crm.presentation.navigation.DezignPoolNavGraph
import com.dezignpool.crm.presentation.theme.DezignPoolTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            DezignPoolTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = DezignPoolTheme.colors.backgroundPrimary
                ) {
                    DezignPoolNavGraph()
                }
            }
        }
    }
}
