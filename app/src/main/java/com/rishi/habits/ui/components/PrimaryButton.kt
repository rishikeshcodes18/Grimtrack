package com.rishi.habits.ui.components

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rishi.habits.ui.theme.LocalIsDarkTheme

// One primary action per screen. Dark: #ededed with dark text. Light: accent. Radius 8.
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val scheme = MaterialTheme.colorScheme
    val dark = LocalIsDarkTheme.current
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (dark) scheme.onBackground else scheme.primary,
            contentColor = if (dark) scheme.background else scheme.onPrimary,
        ),
        modifier = modifier.height(48.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}
