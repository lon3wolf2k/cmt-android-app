package com.cmt.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.cmt.app.ui.CmtNavHost
import com.cmt.app.ui.theme.CmtTheme

/** AppCompatActivity so the in-app language (AppCompatDelegate) applies. */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as CmtApp).container
        setContent {
            CmtTheme {
                CmtNavHost(container)
            }
        }
    }
}
