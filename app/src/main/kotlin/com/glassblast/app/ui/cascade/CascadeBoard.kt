package com.glassblast.app.ui.cascade

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.glassblast.app.ui.glass.BoardGeometry
import com.glassblast.app.ui.glass.GlassShatterOverlay
import com.glassblast.app.ui.glass.GlassSurface
import com.glassblast.app.ui.glass.ShatterQuality
import com.glassblast.app.ui.glass.drawGlassCell
import com.glassblast.app.ui.glass.rememberAmbientSheen
import com.glassblast.app.ui.theme.GlassPalette
import com.glassblast.app.ui.theme.GlassRadii
import com.glassblast.app.ui.theme.GlassSurfaceTokens
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.glassFamilyOf
import com.glassblast.app.ui.theme.glassPanelBrush
import com.glassblast.app.ui.theme.glassPanelFill
import com.glassblast.app.ui.theme.glassPanelRim
import com.glassblast.app.ui.theme.glassTrayRim
import com.glassblast.app.ui.theme.glassWellFill
import com.glassblast.app.ui.theme.glassWellRim
import com.glassblast.engine.fall.ActivePiece
import com.glassblast.engine.fall.BlockKind
import com.glassblast.engine.fall.CascadeState
import com.glassblast.engine.rules.ShatteredCell
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The falling field.
 *
 * The board draws six things, and one rule decides whether each cell is free: the field's own
 * [com.glassblast.engine.fall.FallField]. Panes are opaque and hatched, the void is a dark core
 * with a slow swirl, locked glass uses the same optical renderer as the placement board, and the
 * piece in flight gets a ghost and a row highlight taken from the engine's own prediction.
 * Nothing here decides a rule, so the pane a player sees is the pane that refuses a piece.
 *
 * Input is deliberately two-way, as in the placement table: drag horizontally to steer, drag down
 * to nudge, tap to turn, and the buttons on the game screen for everything exact.
 */
