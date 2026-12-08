@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package com.smith.pinterestgrab.ui

import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.smith.pinterestgrab.ui.theme.Motif

private val loadingSequence by lazy { listOf(Motif.SoftBurst.polygon, Motif.Cookie6Sided.polygon, Motif.Flower.polygon) }

@Composable
internal fun GalleryLoading(modifier: Modifier = Modifier) {
    LoadingIndicator(modifier = modifier, polygons = loadingSequence)
}
