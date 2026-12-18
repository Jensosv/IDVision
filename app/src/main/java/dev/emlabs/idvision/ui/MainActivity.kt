package dev.emlabs.idvision.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import dev.emlabs.idvision.ui.scanner.ScannerScreen
import dev.emlabs.idvision.ui.theme.IDVisionTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            IDVisionTheme {
                ScannerScreen()
            }
        }
    }
}
