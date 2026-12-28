package nl.newsfeed.app.ui.map

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import org.maplibre.android.maps.Style

/**
 * Generates crisp Liveuamap-style tactical map icons on-device via Canvas so MapLibre
 * renders meaningful military symbols (missiles, drones, artillery, offensives, defense,
 * maritime, diplomacy, humanitarian, DeepState units) with zero external downloads.
 */
object MapTacticalIcons {
    fun registerAll(style: Style) {
        val specs = listOf(
            "icon-airstrike" to "#EF4444",
            "icon-drone" to "#F59E0B",
            "icon-shelling" to "#F97316",
            "icon-offensive" to "#EAB308",
            "icon-defense" to "#0284C7",
            "icon-maritime" to "#0EA5E9",
            "icon-diplomacy" to "#10B981",
            "icon-humanitarian" to "#A855F7",
            "icon-news" to "#475569",
            "icon-unit" to "#991B1B",
        )
        for ((id, hex) in specs) {
            if (style.getImage(id) == null) {
                style.addImage(id, createIconBitmap(id, Color.parseColor(hex)))
            }
        }
    }

    private fun createIconBitmap(id: String, bgColor: Int): Bitmap {
        val size = if (id == "icon-unit") 40 else 64
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor; style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = if (id == "icon-unit") 3f else 4f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val glyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val glyphStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 3.6f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        if (id == "icon-unit") {
            // Sharp diamond military unit symbol (like NATO / DeepState tactical markers)
            val d = Path().apply {
                moveTo(cx, 5f)
                lineTo(size - 5f, cy)
                lineTo(cx, size - 5f)
                lineTo(5f, cy)
                close()
            }
            c.drawPath(d, fill)
            c.drawPath(d, stroke)
            c.drawCircle(cx, cy, 4f, glyph)
            return bmp
        }

        // Circular badge with dark crisp rim
        val radius = size * 0.43f
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CC05080F"); style = Paint.Style.FILL }
        c.drawCircle(cx, cy, radius + 3.5f, rim)
        c.drawCircle(cx, cy, radius, fill)
        c.drawCircle(cx, cy, radius, stroke)

        when (id) {
            "icon-airstrike" -> {
                // Rocket / missile silhouette tilted NE
                val p = Path().apply {
                    moveTo(cx + 12f, cy - 12f)
                    lineTo(cx + 3f, cy - 1f)
                    lineTo(cx - 10f, cy + 4f)
                    lineTo(cx - 4f, cy + 10f)
                    lineTo(cx + 1f, cy - 3f)
                    close()
                }
                c.drawPath(p, glyph)
                c.drawLine(cx - 12f, cy + 12f, cx - 6f, cy + 6f, glyphStroke)
            }
            "icon-drone" -> {
                // Quadcopter X-frame
                c.drawLine(cx - 10f, cy - 10f, cx + 10f, cy + 10f, glyphStroke)
                c.drawLine(cx - 10f, cy + 10f, cx + 10f, cy - 10f, glyphStroke)
                c.drawCircle(cx, cy, 5f, glyph)
                c.drawCircle(cx - 10f, cy - 10f, 3.2f, glyph)
                c.drawCircle(cx + 10f, cy - 10f, 3.2f, glyph)
                c.drawCircle(cx - 10f, cy + 10f, 3.2f, glyph)
                c.drawCircle(cx + 10f, cy + 10f, 3.2f, glyph)
            }
            "icon-shelling" -> {
                // Starburst explosion
                val burst = Path()
                for (i in 0 until 16) {
                    val r = if (i % 2 == 0) 14f else 6.5f
                    val angle = Math.toRadians(i * 22.5 - 90.0)
                    val x = (cx + r * kotlin.math.cos(angle)).toFloat()
                    val y = (cy + r * kotlin.math.sin(angle)).toFloat()
                    if (i == 0) burst.moveTo(x, y) else burst.lineTo(x, y)
                }
                burst.close()
                c.drawPath(burst, glyph)
            }
            "icon-offensive" -> {
                // Bold directional attack chevron arrow
                val arrow = Path().apply {
                    moveTo(cx - 11f, cy + 8f)
                    lineTo(cx + 10f, cy - 10f)
                }
                c.drawPath(arrow, glyphStroke)
                val head = Path().apply {
                    moveTo(cx + 12f, cy - 12f)
                    lineTo(cx + 1f, cy - 11f)
                    lineTo(cx + 11f, cy - 1f)
                    close()
                }
                c.drawPath(head, glyph)
            }
            "icon-defense" -> {
                // Air-defense shield
                val shield = Path().apply {
                    moveTo(cx, cy - 13f)
                    lineTo(cx + 11f, cy - 8f)
                    lineTo(cx + 9f, cy + 4f)
                    lineTo(cx, cy + 14f)
                    lineTo(cx - 9f, cy + 4f)
                    lineTo(cx - 11f, cy - 8f)
                    close()
                }
                c.drawPath(shield, glyphStroke)
                c.drawCircle(cx, cy, 3.5f, glyph)
            }
            "icon-maritime" -> {
                // Anchor symbol
                c.drawCircle(cx, cy - 8f, 3.5f, glyphStroke)
                c.drawLine(cx, cy - 4f, cx, cy + 11f, glyphStroke)
                c.drawLine(cx - 8f, cy, cx + 8f, cy, glyphStroke)
                val arc = Path().apply {
                    moveTo(cx - 10f, cy + 5f)
                    quadTo(cx, cy + 16f, cx + 10f, cy + 5f)
                }
                c.drawPath(arc, glyphStroke)
            }
            "icon-diplomacy" -> {
                // Balanced peace / summit dot-ring
                c.drawCircle(cx, cy, 10f, glyphStroke)
                c.drawLine(cx, cy - 10f, cx, cy + 10f, glyphStroke)
                c.drawLine(cx, cy, cx - 7f, cy + 7f, glyphStroke)
                c.drawLine(cx, cy, cx + 7f, cy + 7f, glyphStroke)
            }
            "icon-humanitarian" -> {
                // Medical cross
                c.drawRect(cx - 4f, cy - 12f, cx + 4f, cy + 12f, glyph)
                c.drawRect(cx - 12f, cy - 4f, cx + 12f, cy + 4f, glyph)
            }
            else -> {
                c.drawCircle(cx, cy, 6.5f, glyph)
            }
        }
        return bmp
    }
}
