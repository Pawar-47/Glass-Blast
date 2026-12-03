package com.glassblast.app.ui.glass

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.glassblast.app.ui.theme.GlassFamily
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.glass.GlassMaterial

/**
 * The optical glass renderer.
 *
 * A block is never a flat fill. Every cell is drawn in the four layers the design system
 * specifies, in this order:
 *
 * 1. a coloured ambient shadow beneath the pane, so it sits proud of the board tray;
 * 2. a translucent tinted body graded from the family's base tone to its deep refracted
 *    tone, which is what reads as *thickness* rather than paint;
 * 3. a specular rim — bright on the top and left, dark on the bottom — the single most
 *    important cue that separates glass from plastic;
 * 4. an internal caustic sheen sweeping across the diagonal, the light that appears to pass
 *    through the material rather than bounce off it.
 *
 * Material variants then add their own layer on top of the same base, which is why six
 * colours and five materials share one implementation instead of nine-nine special cases.
 *
 * Everything is expressed in a [GlassFamily] plus a handful of numbers, so the same code
 * draws the board, the dock, the home-screen emblem and the pause sheet.
 */
object GlassSurface {

    const val BodyAlpha: Float = 0.88f
    const val ShadowAlpha: Float = 0.24f
    const val RimLight: Float = 0.85f
    const val RimDark: Float = 0.24f
    const val SheenAlpha: Float = 0.48f

