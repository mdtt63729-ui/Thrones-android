@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package com.smith.pinterestgrab.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon

enum class Motif(val polygon: RoundedPolygon) {
    Circle(MaterialShapes.Circle),
    Square(MaterialShapes.Square),
    Slanted(MaterialShapes.Slanted),
    Arch(MaterialShapes.Arch),
    Fan(MaterialShapes.Fan),
    Arrow(MaterialShapes.Arrow),
    SemiCircle(MaterialShapes.SemiCircle),
    Oval(MaterialShapes.Oval),
    Pill(MaterialShapes.Pill),
    Triangle(MaterialShapes.Triangle),
    Diamond(MaterialShapes.Diamond),
    ClamShell(MaterialShapes.ClamShell),
    Pentagon(MaterialShapes.Pentagon),
    Gem(MaterialShapes.Gem),
    Sunny(MaterialShapes.Sunny),
    VerySunny(MaterialShapes.VerySunny),
    Cookie4Sided(MaterialShapes.Cookie4Sided),
    Cookie6Sided(MaterialShapes.Cookie6Sided),
    Cookie7Sided(MaterialShapes.Cookie7Sided),
    Cookie9Sided(MaterialShapes.Cookie9Sided),
    Cookie12Sided(MaterialShapes.Cookie12Sided),
    Ghostish(MaterialShapes.Ghostish),
    Clover4Leaf(MaterialShapes.Clover4Leaf),
    Clover8Leaf(MaterialShapes.Clover8Leaf),
    Burst(MaterialShapes.Burst),
    SoftBurst(MaterialShapes.SoftBurst),
    Boom(MaterialShapes.Boom),
    SoftBoom(MaterialShapes.SoftBoom),
    Flower(MaterialShapes.Flower),
    Puffy(MaterialShapes.Puffy),
    PuffyDiamond(MaterialShapes.PuffyDiamond),
    PixelCircle(MaterialShapes.PixelCircle),
    PixelTriangle(MaterialShapes.PixelTriangle),
    Bun(MaterialShapes.Bun),
    Heart(MaterialShapes.Heart);
    val shape: Shape
        @Composable get() = polygon.toShape()
}

object Corners {
    val None = RoundedCornerShape(0.dp)
    val ExtraSmall = RoundedCornerShape(4.dp)
    val Small = RoundedCornerShape(8.dp)
    val Medium = RoundedCornerShape(12.dp)
    val Large = RoundedCornerShape(16.dp)
    val LargeIncreased = RoundedCornerShape(20.dp)
    val ExtraLarge = RoundedCornerShape(28.dp)
    val ExtraLargeIncreased = RoundedCornerShape(32.dp)
    val ExtraExtraLarge = RoundedCornerShape(48.dp)
    val Full = RoundedCornerShape(50)
}