@Composable
fun CascadeBoard(
    state: CascadeState,
    ghost: ActivePiece?,
    landingRows: List<Int>,
    shatterCells: List<ShatteredCell>,
    shatterTrigger: Int,
    shatterQuality: ShatterQuality,
    onMove: (Int) -> Unit,
    onRotate: () -> Unit,
    onSoftDrop: () -> Unit,
    modifier: Modifier = Modifier,
    /** 0..1 from the achievement tier: how hard a cleared row should break. */
    shatterBoost: Float = 0f,
) {
    val palette = GlassTheme.palette
    val reducedMotion = GlassTheme.reducedMotion
    val showFacets = GlassTheme.facetSymbols
    val swirl = rememberAmbientSheen(animate = !reducedMotion)

    val columns = state.field.width
    val rows = state.field.height
    var widthPx by remember { mutableStateOf(0f) }
    val geometry = remember(widthPx, columns, rows) {
        if (widthPx <= 0f) null else buildCascadeGeometry(widthPx, columns, rows)
    }
    val stride = geometry?.let { it.cellPx + it.gapPx } ?: 0f

    // The field is square whatever the phone does: the side is the smaller of the space
    // offered, so a short screen shrinks the board instead of pushing the controls off it.
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        // Square cells on a taller field: the cell is whichever axis runs out first, and the
        // frame is then exactly as wide and as tall as its own grid. A caller that gives the
        // board no height would otherwise measure it at zero and draw nothing at all, so an
        // unbounded or empty height falls back to the field's own proportions.
        val bounded = maxHeight != androidx.compose.ui.unit.Dp.Infinity && maxHeight > 0.dp
        val height = if (bounded) maxHeight else maxWidth * rows / columns
        val cell = minOf(maxWidth / columns, height / rows)
        if (cell <= 0.dp) return@BoxWithConstraints

        Box(
            modifier = Modifier
                .size(width = cell * columns, height = cell * rows)
                .onGloballyPositioned { widthPx = it.size.width.toFloat() }
                .background(brush = glassPanelBrush(palette), shape = RoundedCornerShape(GlassRadii.lg))
                .border(
                    GlassSurfaceTokens.BorderWidth,
                    glassPanelRim(palette),
                    RoundedCornerShape(GlassRadii.lg),
                )
                // Steering: one cell per stride of travel, so a swipe moves the piece by whole
                // columns and never by a fraction of one.
                .pointerInput(stride, columns, rows) {
                    if (stride <= 0f) return@pointerInput
                    var horizontal = 0f
                    var vertical = 0f
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        horizontal += dragAmount.x
                        vertical += dragAmount.y
                        while (horizontal >= stride) {
                            onMove(1)
                            horizontal -= stride
                        }
                        while (horizontal <= -stride) {
                            onMove(-1)
                            horizontal += stride
                        }
                        while (vertical >= stride * 1.5f) {
                            onSoftDrop()
                            vertical -= stride * 1.5f
                        }
                        if (vertical < 0f) vertical = 0f
                    }
                }
                .pointerInput(stride) {
                    if (stride <= 0f) return@pointerInput
                    detectTapGestures { onRotate() }
                }
                .semantics {
                    contentDescription =
                        "Falling board, ${state.field.occupiedCount()} of " +
                            "${state.field.board.cellCount} cells filled, " +
                            "level ${state.level}, ${state.linesCleared} lines cleared"
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val geo = geometry ?: return@Canvas
                val pad = size.width * 0.02f
                val cell = geo.cellPx

                // 1. The empty wells.
                for (y in 0 until rows) {
                    for (x in 0 until columns) {
                        val topLeft = cascadeCellTopLeft(geo, x, y, pad)
                        drawRoundRect(
                            color = glassWellFill(palette),
                            topLeft = topLeft,
                            size = geo.sizePx(),
                            cornerRadius = CornerRadius(cell * 0.10f, cell * 0.10f),
                        )
                        drawRoundRect(
                            color = glassWellRim(palette),
                            topLeft = topLeft,
                            size = geo.sizePx(),
                            cornerRadius = CornerRadius(cell * 0.10f, cell * 0.10f),
                            style = Stroke(width = 1f),
                        )
                    }
                }

                // 2. Panes and the void.
                for (y in 0 until rows) {
                    for (x in 0 until columns) {
                        val topLeft = cascadeCellTopLeft(geo, x, y, pad)
                        when (state.field.blockAt(x, y)) {
                            BlockKind.OBSTACLE -> drawSealedPane(topLeft, geo.sizePx(), cell, palette)
                            BlockKind.BLACK_HOLE -> drawVoid(topLeft, geo.sizePx(), cell, swirl)
                            BlockKind.FREE -> Unit
                        }
                    }
                }

                // 3. Locked glass.
                for (y in 0 until rows) {
                    for (x in 0 until columns) {
                        val glass = state.field.glassAt(x, y)
                        if (glass.isEmpty) continue
                        drawGlassCell(
                            topLeft = cascadeCellTopLeft(geo, x, y, pad),
                            size = geo.sizePx(),
                            radius = cell * 0.16f,
                            family = glassFamilyOf(glass.color, !palette.isLight),
                            material = glass.material,
                            crackLevel = glass.crackLevel,
                            facet = GlassSurface.facetFor(glass.color),
                            showFacet = showFacets,
                        )
                    }
                }

                // 4. Rows that would clear: the reward is visible before the drop.
                for (row in landingRows) {
                    if (row !in 0 until rows) continue
                    for (x in 0 until columns) {
                        val topLeft = cascadeCellTopLeft(geo, x, row, pad)
                        drawRoundRect(
                            color = palette.accent.copy(alpha = 0.22f),
                            topLeft = topLeft,
                            size = geo.sizePx(),
                            cornerRadius = CornerRadius(cell * 0.10f, cell * 0.10f),
                        )
                        drawRoundRect(
                            color = palette.accent.copy(alpha = 0.85f),
                            topLeft = topLeft,
                            size = geo.sizePx(),
                            cornerRadius = CornerRadius(cell * 0.10f, cell * 0.10f),
                            style = Stroke(width = cell * 0.04f),
                        )
                    }
                }

                // 5. The ghost of the piece in flight.
                val active = state.active
                if (ghost != null && active != null && ghost.y > active.y) {
                    for (offset in ghost.form.offsets) {
                        val topLeft = cascadeCellTopLeft(
                            geo,
                            ghost.x + offset.dx,
                            ghost.y + offset.dy,
                            pad,
                        )
                        // The export's ghost: a violet radial wash with a dashed rim, so the
                        // landing is read without ever looking like a real piece.
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    palette.secondary.copy(alpha = 0.34f),
                                    Color(0xFF2E1065).copy(alpha = 0.42f),
                                ),
                                center = Offset(
                                    topLeft.x + cell / 2f,
                                    topLeft.y + cell / 2f,
                                ),
                                radius = cell * 0.6f,
                            ),
                            topLeft = topLeft,
                            size = geo.sizePx(),
                            cornerRadius = CornerRadius(cell * 0.10f, cell * 0.10f),
                        )
                        drawRoundRect(
                            color = palette.secondary.copy(alpha = 0.92f),
                            topLeft = topLeft,
                            size = geo.sizePx(),
                            cornerRadius = CornerRadius(cell * 0.10f, cell * 0.10f),
                            style = Stroke(
                                width = (cell * 0.05f).coerceAtLeast(1f),
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(cell * 0.2f, cell * 0.15f),
                                ),
                            ),
                        )
                    }
                }

                // 6. The piece in flight, eased towards its next row so the fall reads as
                // motion rather than as a jump between cells.
                if (active != null) {
                    val resting = ghost != null && ghost.y == active.y
                    val lift = if (state.isPlaying && !resting) state.dropProgress * cell else 0f
                    for (offset in active.form.offsets) {
                        drawGlassCell(
                            topLeft = cascadeCellTopLeft(
                                geo,
                                active.x + offset.dx,
                                active.y + offset.dy,
                                pad,
                            ) + Offset(0f, lift),
                            size = geo.sizePx(),
                            radius = cell * 0.10f,
                            family = glassFamilyOf(active.piece.color, !palette.isLight),
                            alpha = 0.94f,
                            glow = !resting,
                            facet = GlassSurface.facetFor(active.piece.color),
                            showFacet = showFacets,
                        )
                    }
                }
            }

            // Fragments fly outside their cells, so this layer is not inset.
            GlassShatterOverlay(
                cells = shatterCells,
                trigger = shatterTrigger,
                boardSize = columns,
                cellPx = geometry?.cellPx ?: 0f,
                gapPx = geometry?.gapPx ?: 0f,
                quality = shatterQuality,
                enabled = !reducedMotion,
                boost = shatterBoost,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * The cell size of a [columns] × [rows] field in a frame [widthPx] wide.
 *
 * Both axes are respected, because the design's falling field is taller than it is wide: a
 * width-only calculation would draw a 8×12 grid taller than its own frame.
 */
internal fun buildCascadeGeometry(widthPx: Float, columns: Int, rows: Int): BoardGeometry {
    val pad = widthPx * 0.02f
    val usableWidth = (widthPx - pad * 2f).coerceAtLeast(1f)
    val gap = usableWidth * 0.012f
    val byWidth = (usableWidth - gap * (columns - 1)) / columns
    val frameHeight = widthPx * rows.toFloat() / columns.toFloat()
    val usableHeight = (frameHeight - pad * 2f).coerceAtLeast(1f)
    val byHeight = (usableHeight - gap * (rows - 1)) / rows
    val cell = minOf(byWidth, byHeight).coerceAtLeast(1f)
    return BoardGeometry(cellPx = cell, gapPx = gap, boardSize = columns)
}

internal fun cascadeCellTopLeft(geo: BoardGeometry, x: Int, y: Int, padPx: Float): Offset =
    Offset(
        padPx + x * (geo.cellPx + geo.gapPx),
        padPx + y * (geo.cellPx + geo.gapPx),
    )

/**
 * A sealed pane: an opaque plate with hatching and a heavy edge.
 *
 * Deliberately unlike glass — no transparency, no caustic sheen, no facet glyph — because the one
 * thing a player must never do is mistake a pane for a block they can fill.
 */
private fun DrawScope.drawSealedPane(
    topLeft: Offset,
    size: Size,
    cellPx: Float,
    palette: GlassPalette,
) {
    val corner = CornerRadius(cellPx * 0.12f, cellPx * 0.12f)
    drawRoundRect(
        brush = Brush.linearGradient(
            listOf(
                palette.onSurface.copy(alpha = 0.62f),
                palette.onSurface.copy(alpha = 0.78f),
            ),
            start = topLeft,
            end = Offset(topLeft.x + size.width, topLeft.y + size.height),
        ),
        topLeft = topLeft,
        size = size,
        cornerRadius = corner,
    )
    val inset = cellPx * 0.16f
    val hatch = (cellPx * 0.06f).coerceAtLeast(1f)
    val ink = palette.surfaceLowest.copy(alpha = 0.5f)
    drawLine(
        color = ink,
        start = Offset(topLeft.x + inset, topLeft.y + size.height - inset),
        end = Offset(topLeft.x + size.width - inset, topLeft.y + inset),
        strokeWidth = hatch,
    )
    drawLine(
        color = ink.copy(alpha = 0.32f),
        start = Offset(topLeft.x + size.width * 0.5f, topLeft.y + size.height - inset),
        end = Offset(topLeft.x + size.width - inset, topLeft.y + size.height * 0.5f),
        strokeWidth = hatch,
    )
    drawRoundRect(
        color = palette.surfaceLowest.copy(alpha = 0.55f),
        topLeft = topLeft,
        size = size,
        cornerRadius = corner,
        style = Stroke(width = (cellPx * 0.04f).coerceAtLeast(1f)),
    )
}

/**
 * The void: a dark core with a slow swirl, drawn once per cell.
 *
 * The swirl is the only decorative motion on the board, and it stops dead when reduced motion is
 * on — which is why it is a phase value handed in rather than an animation of its own.
 */
private fun DrawScope.drawVoid(
    topLeft: Offset,
    size: Size,
    cellPx: Float,
    phase: Float,
) {
    val centre = Offset(topLeft.x + size.width / 2f, topLeft.y + size.height / 2f)
    val reach = cellPx * 0.78f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF05070A),
                Color(0xFF0B1220).copy(alpha = 0.92f),
                Color(0xFF111827).copy(alpha = 0.35f),
                Color.Transparent,
            ),
            center = centre,
            radius = reach,
        ),
        radius = reach,
        center = centre,
    )
    drawCircle(
        color = Color(0xFF020305),
        radius = cellPx * 0.34f,
        center = centre,
    )

    // Two arms, half a turn apart, so the void reads as turning rather than as flickering.
    val sweep = phase * 2f * PI.toFloat()
    for (arm in 0 until 2) {
        val start = arm * 180f + sweep * 57.29578f
        val radius = cellPx * 0.42f
        drawArc(
            color = Color(0xFF22D3EE).copy(alpha = 0.30f),
            startAngle = start,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(centre.x - radius, centre.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = (cellPx * 0.03f).coerceAtLeast(1f)),
        )
    }

    // A few fixed motes on the rim: the pull of the void, drawn without allocation.
    for (index in 0 until 5) {
        val angle = (index / 5f) * 2f * PI.toFloat() + sweep
        val distance = cellPx * (0.5f + 0.06f * index)
        drawCircle(
            color = Color(0xFFE0F7FF).copy(alpha = 0.35f),
            radius = (cellPx * 0.025f).coerceAtLeast(1f),
            center = Offset(
                centre.x + cos(angle) * distance,
                centre.y + sin(angle) * distance,
            ),
        )
    }
}
