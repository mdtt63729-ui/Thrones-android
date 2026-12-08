package com.smith.pinterestgrab.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.smith.pinterestgrab.R
import com.smith.pinterestgrab.ui.theme.*

@Preview(name = "Light", widthDp = 440, heightDp = 1200)
@Composable private fun LightGallery() = Gallery(false)
@Preview(name = "Dark", widthDp = 440, heightDp = 1200)
@Composable private fun DarkGallery() = Gallery(true)

@Composable private fun Gallery(dark: Boolean) {
    PinterestGrabTheme(darkTheme = dark) {
        Surface { LazyVerticalGrid(GridCells.Adaptive(106.dp)) {
            items(Motif.entries.size) { index ->
                val motif = Motif.entries[index]
                Column(Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(40.dp).background(MaterialTheme.colorScheme.primary, motif.shape))
                        Image(painterResource(R.mipmap.ic_launcher_foreground), null, Modifier.size(40.dp).clip(motif.shape).background(MaterialTheme.colorScheme.secondaryContainer))
                    }
                    Text(motif.name, style = MaterialTheme.typography.labelSmall)
                }
            }
        } }
    }
}
