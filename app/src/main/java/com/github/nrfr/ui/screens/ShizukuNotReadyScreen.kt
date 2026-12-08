package com.github.nrfr.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ShizukuNotReadyScreen(onUseRoot: () -> Unit) {
    AuthorizationScreen(
        title = "需要 Shizuku 权限",
        message = "请安装并启用 Shizuku，然后重启应用",
        switchLabel = "切换到 Root",
        onSwitch = onUseRoot
    )
}

@Composable
internal fun AuthorizationScreen(
    title: String,
    message: String,
    switchLabel: String,
    onSwitch: () -> Unit,
    primaryAction: @Composable () -> Unit = {}
) {
    Box(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            Text(message, style = MaterialTheme.typography.bodyLarge)
            primaryAction()
        }
        TextButton(onClick = onSwitch, modifier = Modifier.align(Alignment.BottomCenter)) {
            Text(switchLabel)
        }
    }
}
