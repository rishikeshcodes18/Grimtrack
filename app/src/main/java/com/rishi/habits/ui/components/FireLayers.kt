package com.rishi.habits.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.rishi.habits.R

// Two flat layers from local_fire_department. Size and motion come from the caller's modifier.
@Composable
fun FireLayers(outer: Color, inner: Color, modifier: Modifier = Modifier) {
    Box(modifier) {
        Icon(painterResource(R.drawable.ic_fire_outer), null, Modifier.fillMaxSize(), tint = outer)
        Icon(painterResource(R.drawable.ic_fire_inner), null, Modifier.fillMaxSize(), tint = inner)
    }
}