    /**
     * Draws one glass cell.
     *
     * @param topLeft screen position of the cell's bounding box
     * @param size cell size in pixels
     * @param radius corner radius in pixels
     * @param family the three-tone glass family
     * @param material the glass material, which adds its own overlay
     * @param crackLevel 0..2, drawn as fracture lines
     * @param alpha overall multiplier, used for the drag preview and fades
     * @param glow optional emphasis, e.g. a line about to clear
     */
    fun DrawScope.paintCell(
        topLeft: Offset,
        size: Size,
        radius: Float,
        family: GlassFamily,
        material: GlassMaterial = GlassMaterial.NORMAL,
        crackLevel: Int = 0,
        alpha: Float = 1f,
        glow: Boolean = false,
        facet: FacetStyle? = null,
        showFacet: Boolean = true,
    ) {
        if (size.width <= 0f || size.height <= 0f) return
        val corner = CornerRadius(radius, radius)
        val inset = size.width * 0.02f

        // 1. Coloured ambient shadow: the pane floats above the tray.
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(
                    family.deep.copy(alpha = ShadowAlpha * alpha),
                    Color.Transparent,
                ),
                startY = topLeft.y + size.height * 0.2f,
                endY = topLeft.y + size.height + size.height * 0.28f,
            ),
            topLeft = Offset(topLeft.x, topLeft.y + size.height * 0.16f),
            size = Size(size.width, size.height * 0.98f),
            cornerRadius = corner,
        )

        // 2. The jewel's own glow, so the pane sits in its colour rather than on it.
        drawRoundRect(
            color = family.edge.copy(alpha = 0.26f * alpha),
            topLeft = topLeft - Offset(inset * 2f, inset * 2f),
            size = Size(size.width + inset * 4f, size.height + inset * 4f),
            cornerRadius = CornerRadius(radius + inset, radius + inset),
        )

        // 3. The translucent body: the export's 155° gradient from the family's lit top,
        // through its saturated middle, to its deep refracted tone.
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    family.base.copy(alpha = BodyAlpha * alpha),
                    family.edge.copy(alpha = BodyAlpha * 0.92f * alpha),
                    family.deep.copy(alpha = BodyAlpha * alpha),
                ),
                start = topLeft,
                end = Offset(topLeft.x + size.width * 0.42f, topLeft.y + size.height),
            ),
            topLeft = topLeft,
            size = size,
            cornerRadius = corner,
        )

        // 4. The 4-quadrant pyramid bevel: a lit top-left face, a shadowed bottom-right,
        // which is the cue that reads as a cut stone rather than a painted tile.
        drawRoundRect(
            brush = Brush.sweepGradient(
                0.00f to Color.White.copy(alpha = 0.58f * alpha),
                0.24f to Color.White.copy(alpha = 0.58f * alpha),
                0.25f to Color.Black.copy(alpha = 0.22f * alpha),
                0.49f to Color.Black.copy(alpha = 0.22f * alpha),
                0.50f to Color.Black.copy(alpha = 0.44f * alpha),
                0.74f to Color.Black.copy(alpha = 0.44f * alpha),
                0.75f to Color.White.copy(alpha = 0.26f * alpha),
                0.99f to Color.White.copy(alpha = 0.26f * alpha),
                center = Offset(topLeft.x + size.width / 2f, topLeft.y + size.height / 2f),
            ),
            topLeft = topLeft,
            size = size,
            cornerRadius = corner,
        )

        // 5. The raised inner gem table: inset 19%, its own hairline, and the specular
        // gleam at its top-left corner.
        val innerInset = size.width * 0.19f
        val innerSize = Size(size.width - innerInset * 2f, size.height - innerInset * 2f)
        if (innerSize.width > 1f && innerSize.height > 1f) {
            val innerTopLeft = Offset(topLeft.x + innerInset, topLeft.y + innerInset)
            val innerRadius = CornerRadius(radius * 0.5f, radius * 0.5f)
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.34f * alpha),
                        Color.White.copy(alpha = 0.05f * alpha),
                        Color.Black.copy(alpha = 0.16f * alpha),
                    ),
                    start = innerTopLeft,
                    end = Offset(
                        innerTopLeft.x + innerSize.width,
                        innerTopLeft.y + innerSize.height,
                    ),
                ),
                topLeft = innerTopLeft,
                size = innerSize,
                cornerRadius = innerRadius,
            )
            val gleam = Offset(
                innerTopLeft.x + innerSize.width * 0.18f,
                innerTopLeft.y + innerSize.height * 0.18f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.78f * alpha),
                        Color.White.copy(alpha = 0f),
                    ),
                    center = gleam,
                    radius = innerSize.minDimension * 0.44f,
                ),
                radius = innerSize.minDimension * 0.44f,
                center = gleam,
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.72f * alpha),
                topLeft = innerTopLeft,
                size = innerSize,
                cornerRadius = innerRadius,
                style = Stroke(width = 1f),
            )
        }

        // 6. The specular rim: near-white on the top and left, dimmer below and to the
        // right, which is what makes the pane read as a bevelled gem.
        val rim = (size.minDimension * 0.05f).coerceIn(1.5f, 4f)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.88f * RimLight * alpha),
                    Color.White.copy(alpha = 0.55f * alpha),
                    Color.White.copy(alpha = 0.30f * alpha),
                ),
                start = topLeft,
                end = Offset(topLeft.x + size.width, topLeft.y + size.height),
            ),
            topLeft = topLeft + Offset(rim / 2f, rim / 2f),
            size = Size(size.width - rim, size.height - rim),
            cornerRadius = corner,
            style = Stroke(width = rim),
        )

        // 7. Thickness: an inner shadow along the bottom and right edges, so the pane reads
        // as a solid slab of glass rather than a film of colour stretched over a cell.
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.26f * alpha),
                ),
                start = Offset(topLeft.x, topLeft.y + size.height * 0.45f),
                end = Offset(topLeft.x + size.width, topLeft.y + size.height),
            ),
            topLeft = topLeft + Offset(rim, rim),
            size = Size(size.width - rim * 2f, size.height - rim * 2f),
            cornerRadius = corner,
        )

        // Material layer.
        when (material) {
            GlassMaterial.REINFORCED -> drawReinforcement(topLeft, size, corner, alpha)
            GlassMaterial.FROSTED -> drawFrost(topLeft, size, corner, alpha, inset)
            GlassMaterial.PRISM -> drawPrism(topLeft, size, corner, alpha)
            GlassMaterial.EXPLOSIVE -> drawExplosiveCore(topLeft, size, alpha)
            GlassMaterial.NORMAL -> Unit
        }

        // Crack lines last, so they read as damage to the whole block.
        if (crackLevel > 0) {
            drawCracks(topLeft, size, crackLevel, alpha)
        }

        if (glow) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.55f * alpha),
                topLeft = topLeft,
                size = size,
                cornerRadius = corner,
                style = Stroke(width = rim * 1.4f),
            )
        }

        if (showFacet && facet != null) {
            drawFacet(facet, topLeft, size, alpha)
        }
    }

    // --- material layers ---------------------------------------------------------

    /** Double-tempered frame: a dark inner bevel that reads as a second pane of glass. */
    private fun DrawScope.drawReinforcement(
        topLeft: Offset,
        size: Size,
        corner: CornerRadius,
        alpha: Float,
    ) {
        val insetX = size.width * 0.13f
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.30f * alpha),
            topLeft = topLeft + Offset(insetX, insetX),
            size = Size(size.width - insetX * 2, size.height - insetX * 2),
            cornerRadius = CornerRadius(corner.x * 0.6f, corner.y * 0.6f),
            style = Stroke(width = (size.minDimension * 0.06f).coerceAtLeast(1.5f)),
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.28f * alpha),
            topLeft = topLeft + Offset(insetX * 0.75f, insetX * 0.75f),
            size = Size(size.width - insetX * 1.5f, size.height - insetX * 1.5f),
            cornerRadius = CornerRadius(corner.x * 0.5f, corner.y * 0.5f),
            style = Stroke(width = 1f),
        )
    }

    /** Etched matte pane: frosted glass scatters light instead of transmitting it. */
    private fun DrawScope.drawFrost(
        topLeft: Offset,
        size: Size,
        corner: CornerRadius,
        alpha: Float,
        inset: Float,
    ) {
        drawRoundRect(
            color = Color(0xFFDBE4E9).copy(alpha = 0.62f * alpha),
            topLeft = topLeft,
            size = size,
            cornerRadius = corner,
        )
        // Etched scoring lines: a texture that survives without any bitmap asset.
        val step = size.width / 6f
        var y = topLeft.y + step
        while (y < topLeft.y + size.height - inset) {
            drawLine(
                color = Color.White.copy(alpha = 0.16f * alpha),
                start = Offset(topLeft.x + inset * 2, y),
                end = Offset(topLeft.x + size.width - inset * 2, y),
                strokeWidth = 1f,
            )
            y += step
        }
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f * alpha),
            topLeft = topLeft,
            size = size,
            cornerRadius = corner,
            style = Stroke(width = 1f),
        )
    }

    /** Prism: a conic spectrum turning inside the block. */
    private fun DrawScope.drawPrism(
        topLeft: Offset,
        size: Size,
        corner: CornerRadius,
        alpha: Float,
    ) {
        drawRoundRect(
            brush = Brush.sweepGradient(
                colors = listOf(
                    Color(0x66F43F5E),
                    Color(0x66FBBF24),
                    Color(0x666EE7B7),
                    Color(0x6667E8F9),
                    Color(0x66A78BFA),
                    Color(0x66F43F5E),
                ),
                center = Offset(topLeft.x + size.width / 2f, topLeft.y + size.height / 2f),
            ),
            topLeft = topLeft,
            size = size,
            cornerRadius = corner,
        )
        val centre = Offset(topLeft.x + size.width / 2f, topLeft.y + size.height / 2f)
        val r = size.minDimension * 0.28f
        val path = Path().apply {
            moveTo(centre.x, centre.y - r)
            lineTo(centre.x + r * 0.9f, centre.y)
            lineTo(centre.x, centre.y + r)
            lineTo(centre.x - r * 0.9f, centre.y)
            close()
        }
        drawPath(path, Color.White.copy(alpha = 0.55f * alpha), style = Stroke(width = 1.5f))
    }

    /** Explosive: a hot core with a soft radial bloom. */
    private fun DrawScope.drawExplosiveCore(
        topLeft: Offset,
        size: Size,
        alpha: Float,
    ) {
        val centre = Offset(topLeft.x + size.width / 2f, topLeft.y + size.height / 2f)
        val radius = size.minDimension * 0.44f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF3C4).copy(alpha = 0.9f * alpha),
                    Color(0xFFF59E0B).copy(alpha = 0.55f * alpha),
                    Color.Transparent,
                ),
                center = centre,
                radius = radius,
            ),
            radius = radius,
            center = centre,
        )
        val spike = size.minDimension * 0.18f
        repeat(8) { index ->
            rotate(degrees = index * 45f, pivot = centre) {
                drawLine(
                    color = Color(0xFFFFF7D6).copy(alpha = 0.8f * alpha),
                    start = Offset(centre.x, centre.y - spike * 0.4f),
                    end = Offset(centre.x, centre.y - spike),
                    strokeWidth = 2f,
                    cap = StrokeCap.Round,
                )
            }
        }
        drawCircle(
            color = Color(0xFFFFFBEB).copy(alpha = 0.92f * alpha),
            radius = size.minDimension * 0.09f,
            center = centre,
        )
    }

    /** Impact fractures. More levels add more radiating cracks. */
    private fun DrawScope.drawCracks(
        topLeft: Offset,
        size: Size,
        level: Int,
        alpha: Float,
    ) {
        val centre = Offset(topLeft.x + size.width * 0.46f, topLeft.y + size.height * 0.44f)
        val reach = size.minDimension * 0.52f
        val directions = if (level >= 2) 5 else 3
        for (i in 0 until directions) {
            val angle = (-140f + i * (280f / (directions - 1).coerceAtLeast(1)))
            val path = Path()
            path.moveTo(centre.x, centre.y)
            var x = centre.x
            var y = centre.y
            var step = 0
            val segments = if (level >= 2) 4 else 3
            while (step < segments) {
                val progress = (step + 1f) / segments
                val jitter = if (step % 2 == 0) 1f else -0.75f
                val radians = Math.toRadians(angle.toDouble())
                x = centre.x + (reach * progress * kotlin.math.cos(radians)).toFloat() +
                    jitter * size.width * 0.05f
                y = centre.y + (reach * progress * kotlin.math.sin(radians)).toFloat() +
                    jitter * size.height * 0.05f
                path.lineTo(x, y)
                step++
            }
            drawPath(
                path = path,
                color = Color.White.copy(alpha = 0.72f * alpha),
                style = Stroke(
                    width = (size.minDimension * 0.022f).coerceAtLeast(1f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
        if (level >= 2) {
            drawCircle(
                color = Color.White.copy(alpha = 0.42f * alpha),
                radius = size.minDimension * 0.16f,
                center = centre,
                style = Stroke(width = 1.2f),
            )
        }
    }

    /** The accessibility facet glyph. Colour is never the only signal. */
    private fun DrawScope.drawFacet(
        facet: FacetStyle,
        topLeft: Offset,
        size: Size,
        alpha: Float,
    ) {
        val centre = Offset(topLeft.x + size.width / 2f, topLeft.y + size.height / 2f)
        val r = size.minDimension * 0.13f
        val stroke = Stroke(
            width = (size.minDimension * 0.03f).coerceAtLeast(1f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        val ink = Color.White.copy(alpha = 0.82f * alpha)

        when (facet) {
            FacetStyle.DIAMOND -> {
                val path = Path().apply {
                    moveTo(centre.x, centre.y - r)
                    lineTo(centre.x + r, centre.y)
                    lineTo(centre.x, centre.y + r)
                    lineTo(centre.x - r, centre.y)
                    close()
                }
                drawPath(path, ink, style = stroke)
            }
            FacetStyle.FILLED_DOT -> drawCircle(ink, radius = r * 0.55f, center = centre)
            FacetStyle.ROUNDED_SQUARE -> drawRoundRect(
                color = ink,
                topLeft = Offset(centre.x - r * 0.8f, centre.y - r * 0.8f),
                size = Size(r * 1.6f, r * 1.6f),
                cornerRadius = CornerRadius(r * 0.4f, r * 0.4f),
                style = stroke,
            )
            FacetStyle.TRIANGLE -> {
                val path = Path().apply {
                    moveTo(centre.x, centre.y - r)
                    lineTo(centre.x + r, centre.y + r * 0.8f)
                    lineTo(centre.x - r, centre.y + r * 0.8f)
                    close()
                }
                drawPath(path, ink, style = stroke)
            }
            FacetStyle.HOLLOW_SQUARE -> drawRect(
                color = ink,
                topLeft = Offset(centre.x - r * 0.8f, centre.y - r * 0.8f),
                size = Size(r * 1.6f, r * 1.6f),
                style = stroke,
            )
            FacetStyle.HOLLOW_RING -> drawCircle(
                color = ink,
                radius = r * 0.85f,
                center = centre,
                style = stroke,
            )
        }
    }

    /** Maps a colour family to its facet glyph, per the engineering handoff. */
    fun facetFor(color: GlassColor): FacetStyle = when (color) {
        GlassColor.RUBY -> FacetStyle.DIAMOND
        GlassColor.SAPPHIRE -> FacetStyle.FILLED_DOT
        GlassColor.EMERALD -> FacetStyle.ROUNDED_SQUARE
        GlassColor.AMBER -> FacetStyle.TRIANGLE
        GlassColor.AMETHYST -> FacetStyle.HOLLOW_SQUARE
        GlassColor.CYAN -> FacetStyle.HOLLOW_RING
    }
}

/**
 * Draws one optical glass cell.
 *
 * A top-level extension so a draw scope needs no receiver juggling: every board, dock,
 * emblem and stat card draws the same material through this single entry point.
 */
fun DrawScope.drawGlassCell(
    topLeft: Offset,
    size: Size,
    radius: Float,
    family: GlassFamily,
    material: GlassMaterial = GlassMaterial.NORMAL,
    crackLevel: Int = 0,
    alpha: Float = 1f,
    glow: Boolean = false,
    facet: FacetStyle? = null,
    showFacet: Boolean = true,
) {
    with(GlassSurface) {
        paintCell(
            topLeft = topLeft,
            size = size,
            radius = radius,
            family = family,
            material = material,
            crackLevel = crackLevel,
            alpha = alpha,
            glow = glow,
            facet = facet,
            showFacet = showFacet,
        )
    }
}

/** The per-colour glyph that lets a player read the board without relying on hue. */
enum class FacetStyle {
    DIAMOND,
    FILLED_DOT,
    ROUNDED_SQUARE,
    TRIANGLE,
    HOLLOW_SQUARE,
    HOLLOW_RING,
}
