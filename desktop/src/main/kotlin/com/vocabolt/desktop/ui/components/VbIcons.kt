package com.vocabolt.desktop.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Lightweight 24dp vector icons replacing `material-icons-extended` on Desktop. */
object VbIcons {

    private inline fun icon(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black), pathBuilder = block)
        }.build()

    val ArrowBack: ImageVector by lazy {
        icon("ArrowBack") {
            moveTo(20f, 11f); horizontalLineTo(7.83f); lineToRelative(5.59f, -5.59f)
            lineTo(12f, 4f); lineToRelative(-8f, 8f); lineToRelative(8f, 8f)
            lineToRelative(1.41f, -1.41f); lineTo(7.83f, 13f); horizontalLineTo(20f); verticalLineToRelative(-2f); close()
        }
    }

    val Bolt: ImageVector by lazy {
        icon("Bolt") {
            moveTo(11f, 21f); horizontalLineToRelative(-1f); lineToRelative(1f, -7f); horizontalLineTo(7.5f)
            curveToRelative(-0.88f, 0f, -0.33f, -0.75f, -0.31f, -0.78f)
            curveTo(8.48f, 10.94f, 10.42f, 7.54f, 13.01f, 3f); horizontalLineToRelative(1f)
            lineToRelative(-1f, 7f); horizontalLineToRelative(3.51f)
            curveToRelative(0.4f, 0f, 0.62f, 0.19f, 0.4f, 0.66f)
            curveTo(12.97f, 17.55f, 11f, 21f, 11f, 21f); close()
        }
    }

    val Close: ImageVector by lazy {
        icon("Close") {
            moveTo(19f, 6.41f); lineTo(17.59f, 5f); lineTo(12f, 10.59f); lineTo(6.41f, 5f)
            lineTo(5f, 6.41f); lineTo(10.59f, 12f); lineTo(5f, 17.59f); lineTo(6.41f, 19f)
            lineTo(12f, 13.41f); lineTo(17.59f, 19f); lineTo(19f, 17.59f); lineTo(13.41f, 12f); close()
        }
    }

    val CropSquare: ImageVector by lazy {
        icon("CropSquare") {
            moveTo(18f, 4f); horizontalLineTo(6f)
            curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(12f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(12f)
            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(6f)
            curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(18f, 18f); horizontalLineTo(6f); verticalLineTo(6f); horizontalLineToRelative(12f); verticalLineToRelative(12f); close()
        }
    }

    val FilterNone: ImageVector by lazy {
        icon("FilterNone") {
            moveTo(3f, 5f); horizontalLineTo(1f); verticalLineToRelative(16f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(16f); verticalLineToRelative(-2f)
            horizontalLineTo(3f); verticalLineTo(5f); close()
            moveTo(21f, 1f); horizontalLineTo(7f)
            curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(14f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(14f)
            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(3f)
            curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(21f, 17f); horizontalLineTo(7f); verticalLineTo(3f); horizontalLineToRelative(14f); verticalLineToRelative(14f); close()
        }
    }

    val MoreHoriz: ImageVector by lazy {
        icon("MoreHoriz") {
            moveTo(6f, 10f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); reflectiveCurveToRelative(0.9f, 2f, 2f, 2f)
            reflectiveCurveToRelative(2f, -0.9f, 2f, -2f); reflectiveCurveToRelative(-0.9f, -2f, -2f, -2f); close()
            moveTo(18f, 10f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); reflectiveCurveToRelative(0.9f, 2f, 2f, 2f)
            reflectiveCurveToRelative(2f, -0.9f, 2f, -2f); reflectiveCurveToRelative(-0.9f, -2f, -2f, -2f); close()
            moveTo(12f, 10f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); reflectiveCurveToRelative(0.9f, 2f, 2f, 2f)
            reflectiveCurveToRelative(2f, -0.9f, 2f, -2f); reflectiveCurveToRelative(-0.9f, -2f, -2f, -2f); close()
        }
    }

    val Refresh: ImageVector by lazy {
        icon("Refresh") {
            moveTo(17.65f, 6.35f); curveTo(16.2f, 4.9f, 14.21f, 4f, 12f, 4f)
            curveToRelative(-4.42f, 0f, -7.99f, 3.58f, -7.99f, 8f); reflectiveCurveToRelative(3.57f, 8f, 7.99f, 8f)
            curveToRelative(3.73f, 0f, 6.84f, -2.55f, 7.73f, -6f); horizontalLineToRelative(-2.08f)
            curveToRelative(-0.82f, 2.33f, -3.04f, 4f, -5.65f, 4f); curveToRelative(-3.31f, 0f, -6f, -2.69f, -6f, -6f)
            reflectiveCurveToRelative(2.69f, -6f, 6f, -6f); curveToRelative(1.66f, 0f, 3.14f, 0.69f, 4.22f, 1.78f)
            lineTo(13f, 11f); horizontalLineToRelative(7f); verticalLineTo(4f); lineToRelative(-2.35f, 2.35f); close()
        }
    }

    val Remove: ImageVector by lazy {
        icon("Remove") {
            moveTo(19f, 13f); horizontalLineTo(5f); verticalLineToRelative(-2f); horizontalLineToRelative(14f); verticalLineToRelative(2f); close()
        }
    }

    val Search: ImageVector by lazy {
        icon("Search") {
            moveTo(15.5f, 14f); horizontalLineToRelative(-0.79f); lineToRelative(-0.28f, -0.27f)
            curveTo(15.41f, 12.59f, 16f, 11.11f, 16f, 9.5f); curveTo(16f, 5.91f, 13.09f, 3f, 9.5f, 3f)
            reflectiveCurveTo(3f, 5.91f, 3f, 9.5f); reflectiveCurveTo(5.91f, 16f, 9.5f, 16f)
            curveToRelative(1.61f, 0f, 3.09f, -0.59f, 4.23f, -1.57f); lineToRelative(0.27f, 0.28f)
            verticalLineToRelative(0.79f); lineToRelative(5f, 4.99f); lineTo(20.49f, 19f)
            lineToRelative(-4.99f, -5f); close()
            moveTo(9.5f, 14f); curveTo(7.01f, 14f, 5f, 11.99f, 5f, 9.5f)
            reflectiveCurveTo(7.01f, 5f, 9.5f, 5f); reflectiveCurveTo(14f, 7.01f, 14f, 9.5f)
            reflectiveCurveTo(11.99f, 14f, 9.5f, 14f); close()
        }
    }

    val VolumeUp: ImageVector by lazy {
        icon("VolumeUp") {
            moveTo(3f, 9f); verticalLineToRelative(6f); horizontalLineToRelative(4f); lineToRelative(5f, 5f)
            verticalLineTo(4f); lineTo(7f, 9f); horizontalLineTo(3f); close()
            moveTo(16.5f, 12f); curveToRelative(0f, -1.77f, -1.02f, -3.29f, -2.5f, -4.03f)
            verticalLineToRelative(8.05f); curveToRelative(1.48f, -0.73f, 2.5f, -2.25f, 2.5f, -4.02f); close()
            moveTo(14f, 3.23f); verticalLineToRelative(2.06f); curveToRelative(2.89f, 0.86f, 5f, 3.54f, 5f, 6.71f)
            reflectiveCurveToRelative(-2.11f, 5.85f, -5f, 6.71f); verticalLineToRelative(2.06f)
            curveToRelative(4.01f, -0.91f, 7f, -4.49f, 7f, -8.77f); reflectiveCurveToRelative(-2.99f, -7.86f, -7f, -8.77f); close()
        }
    }
}
