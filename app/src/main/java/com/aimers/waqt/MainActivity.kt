// The app's single activity and entry point. It applies WaqtTheme and hosts the Compose
// UI. For now it shows a placeholder; the NavHost with the bottom-bar screens replaces
// it in Phase 2.

package com.aimers.waqt

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.aimers.waqt.core.designsystem.theme.WaqtTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WaqtTheme {
                // Placeholder until the NavHost and feature screens land in Phase 2.
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AppPlaceholder(Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
private fun AppPlaceholder(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = WaqtTheme.colors.primaryText,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AppPlaceholderPreview() {
    WaqtTheme { AppPlaceholder() }
}
