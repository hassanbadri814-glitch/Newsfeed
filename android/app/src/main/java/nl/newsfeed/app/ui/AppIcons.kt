package nl.newsfeed.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight zero-dependency vector icons replacing material-icons-extended
 * (saves ~30+ MB of unminified DEX bytecode).
 */
object AppIcons {
    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()

    private fun ImageVector.Builder.strokePath(d: String) = path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.9f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ) { parsePath(d) }

    private fun ImageVector.Builder.fillPath(d: String) = path(
        fill = SolidColor(Color.Black),
    ) { parsePath(d) }

    private val pathTokenRegex = Regex("[MLHVCSQTAZmlhvcsqtaz]|-?\\d*\\.?\\d+")

    private fun androidx.compose.ui.graphics.vector.PathBuilder.parsePath(d: String) {
        val tokens = pathTokenRegex.findAll(d).map { it.value }.toList()
        var i = 0
        var cmd = ' '
        while (i < tokens.size) {
            val t = tokens[i]
            if (t.length == 1 && t[0].isLetter()) {
                cmd = t[0]
                i++
            }
            when (cmd) {
                'M' -> { moveTo(tokens[i].toFloat(), tokens[i + 1].toFloat()); i += 2; cmd = 'L' }
                'm' -> { moveToRelative(tokens[i].toFloat(), tokens[i + 1].toFloat()); i += 2; cmd = 'l' }
                'L' -> { lineTo(tokens[i].toFloat(), tokens[i + 1].toFloat()); i += 2 }
                'l' -> { lineToRelative(tokens[i].toFloat(), tokens[i + 1].toFloat()); i += 2 }
                'H' -> { horizontalLineTo(tokens[i].toFloat()); i += 1 }
                'h' -> { horizontalLineToRelative(tokens[i].toFloat()); i += 1 }
                'V' -> { verticalLineTo(tokens[i].toFloat()); i += 1 }
                'v' -> { verticalLineToRelative(tokens[i].toFloat()); i += 1 }
                'C' -> {
                    curveTo(
                        tokens[i].toFloat(), tokens[i + 1].toFloat(),
                        tokens[i + 2].toFloat(), tokens[i + 3].toFloat(),
                        tokens[i + 4].toFloat(), tokens[i + 5].toFloat(),
                    )
                    i += 6
                }
                'c' -> {
                    curveToRelative(
                        tokens[i].toFloat(), tokens[i + 1].toFloat(),
                        tokens[i + 2].toFloat(), tokens[i + 3].toFloat(),
                        tokens[i + 4].toFloat(), tokens[i + 5].toFloat(),
                    )
                    i += 6
                }
                'Z', 'z' -> close()
                else -> i++
            }
        }
    }

    val Newspaper: ImageVector by lazy {
        icon("Newspaper") {
            strokePath("M4 5 H18 V19 H5 C4.45 19 4 18.55 4 18 Z")
            strokePath("M18 9 H20 V18 C20 18.55 19.55 19 19 19 H18")
            strokePath("M7.5 9 H14.5")
            strokePath("M7.5 12.5 H14.5")
            strokePath("M7.5 15.8 H11.5")
        }
    }

    val Map: ImageVector by lazy {
        icon("Map") {
            strokePath("M3 6.5 L9 4 L15 6.5 L21 4 V17.5 L15 20 L9 17.5 L3 20 Z")
            strokePath("M9 4 V17.5")
            strokePath("M15 6.5 V20")
        }
    }

    val Bookmarks: ImageVector by lazy {
        icon("Bookmarks") {
            strokePath("M6 6 H15 V20 L10.5 17 L6 20 Z")
            strokePath("M9 6 V4 H18 V17")
        }
    }

    val Bookmark: ImageVector by lazy {
        icon("Bookmark") {
            fillPath("M6 4 H18 V20 L12 16 L6 20 Z")
        }
    }

    val BookmarkBorder: ImageVector by lazy {
        icon("BookmarkBorder") {
            strokePath("M6 4 H18 V20 L12 16 L6 20 Z")
        }
    }

    val Search: ImageVector by lazy {
        icon("Search") {
            strokePath("M11 4 C14.87 4 18 7.13 18 11 C18 14.87 14.87 18 11 18 C7.13 18 4 14.87 4 11 C4 7.13 7.13 4 11 4 Z")
            strokePath("M16.2 16.2 L20.5 20.5")
        }
    }

    val Tune: ImageVector by lazy {
        icon("Tune") {
            strokePath("M4 7 H13 M17 7 H20")
            strokePath("M15 5 C16.1 5 17 5.9 17 7 C17 8.1 16.1 9 15 9 C13.9 9 13 8.1 13 7 C13 5.9 13.9 5 15 5 Z")
            strokePath("M4 17 H7 M11 17 H20")
            strokePath("M9 15 C10.1 15 11 15.9 11 17 C11 18.1 10.1 19 9 19 C7.9 19 7 18.1 7 17 C7 15.9 7.9 15 9 15 Z")
        }
    }

    val ArrowBack: ImageVector by lazy {
        icon("ArrowBack") {
            strokePath("M19 12 H5")
            strokePath("M11 6 L5 12 L11 18")
        }
    }

    val Share: ImageVector by lazy {
        icon("Share") {
            strokePath("M18 5 C19.1 5 20 5.9 20 7 C20 8.1 19.1 9 18 9 C16.9 9 16 8.1 16 7 C16 5.9 16.9 5 18 5 Z")
            strokePath("M6 10 C7.1 10 8 10.9 8 12 C8 13.1 7.1 14 6 14 C4.9 14 4 13.1 4 12 C4 10.9 4.9 10 6 10 Z")
            strokePath("M18 15 C19.1 15 20 15.9 20 17 C20 18.1 19.1 19 18 19 C16.9 19 16 18.1 16 17 C16 15.9 16.9 15 18 15 Z")
            strokePath("M7.8 11 L16.2 7.8")
            strokePath("M7.8 13 L16.2 16.2")
        }
    }

    val Translate: ImageVector by lazy {
        icon("Translate") {
            strokePath("M4 7 H13")
            strokePath("M8.5 5 V7")
            strokePath("M11.5 7 C10.5 10.5 8 13.5 5 15")
            strokePath("M6.5 9.5 C8 11.5 9.5 13 11.5 14")
            strokePath("M13.5 19 L16.8 11 L20 19")
            strokePath("M14.7 16.5 H18.8")
        }
    }

    val Layers: ImageVector by lazy {
        icon("Layers") {
            strokePath("M12 4 L21 9 L12 14 L3 9 Z")
            strokePath("M3 13 L12 18 L21 13")
            strokePath("M3 17 L12 22 L21 17")
        }
    }

    val Compass: ImageVector by lazy {
        icon("Compass") {
            strokePath("M12 3 C16.97 3 21 7.03 21 12 C21 16.97 16.97 21 12 21 C7.03 21 3 16.97 3 12 C3 7.03 7.03 3 12 3 Z")
            strokePath("M15.5 8.5 L13.5 13.5 L8.5 15.5 L10.5 10.5 Z")
        }
    }

    val Cube3d: ImageVector by lazy {
        icon("Cube3d") {
            strokePath("M12 3 L20 7.5 V16.5 L12 21 L4 16.5 V7.5 Z")
            strokePath("M12 12 L20 7.5")
            strokePath("M12 12 L4 7.5")
            strokePath("M12 12 V21")
        }
    }

    val Flame: ImageVector by lazy {
        icon("Flame") {
            strokePath("M12 3 C14.5 6.5 18 9.2 18 14 C18 17.5 15.3 20.5 12 20.5 C8.7 20.5 6 17.5 6 14 C6 11.4 7.4 9.5 8.8 8.3 C8.8 10 9.8 11 10.8 11 C10.4 8.2 11.2 5.4 12 3 Z")
        }
    }

    val Timeline: ImageVector by lazy {
        icon("Timeline") {
            strokePath("M12 3 C16.97 3 21 7.03 21 12 C21 16.97 16.97 21 12 21 C7.03 21 3 16.97 3 12 C3 7.03 7.03 3 12 3 Z")
            strokePath("M12 7.5 V12 L15.5 14")
        }
    }

    val Play: ImageVector by lazy {
        icon("Play") {
            fillPath("M8 5 L19 12 L8 19 Z")
        }
    }

    val Pause: ImageVector by lazy {
        icon("Pause") {
            fillPath("M7 5 H10.5 V19 H7 Z")
            fillPath("M13.5 5 H17 V19 H13.5 Z")
        }
    }

    val Refresh: ImageVector by lazy {
        icon("Refresh") {
            strokePath("M20 12 C20 16.42 16.42 20 12 20 C7.58 20 4 16.42 4 12 C4 7.58 7.58 4 12 4 C14.8 4 17.26 5.44 18.69 7.62")
            strokePath("M19 3.5 V8 H14.5")
        }
    }

    val Copy: ImageVector by lazy {
        icon("Copy") {
            strokePath("M9 9 H19 V20 H9 Z")
            strokePath("M5 15 V4 H15")
        }
    }

    val Moon: ImageVector by lazy {
        icon("Moon") {
            strokePath("M20 14.5 C18.5 18.2 14.7 20.5 10.6 19.9 C6.5 19.3 3.5 15.8 3.6 11.7 C3.7 7.6 6.8 4.2 10.9 3.8 C9.1 5.9 8.7 9 10.2 11.5 C11.7 14 14.8 15.2 17.6 14.4 Z")
        }
    }

    val ListFeed: ImageVector by lazy {
        icon("ListFeed") {
            strokePath("M8 6 H20")
            strokePath("M8 12 H20")
            strokePath("M8 18 H20")
            strokePath("M4 6 H4.1")
            strokePath("M4 12 H4.1")
            strokePath("M4 18 H4.1")
        }
    }

    val Target: ImageVector by lazy {
        icon("Target") {
            strokePath("M12 3 C16.97 3 21 7.03 21 12 C21 16.97 16.97 21 12 21 C7.03 21 3 16.97 3 12 C3 7.03 7.03 3 12 3 Z")
            strokePath("M12 8 C14.21 8 16 9.79 16 12 C16 14.21 14.21 16 12 16 C9.79 16 8 14.21 8 12 C8 9.79 9.79 8 12 8 Z")
            fillPath("M12 10.7 C12.72 10.7 13.3 11.28 13.3 12 C13.3 12.72 12.72 13.3 12 13.3 C11.28 13.3 10.7 12.72 10.7 12 C10.7 11.28 11.28 10.7 12 10.7 Z")
        }
    }

    val Ruler: ImageVector by lazy {
        icon("Ruler") {
            strokePath("M3 17 L17 3 L21 7 L7 21 Z")
            strokePath("M9 11 L11 13")
            strokePath("M12 8 L14 10")
            strokePath("M6 14 L8 16")
        }
    }

    val Close: ImageVector by lazy {
        icon("Close") {
            strokePath("M6 6 L18 18")
            strokePath("M18 6 L6 18")
        }
    }

    val ShieldCheck: ImageVector by lazy {
        icon("ShieldCheck") {
            strokePath("M12 3 L19 6 V11 C19 15.8 16 19.6 12 21 C8 19.6 5 15.8 5 11 V6 Z")
            strokePath("M8.8 12.2 L11 14.4 L15.4 9.8")
        }
    }
}

