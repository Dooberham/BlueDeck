package com.bluedeck.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** A steering wheel: rim with a three-spoke hub. Material's icon set has no plain wheel. */
val SteeringWheelIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SteeringWheel", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).apply {
        // rim
        path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
            moveTo(12f, 2.5f)
            arcToRelative(9.5f, 9.5f, 0f, true, false, 0f, 19f)
            arcToRelative(9.5f, 9.5f, 0f, true, false, 0f, -19f)
            close()
            moveTo(12f, 4.5f)
            arcToRelative(7.5f, 7.5f, 0f, true, true, 0f, 15f)
            arcToRelative(7.5f, 7.5f, 0f, true, true, 0f, -15f)
            close()
        }
        // spokes: left and right arms meeting a bottom stem
        path(fill = SolidColor(Color.Black)) {
            moveTo(3f, 10.5f)
            lineTo(8.6f, 10.5f)
            curveTo(9.6f, 12.2f, 14.4f, 12.2f, 15.4f, 10.5f)
            lineTo(21f, 10.5f)
            lineTo(21f, 12.5f)
            lineTo(16.6f, 12.5f)
            lineTo(14.6f, 21f)
            lineTo(9.4f, 21f)
            lineTo(7.4f, 12.5f)
            lineTo(3f, 12.5f)
            close()
        }
    }.build()
}
