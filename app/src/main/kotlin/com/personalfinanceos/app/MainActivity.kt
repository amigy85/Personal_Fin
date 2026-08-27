package com.personalfinanceos.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.personalfinanceos.app.navigation.PersonalFinanceNavHost
import com.personalfinanceos.app.ui.theme.PersonalFinanceTheme

/**
 * R3: every screen in this app shows a balance or a movement listing, so `FLAG_SECURE` is
 * applied for the whole activity rather than screen by screen — it excludes the app from
 * screenshots and from the multitasking preview.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()

        val container = (application as PersonalFinanceApplication).container
        setContent {
            PersonalFinanceTheme {
                PersonalFinanceNavHost(container)
            }
        }
    }
}
