package com.voltpulse.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object VoltIcons {
    private val strokeColor = SolidColor(Color.Black)

    private inline fun strokeIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply(block).build()

    private fun ImageVector.Builder.strokePath(
        strokeWidth: Float = 1.9f,
        cap: StrokeCap = StrokeCap.Round,
        join: StrokeJoin = StrokeJoin.Round,
        block: PathBuilder.() -> Unit,
    ) {
        path(
            stroke = strokeColor,
            strokeLineWidth = strokeWidth,
            strokeLineCap = cap,
            strokeLineJoin = join,
            pathBuilder = block,
        )
    }

    private fun ImageVector.Builder.fillPath(
        block: PathBuilder.() -> Unit,
    ) {
        path(
            fill = strokeColor,
            pathFillType = PathFillType.NonZero,
            pathBuilder = block,
        )
    }

    val Bolt: ImageVector by lazy {
        strokeIcon("VoltBolt") {
            strokePath {
                moveTo(13f, 2f)
                lineTo(4.5f, 13.5f)
                horizontalLineTo(11.5f)
                lineTo(10.5f, 22f)
                lineTo(19.5f, 10.5f)
                horizontalLineTo(12.5f)
                close()
            }
        }
    }

    val Zap: ImageVector by lazy {
        strokeIcon("VoltZap") {
            strokePath {
                moveTo(13.2f, 2.5f)
                lineTo(5f, 13f)
                horizontalLineTo(11.8f)
                lineTo(10.8f, 21.5f)
                lineTo(19f, 11f)
                horizontalLineTo(12.2f)
                close()
            }
            strokePath(strokeWidth = 1.5f) {
                moveTo(3f, 7f)
                horizontalLineTo(5.5f)
                moveTo(18.5f, 17f)
                horizontalLineTo(21f)
            }
        }
    }

    val Cpu: ImageVector by lazy {
        strokeIcon("VoltCpu") {
            strokePath {
                moveTo(7.5f, 6f)
                horizontalLineTo(16.5f)
                curveTo(17.33f, 6f, 18f, 6.67f, 18f, 7.5f)
                verticalLineTo(16.5f)
                curveTo(18f, 17.33f, 17.33f, 18f, 16.5f, 18f)
                horizontalLineTo(7.5f)
                curveTo(6.67f, 18f, 6f, 17.33f, 6f, 16.5f)
                verticalLineTo(7.5f)
                curveTo(6f, 6.67f, 6.67f, 6f, 7.5f, 6f)
                close()
            }
            strokePath(strokeWidth = 1.6f) {
                moveTo(9.5f, 9.5f)
                horizontalLineTo(14.5f)
                verticalLineTo(14.5f)
                horizontalLineTo(9.5f)
                close()
                moveTo(9f, 2.5f)
                verticalLineTo(6f)
                moveTo(15f, 2.5f)
                verticalLineTo(6f)
                moveTo(9f, 18f)
                verticalLineTo(21.5f)
                moveTo(15f, 18f)
                verticalLineTo(21.5f)
                moveTo(2.5f, 9f)
                horizontalLineTo(6f)
                moveTo(2.5f, 15f)
                horizontalLineTo(6f)
                moveTo(18f, 9f)
                horizontalLineTo(21.5f)
                moveTo(18f, 15f)
                horizontalLineTo(21.5f)
            }
        }
    }

    val Device: ImageVector by lazy {
        strokeIcon("VoltDevice") {
            strokePath {
                moveTo(7.5f, 2.5f)
                horizontalLineTo(16.5f)
                curveTo(17.6f, 2.5f, 18.5f, 3.4f, 18.5f, 4.5f)
                verticalLineTo(19.5f)
                curveTo(18.5f, 20.6f, 17.6f, 21.5f, 16.5f, 21.5f)
                horizontalLineTo(7.5f)
                curveTo(6.4f, 21.5f, 5.5f, 20.6f, 5.5f, 19.5f)
                verticalLineTo(4.5f)
                curveTo(5.5f, 3.4f, 6.4f, 2.5f, 7.5f, 2.5f)
                close()
            }
            strokePath(strokeWidth = 1.6f) {
                moveTo(10f, 18.2f)
                horizontalLineTo(14f)
            }
        }
    }

    val Palette: ImageVector by lazy {
        strokeIcon("VoltPalette") {
            strokePath {
                moveTo(12f, 3f)
                curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
                curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
                curveTo(13.3f, 21f, 14.2f, 20.1f, 14.2f, 18.9f)
                curveTo(14.2f, 18.3f, 13.95f, 17.7f, 13.6f, 17.2f)
                curveTo(13.1f, 16.5f, 13.55f, 15.5f, 14.4f, 15.5f)
                horizontalLineTo(16.8f)
                curveTo(19.2f, 15.5f, 21f, 13.8f, 21f, 11.4f)
                curveTo(21f, 6.6f, 16.97f, 3f, 12f, 3f)
                close()
            }
            fillPath {
                moveTo(8.5f, 10.5f)
                arcTo(1.25f, 1.25f, 0f, true, true, 8.5f, 8f)
                arcTo(1.25f, 1.25f, 0f, true, true, 8.5f, 10.5f)
                close()
                moveTo(12f, 8.2f)
                arcTo(1.25f, 1.25f, 0f, true, true, 12f, 5.7f)
                arcTo(1.25f, 1.25f, 0f, true, true, 12f, 8.2f)
                close()
                moveTo(16f, 10.2f)
                arcTo(1.25f, 1.25f, 0f, true, true, 16f, 7.7f)
                arcTo(1.25f, 1.25f, 0f, true, true, 16f, 10.2f)
                close()
            }
        }
    }

    val Thermometer: ImageVector by lazy {
        strokeIcon("VoltThermometer") {
            strokePath {
                moveTo(14f, 13.8f)
                verticalLineTo(5f)
                curveTo(14f, 3.9f, 13.1f, 3f, 12f, 3f)
                curveTo(10.9f, 3f, 10f, 3.9f, 10f, 5f)
                verticalLineTo(13.8f)
                curveTo(8.8f, 14.5f, 8f, 15.8f, 8f, 17.3f)
                curveTo(8f, 19.5f, 9.8f, 21.3f, 12f, 21.3f)
                curveTo(14.2f, 21.3f, 16f, 19.5f, 16f, 17.3f)
                curveTo(16f, 15.8f, 15.2f, 14.5f, 14f, 13.8f)
                close()
            }
            strokePath(strokeWidth = 1.8f) {
                moveTo(12f, 9f)
                verticalLineTo(17f)
            }
        }
    }

    val Battery: ImageVector by lazy {
        strokeIcon("VoltBattery") {
            strokePath {
                moveTo(4f, 7f)
                horizontalLineTo(17.5f)
                curveTo(18.6f, 7f, 19.5f, 7.9f, 19.5f, 9f)
                verticalLineTo(15f)
                curveTo(19.5f, 16.1f, 18.6f, 17f, 17.5f, 17f)
                horizontalLineTo(4f)
                curveTo(2.9f, 17f, 2f, 16.1f, 2f, 15f)
                verticalLineTo(9f)
                curveTo(2f, 7.9f, 2.9f, 7f, 4f, 7f)
                close()
                moveTo(22f, 10.5f)
                verticalLineTo(13.5f)
            }
            strokePath(strokeWidth = 1.8f) {
                moveTo(6f, 12f)
                horizontalLineTo(13.5f)
            }
        }
    }

    val Wifi: ImageVector by lazy {
        strokeIcon("VoltWifi") {
            strokePath {
                moveTo(2.8f, 8.8f)
                curveTo(7.9f, 4.4f, 16.1f, 4.4f, 21.2f, 8.8f)
                moveTo(6f, 12.2f)
                curveTo(9.4f, 9.2f, 14.6f, 9.2f, 18f, 12.2f)
                moveTo(9.2f, 15.6f)
                curveTo(10.8f, 14.2f, 13.2f, 14.2f, 14.8f, 15.6f)
            }
            fillPath {
                moveTo(12f, 19.6f)
                arcTo(1.2f, 1.2f, 0f, true, true, 12f, 17.2f)
                arcTo(1.2f, 1.2f, 0f, true, true, 12f, 19.6f)
                close()
            }
        }
    }

    val Monitor: ImageVector by lazy {
        strokeIcon("VoltMonitor") {
            strokePath {
                moveTo(4f, 4f)
                horizontalLineTo(20f)
                curveTo(21.1f, 4f, 22f, 4.9f, 22f, 6f)
                verticalLineTo(14.5f)
                curveTo(22f, 15.6f, 21.1f, 16.5f, 20f, 16.5f)
                horizontalLineTo(4f)
                curveTo(2.9f, 16.5f, 2f, 15.6f, 2f, 14.5f)
                verticalLineTo(6f)
                curveTo(2f, 4.9f, 2.9f, 4f, 4f, 4f)
                close()
                moveTo(8f, 20f)
                horizontalLineTo(16f)
                moveTo(12f, 16.5f)
                verticalLineTo(20f)
            }
        }
    }

    val HardDrive: ImageVector by lazy {
        strokeIcon("VoltHardDrive") {
            strokePath {
                moveTo(4.5f, 5f)
                horizontalLineTo(19.5f)
                lineTo(21.5f, 13f)
                verticalLineTo(18f)
                curveTo(21.5f, 19.1f, 20.6f, 20f, 19.5f, 20f)
                horizontalLineTo(4.5f)
                curveTo(3.4f, 20f, 2.5f, 19.1f, 2.5f, 18f)
                verticalLineTo(13f)
                close()
                moveTo(2.5f, 13f)
                horizontalLineTo(21.5f)
            }
            fillPath {
                moveTo(7f, 17.5f)
                arcTo(1f, 1f, 0f, true, true, 7f, 15.5f)
                arcTo(1f, 1f, 0f, true, true, 7f, 17.5f)
                close()
                moveTo(11f, 17.5f)
                arcTo(1f, 1f, 0f, true, true, 11f, 15.5f)
                arcTo(1f, 1f, 0f, true, true, 11f, 17.5f)
                close()
            }
        }
    }

    val Memory: ImageVector by lazy {
        strokeIcon("VoltMemory") {
            strokePath {
                moveTo(3.5f, 7f)
                horizontalLineTo(20.5f)
                curveTo(21.3f, 7f, 22f, 7.7f, 22f, 8.5f)
                verticalLineTo(15.5f)
                curveTo(22f, 16.3f, 21.3f, 17f, 20.5f, 17f)
                horizontalLineTo(3.5f)
                curveTo(2.7f, 17f, 2f, 16.3f, 2f, 15.5f)
                verticalLineTo(8.5f)
                curveTo(2f, 7.7f, 2.7f, 7f, 3.5f, 7f)
                close()
                moveTo(6.5f, 10f)
                verticalLineTo(14f)
                moveTo(10.2f, 10f)
                verticalLineTo(14f)
                moveTo(13.8f, 10f)
                verticalLineTo(14f)
                moveTo(17.5f, 10f)
                verticalLineTo(14f)
                moveTo(6f, 17f)
                verticalLineTo(19.5f)
                moveTo(12f, 17f)
                verticalLineTo(19.5f)
                moveTo(18f, 17f)
                verticalLineTo(19.5f)
            }
        }
    }

    val Pause: ImageVector by lazy {
        strokeIcon("VoltPause") {
            strokePath(strokeWidth = 2.2f) {
                moveTo(8.5f, 5.5f)
                verticalLineTo(18.5f)
                moveTo(15.5f, 5.5f)
                verticalLineTo(18.5f)
            }
        }
    }

    val Play: ImageVector by lazy {
        strokeIcon("VoltPlay") {
            strokePath {
                moveTo(7f, 5f)
                lineTo(18.5f, 12f)
                lineTo(7f, 19f)
                close()
            }
        }
    }

    val Sun: ImageVector by lazy {
        strokeIcon("VoltSun") {
            strokePath {
                moveTo(12f, 16f)
                arcTo(4f, 4f, 0f, true, true, 12f, 8f)
                arcTo(4f, 4f, 0f, true, true, 12f, 16f)
                close()
            }
            strokePath(strokeWidth = 1.7f) {
                moveTo(12f, 2.5f)
                verticalLineTo(4.5f)
                moveTo(12f, 19.5f)
                verticalLineTo(21.5f)
                moveTo(2.5f, 12f)
                horizontalLineTo(4.5f)
                moveTo(19.5f, 12f)
                horizontalLineTo(21.5f)
                moveTo(5.3f, 5.3f)
                lineTo(6.7f, 6.7f)
                moveTo(17.3f, 17.3f)
                lineTo(18.7f, 18.7f)
                moveTo(18.7f, 5.3f)
                lineTo(17.3f, 6.7f)
                moveTo(6.7f, 17.3f)
                lineTo(5.3f, 18.7f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        strokeIcon("VoltMoon") {
            strokePath {
                moveTo(20f, 14.5f)
                arcTo(8.38f, 8.38f, 0f, true, true, 9.5f, 4f)
                arcTo(7.5f, 7.5f, 0f, false, false, 20f, 14.5f)
                close()
            }
        }
    }

    val Refresh: ImageVector by lazy {
        strokeIcon("VoltRefresh") {
            strokePath {
                moveTo(20f, 11.5f)
                arcTo(8f, 8f, 0f, true, true, 17.6f, 6.3f)
                lineTo(20.5f, 9f)
                moveTo(20.5f, 4.2f)
                verticalLineTo(9f)
                horizontalLineTo(15.7f)
            }
        }
    }

    val ArrowUp: ImageVector by lazy {
        strokeIcon("VoltArrowUp") {
            strokePath {
                moveTo(12f, 19f)
                verticalLineTo(5f)
                moveTo(6.5f, 10.5f)
                lineTo(12f, 5f)
                lineTo(17.5f, 10.5f)
            }
        }
    }

    val ArrowDown: ImageVector by lazy {
        strokeIcon("VoltArrowDown") {
            strokePath {
                moveTo(12f, 5f)
                verticalLineTo(19f)
                moveTo(6.5f, 13.5f)
                lineTo(12f, 19f)
                lineTo(17.5f, 13.5f)
            }
        }
    }

    val Eye: ImageVector by lazy {
        strokeIcon("VoltEye") {
            strokePath {
                moveTo(2.5f, 12f)
                curveTo(4.8f, 7.2f, 8.2f, 5.5f, 12f, 5.5f)
                curveTo(15.8f, 5.5f, 19.2f, 7.2f, 21.5f, 12f)
                curveTo(19.2f, 16.8f, 15.8f, 18.5f, 12f, 18.5f)
                curveTo(8.2f, 18.5f, 4.8f, 16.8f, 2.5f, 12f)
                close()
                moveTo(12f, 14.8f)
                arcTo(2.8f, 2.8f, 0f, true, true, 12f, 9.2f)
                arcTo(2.8f, 2.8f, 0f, true, true, 12f, 14.8f)
                close()
            }
        }
    }

    val EyeOff: ImageVector by lazy {
        strokeIcon("VoltEyeOff") {
            strokePath {
                moveTo(4f, 4f)
                lineTo(20f, 20f)
                moveTo(9.8f, 5.8f)
                curveTo(10.5f, 5.6f, 11.2f, 5.5f, 12f, 5.5f)
                curveTo(15.8f, 5.5f, 19.2f, 7.2f, 21.5f, 12f)
                curveTo(20.6f, 13.9f, 19.4f, 15.4f, 18f, 16.5f)
                moveTo(6.2f, 7.6f)
                curveTo(4.7f, 8.7f, 3.4f, 10.2f, 2.5f, 12f)
                curveTo(4.8f, 16.8f, 8.2f, 18.5f, 12f, 18.5f)
                curveTo(13.2f, 18.5f, 14.3f, 18.3f, 15.3f, 17.9f)
                moveTo(10f, 10.2f)
                curveTo(9.3f, 11f, 9.2f, 12.2f, 9.8f, 13.2f)
                curveTo(10.4f, 14.2f, 11.7f, 14.7f, 12.8f, 14.3f)
            }
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("VoltCheck") {
            strokePath(strokeWidth = 2.3f) {
                moveTo(5f, 12.5f)
                lineTo(9.8f, 17.2f)
                lineTo(19f, 7f)
            }
        }
    }

    val Bell: ImageVector by lazy {
        strokeIcon("VoltBell") {
            strokePath {
                moveTo(6f, 9.5f)
                curveTo(6f, 6.2f, 8.7f, 3.5f, 12f, 3.5f)
                curveTo(15.3f, 3.5f, 18f, 6.2f, 18f, 9.5f)
                verticalLineTo(14.5f)
                lineTo(20f, 17f)
                horizontalLineTo(4f)
                lineTo(6f, 14.5f)
                close()
                moveTo(10f, 19.5f)
                curveTo(10.5f, 20.4f, 11.2f, 20.8f, 12f, 20.8f)
                curveTo(12.8f, 20.8f, 13.5f, 20.4f, 14f, 19.5f)
            }
        }
    }

    val Info: ImageVector by lazy {
        strokeIcon("VoltInfo") {
            strokePath {
                moveTo(12f, 21f)
                arcTo(9f, 9f, 0f, true, true, 12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 12f, 21f)
                close()
                moveTo(12f, 11.2f)
                verticalLineTo(16.2f)
            }
            fillPath {
                moveTo(12f, 8.8f)
                arcTo(1f, 1f, 0f, true, true, 12f, 6.8f)
                arcTo(1f, 1f, 0f, true, true, 12f, 8.8f)
                close()
            }
        }
    }

    val Sliders: ImageVector by lazy {
        strokeIcon("VoltSliders") {
            strokePath {
                moveTo(4f, 7f)
                horizontalLineTo(9f)
                moveTo(13f, 7f)
                horizontalLineTo(20f)
                moveTo(11f, 9f)
                arcTo(2f, 2f, 0f, true, true, 11f, 5f)
                arcTo(2f, 2f, 0f, true, true, 11f, 9f)
                close()
                moveTo(4f, 17f)
                horizontalLineTo(12f)
                moveTo(16f, 17f)
                horizontalLineTo(20f)
                moveTo(14f, 19f)
                arcTo(2f, 2f, 0f, true, true, 14f, 15f)
                arcTo(2f, 2f, 0f, true, true, 14f, 19f)
                close()
            }
        }
    }

    val RotateCcw: ImageVector by lazy {
        strokeIcon("VoltRotateCcw") {
            strokePath {
                moveTo(4f, 12f)
                arcTo(8f, 8f, 0f, true, false, 6.3f, 6.3f)
                lineTo(3.5f, 9f)
                moveTo(3.5f, 4.2f)
                verticalLineTo(9f)
                horizontalLineTo(8.3f)
            }
        }
    }

    val Globe: ImageVector by lazy {
        strokeIcon("VoltGlobe") {
            strokePath(strokeWidth = 1.75f) {
                moveTo(12f, 21f)
                arcTo(9f, 9f, 0f, true, true, 12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 12f, 21f)
                close()
                moveTo(3f, 12f)
                horizontalLineTo(21f)
                moveTo(12f, 3f)
                arcTo(4f, 9f, 0f, false, false, 12f, 21f)
                arcTo(4f, 9f, 0f, false, false, 12f, 3f)
                close()
            }
        }
    }
}
