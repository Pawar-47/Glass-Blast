package com.glassblast.app.ui.game

/**
 * Glyph geometry for one piece drawn inside a container.
 *
 * This is pure arithmetic — no Compose, no Android, no drawing — for one reason: the bug it
 * fixes was arithmetic. The dock used to give a piece's Canvas the piece's own aspect ratio
 * and the full slot width, so a piece that is taller than it is wide was measured taller
 * than its slot and clipped. The rule here is the opposite way round: one cell size is
 * chosen from the measured container and the piece's own span, and the result is centred in
 * the container. A cell that fits *always* produces a glyph that fits, at any screen size.
 */
data class GlyphLayout(
    val cellPx: Float,
    val gapPx: Float,
    val originX: Float,
    val originY: Float,
    val widthPx: Float,
    val heightPx: Float,
) {
    val isEmpty: Boolean get() = cellPx <= 0.01f || widthPx <= 0f || heightPx <= 0f

    /** The top-left corner of one cell of the piece, in container pixels. */
    fun cellTopLeft(dx: Int, dy: Int): Pair<Float, Float> =
        originX + dx * (cellPx + gapPx) to originY + dy * (cellPx + gapPx)
}

object DockSizing {

    /** Padding on each side of the container, as a fraction of its shorter side. */
    const val PADDING_FRACTION: Float = 0.06f

    /** Gap between two cells, as a fraction of a cell. */
    const val GAP_FRACTION: Float = 0.14f

    /**
     * A dock cell is this much of a board cell.
     *
     * It was 0.62, which capped every glyph well below the slot it sat in and left the drawer
     * looking half empty; the review asked for larger pieces there. A glyph is still capped by
     * its slot's own width and height, so raising the preference cannot overflow one.
     */
    const val OF_BOARD: Float = 0.86f

    /**
     * The cell size the dock prefers: a fraction of the board's own cell, so a piece in the
     * dock reads as the same material as the piece on the board, and a single cell never
     * grows to fill a whole slot.
     */
    fun preferredCell(boardCellPx: Float): Float =
        if (boardCellPx.isFinite() && boardCellPx > 0f) boardCellPx * OF_BOARD else 0f

    /**
     * The layout of [shapeWidth] × [shapeHeight] cells inside a container.
     *
     * `detail` is the private progress log of a real computation: the by-width and
     * by-height limits are both computed, the smaller wins, and the smaller of that and
     * the preferred cell is the result.
     */
    fun layout(
        shapeWidth: Int,
        shapeHeight: Int,
        containerWidth: Float,
        containerHeight: Float,
        preferredCellPx: Float,
    ): GlyphLayout {
        require(shapeWidth >= 1 && shapeHeight >= 1) { "A piece needs at least one cell" }
        if (containerWidth <= 0f || containerHeight <= 0f) return Empty

        val padding = minOf(containerWidth, containerHeight) * PADDING_FRACTION
        val availableWidth = (containerWidth - padding * 2f).coerceAtLeast(0f)
        val availableHeight = (containerHeight - padding * 2f).coerceAtLeast(0f)

        // A run of n cells with a gap of g between them spans n·c + (n−1)·g, and g is a
        // fraction of c, so the container divides by n + (n−1)·g/c.
        val byWidth = availableWidth / (shapeWidth + (shapeWidth - 1) * GAP_FRACTION)
        val byHeight = availableHeight / (shapeHeight + (shapeHeight - 1) * GAP_FRACTION)
        val preferred = if (preferredCellPx.isFinite() && preferredCellPx > 0f) {
            preferredCellPx
        } else {
            Float.MAX_VALUE
        }
        val cell = minOf(preferred, byWidth, byHeight)
        if (cell <= 0f || !cell.isFinite()) return Empty

        val gap = cell * GAP_FRACTION
        val width = shapeWidth * cell + (shapeWidth - 1) * gap
        val height = shapeHeight * cell + (shapeHeight - 1) * gap
        return GlyphLayout(
            cellPx = cell,
            gapPx = gap,
            originX = (containerWidth - width) / 2f,
            originY = (containerHeight - height) / 2f,
            widthPx = width,
            heightPx = height,
        )
    }

    val Empty: GlyphLayout = GlyphLayout(0f, 0f, 0f, 0f, 0f, 0f)
}
