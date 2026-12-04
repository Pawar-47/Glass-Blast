package com.glassblast.app.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.glassblast.app.ui.glass.BoardGeometry
import com.glassblast.app.ui.glass.FacetStyle
import com.glassblast.app.ui.glass.GlassShatterOverlay
import com.glassblast.app.ui.glass.GlassSurface
import com.glassblast.app.ui.glass.ShatterQuality
import com.glassblast.app.ui.glass.drawGlassCell
import com.glassblast.app.ui.theme.GlassRadii
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassSurfaceTokens
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.glassFamilyOf
import com.glassblast.app.ui.theme.glassPanelBrush
import com.glassblast.app.ui.theme.glassPanelFill
import com.glassblast.app.ui.theme.glassPanelRaised
import com.glassblast.app.ui.theme.glassPanelRim
import com.glassblast.app.ui.theme.glassPillBrush
import com.glassblast.app.ui.theme.glassTrayRim
import com.glassblast.app.ui.theme.glassWellFill
import com.glassblast.app.ui.theme.glassWellRim
import com.glassblast.engine.core.Coord
import com.glassblast.engine.game.GameState
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.glass.GlassMaterial
import com.glassblast.engine.piece.Piece
import com.glassblast.engine.piece.Placement
import com.glassblast.engine.piece.PlacementRules
import com.glassblast.engine.rules.ShatteredCell
import kotlin.math.roundToInt

/** A piece currently held by the finger. */
data class DragState(val slot: Int, val piece: Piece, val pointerRoot: Offset)

/** The snapped, validated result of the drag, recomputed on every pointer move. */
data class PlacementPreview(
    val slot: Int,
    val originX: Int,
    val originY: Int,
    val isValid: Boolean,
    val cells: List<Coord>,
    val lineCells: Set<Coord>,
    val color: GlassColor,
    val material: GlassMaterial,
)

/**
 * The board and the piece dock, and the only place a drag becomes a placement.
 *
 * The single most important rule in this file: the preview and the move are computed by the
 * *same* function from the *same* origin. [resolvePreview] is called while dragging and its
 * `originX`/`originY` are what gets handed to the engine on release, so the cells the player
 * saw highlighted are the cells that fill. There is no second code path that could disagree.
 *
 * Two input styles are supported, deliberately:
 *
 * - drag and drop, which is how most players will play;
 * - tap a piece, then tap a cell, which makes the game usable one-handed and with TalkBack.
 */
@Composable
fun GameplayTable(
    state: GameState,
    onPlace: (Placement) -> Unit,
    onPickup: () -> Unit,
    onInvalidDrop: () -> Unit,
    shatterCells: List<ShatteredCell>,
    shatterTrigger: Int,
    shatterQuality: ShatterQuality,
    modifier: Modifier = Modifier,
    /** 0..1 from the achievement tier: how hard this clear should break. */
    shatterBoost: Float = 0f,
    /** A slot or a tile chosen by tap, before the piece is lifted. */
    onSelect: () -> Unit = {},
) {
    val palette = GlassTheme.palette
    val reducedMotion = GlassTheme.reducedMotion
    val showFacets = GlassTheme.facetSymbols
    val density = LocalDensity.current
    val thumbOffsetPx = with(density) { 48.dp.toPx() }

    var boardCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var boardWidthPx by remember { mutableStateOf(0f) }
    var drag by remember { mutableStateOf<DragState?>(null) }
    var selectedSlot by remember { mutableStateOf<Int?>(null) }
    // The dock's pointer blocks are keyed by the piece, so a block created before another
    // slot's piece was placed would otherwise close over the board as it was then. A piece
    // would then be validated against a stale position and refused although it fits the
    // current one — one slot at a time, which is exactly the "stuck slot" that survived
    // every earlier fix. This holder always reads the latest state.
    val latestState = rememberUpdatedState(state)

    val boardSize = state.board.width
    val geometry = remember(boardWidthPx, boardSize) {
        if (boardWidthPx <= 0f) null else buildGeometry(boardWidthPx, boardSize, boardWidthPx * 0.02f)
    }

    // The dock prefers a cell a little smaller than a board cell, so a piece in the dock
    // reads as the same glass as the piece on the board. Before the board has been
    // measured, a plain dp value is used instead.
    val fallbackCellPx = with(density) { 18.dp.toPx() }
    val dockCellPx = DockSizing.preferredCell(geometry?.cellPx ?: fallbackCellPx)

    fun previewFor(slot: Int, piece: Piece, pointerRoot: Offset): PlacementPreview? {
        val coords = boardCoords ?: return null
        val geo = geometry ?: return null
        val local = runCatching { coords.windowToLocal(pointerRoot) }.getOrNull() ?: return null
        return resolvePreview(
            state = latestState.value,
            slot = slot,
            piece = piece,
            pointerLocal = local,
            geometry = geo,
            padPx = boardWidthPx * 0.02f,
            thumbOffsetPx = thumbOffsetPx,
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // The board is square, so its side is the smaller of the table's two axes once the
        // drawer has its minimum height. Every dp the square cannot use goes to the drawer,
        // where it makes the pieces in it larger instead of leaving a hole under the board —
        // which is the gap the review measured as "two rows of empty space".
        val gap = GlassSpacing.md
        val minDock = 112.dp
        val usable = maxHeight - gap
        val boardSide = if (maxWidth <= usable - minDock) {
            maxWidth
        } else {
            (usable - minDock).coerceAtLeast(0.dp)
        }
        val slack = (usable - boardSide - minDock).coerceAtLeast(0.dp)
        val dockHeight = minDock + slack * 0.55f

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // --- Board -----------------------------------------------------------
            Box(
                modifier = Modifier.size(boardSide),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                    .onGloballyPositioned { coordinates ->
                        boardCoords = coordinates
                        boardWidthPx = coordinates.size.width.toFloat()
                    }
                    .background(
                        brush = glassPanelBrush(palette),
                        shape = RoundedCornerShape(GlassRadii.lg),
                    )
                    .border(
                        GlassSurfaceTokens.BorderWidth,
                        glassPanelRim(palette),
                        RoundedCornerShape(GlassRadii.lg),
                    )
                    .semantics {
                        contentDescription =
                            "Glass board, ${state.board.occupiedCount()} of " +
                            "${state.board.cellCount} cells filled"
                    },
            ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val geo = geometry ?: return@Canvas
                drawBoardTray(
                    geo,
                    boardWidthPx * 0.02f,
                    glassWellFill(palette),
                    glassWellRim(palette),
                )

                // Occupied cells.
                for (y in 0 until state.board.height) {
                    for (x in 0 until state.board.width) {
                        val cell = state.board.cellAt(x, y)
                        if (cell.isEmpty) continue
                        val topLeft = cellTopLeft(geo, x, y, boardWidthPx * 0.02f)
                        drawGlassCell(
                            topLeft = topLeft,
                            size = geo.sizePx(),
                            radius = geo.cellPx * 0.16f,
                            family = glassFamilyOf(cell.color, !palette.isLight),
                            material = cell.material,
                            crackLevel = cell.crackLevel,
                            facet = GlassSurface.facetFor(cell.color),
                            showFacet = showFacets,
                        )
                    }
                }

                // Live preview: draws exactly the cells the release will fill.
                    val active = drag?.let { previewFor(it.slot, it.piece, it.pointerRoot) }
                if (active != null) {
                    val tint = if (active.isValid) palette.success else palette.error
                    for (coord in active.cells) {
                        if (!state.board.inBounds(coord.x, coord.y)) continue
                        val topLeft = cellTopLeft(geo, coord.x, coord.y, boardWidthPx * 0.02f)
                        drawGlassCell(
                            topLeft = topLeft,
                            size = geo.sizePx(),
                            radius = geo.cellPx * 0.16f,
                            family = glassFamilyOf(active.color, !palette.isLight),
                            material = active.material,
                            alpha = if (active.isValid) 0.55f else 0.35f,
                            facet = GlassSurface.facetFor(active.color),
                            showFacet = showFacets,
                        )
                        // The export's placement cue: a radial wash and a dashed rim in
                        // success green, or in the error red when the drop would be illegal.
                        val tint = if (active.isValid) palette.success else palette.error
                        val deep = if (active.isValid) Color(0xFF064E3B) else Color(0xFF4C0519)
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tint.copy(alpha = if (active.isValid) 0.38f else 0.34f),
                                    deep.copy(alpha = 0.48f),
                                ),
                                center = Offset(
                                    topLeft.x + geo.cellPx / 2f,
                                    topLeft.y + geo.cellPx / 2f,
                                ),
                                radius = geo.cellPx * 0.58f,
                            ),
                            topLeft = topLeft,
                            size = geo.sizePx(),
                            cornerRadius = CornerRadius(geo.cellPx * 0.16f, geo.cellPx * 0.16f),
                        )
                        drawRoundRect(
                            color = tint.copy(alpha = if (active.isValid) 0.98f else 0.90f),
                            topLeft = topLeft,
                            size = geo.sizePx(),
                            cornerRadius = CornerRadius(geo.cellPx * 0.16f, geo.cellPx * 0.16f),
                            style = Stroke(
                                width = geo.cellPx * 0.10f,
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(
                                        geo.cellPx * 0.22f,
                                        geo.cellPx * 0.16f,
                                    ),
                                ),
                            ),
                        )
                    }
                    // Lines that would clear: the design's cyan "line ready" ring.
                    if (active.isValid) {
                        for (coord in active.lineCells) {
                            val topLeft = cellTopLeft(geo, coord.x, coord.y, boardWidthPx * 0.02f)
                            // The export's line-ready cue: a wide lavender-white halo
                            // outside the cell, then the violet ring itself.
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.35f),
                                topLeft = topLeft -
                                    Offset(geo.cellPx * 0.06f, geo.cellPx * 0.06f),
                                size = Size(geo.cellPx * 1.12f, geo.cellPx * 1.12f),
                                cornerRadius = CornerRadius(geo.cellPx * 0.2f, geo.cellPx * 0.2f),
                                style = Stroke(width = geo.cellPx * 0.14f),
                            )
                            drawRoundRect(
                                color = palette.accent.copy(alpha = 0.9f),
                                topLeft = topLeft,
                                size = geo.sizePx(),
                                cornerRadius = CornerRadius(geo.cellPx * 0.16f, geo.cellPx * 0.16f),
                                style = Stroke(width = geo.cellPx * 0.05f),
                            )
                        }
                    }
                }
            }

            // Fragments fly outside their cell, so this layer must not be inset.
            GlassShatterOverlay(
                cells = shatterCells,
                trigger = shatterTrigger,
                boardSize = boardSize,
                cellPx = geometry?.cellPx ?: 0f,
                gapPx = geometry?.gapPx ?: 0f,
                quality = shatterQuality,
                enabled = !reducedMotion,
                modifier = Modifier.fillMaxSize(),
                boost = shatterBoost,
            )

            // Tap-to-place: only active when a piece has been selected.
            if (selectedSlot != null) {
                // A tap target, not a drawing surface — the preview is already drawn on the
                // board above. Canvas requires an onDraw lambda, so a Box is the right node.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(selectedSlot, state.board) {
                            detectTapGestures { offset ->
                                val slot = selectedSlot ?: return@detectTapGestures
                                val piece = state.slots.getOrNull(slot) ?: return@detectTapGestures
                                val geo = geometry ?: return@detectTapGestures
                                val preview = resolvePreview(
                                    state = state,
                                    slot = slot,
                                    piece = piece,
                                    pointerLocal = offset,
                                    geometry = geo,
                                    padPx = boardWidthPx * 0.02f,
                                    thumbOffsetPx = 0f,
                                    snapToCell = true,
                                )
                                if (preview.isValid) {
                                    onPlace(Placement(slot, preview.originX, preview.originY))
                                    selectedSlot = null
                                } else {
                                    onInvalidDrop()
                                }
                            }
                        },
                )
            }
        }

        }

            // --- Dock ------------------------------------------------------------
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(dockHeight)
                .background(
                    brush = glassPanelBrush(palette),
                    shape = RoundedCornerShape(GlassRadii.lg),
                )
                .border(
                    GlassSurfaceTokens.BorderWidth,
                    glassPanelRim(palette),
                    RoundedCornerShape(GlassRadii.lg),
                )
                .padding(GlassSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (slot in 0 until GameState.DOCK_SIZE) {
                val piece = state.slots.getOrNull(slot)
                DockSlot(
                    piece = piece,
                    slot = slot,
                    selected = selectedSlot == slot,
                    dragging = drag?.slot == slot,
                    onDragStart = { pieceUnderFinger, rootPoint ->
                        selectedSlot = null
                        drag = DragState(slot, pieceUnderFinger, rootPoint)
                        onPickup()
                    },
                    onDrag = { rootPoint ->
                        drag = drag?.copy(pointerRoot = rootPoint)
                    },
                    onDragEnd = {
                        val active = drag
                        if (active != null) {
                            val preview = previewFor(active.slot, active.piece, active.pointerRoot)
                            if (preview != null && preview.isValid) {
                                onPlace(Placement(active.slot, preview.originX, preview.originY))
                            } else {
                                onInvalidDrop()
                            }
                        }
                        drag = null
                    },
                    onTap = {
                        selectedSlot = if (selectedSlot == slot) null else slot
                        if (selectedSlot != null) onSelect()
                    },
                        preferredCellPx = dockCellPx,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DockSlot(
    piece: Piece?,
    slot: Int,
    selected: Boolean,
    dragging: Boolean,
    onDragStart: (Piece, Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onTap: () -> Unit,
    /** The cell size this slot would like, from the board's own cell size. */
    preferredCellPx: Float,
    modifier: Modifier = Modifier,
) {
    val palette = GlassTheme.palette
    val showFacets = GlassTheme.facetSymbols
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(
                brush = if (selected) SolidColor(glassPanelRaised(palette)) else glassPillBrush(palette),
                shape = RoundedCornerShape(GlassRadii.md),
            )
            .border(
                width = GlassSurfaceTokens.BorderWidth,
                color = if (selected) palette.outline else glassPanelRim(palette),
                shape = RoundedCornerShape(GlassRadii.md),
            )
            .onGloballyPositioned { coords = it }
            .then(
                if (piece == null) {
                    Modifier
                } else {
                    Modifier.pointerInput(piece.instanceId) {
                        // One gesture handler for both a tap and a drag. Two detectors on one
                        // node — the previous code had detectDragGestures and
                        // detectTapGestures side by side — compete for the same down and up
                        // events: the tap detector consumes the down, and the drag detector
                        // waits for slop on a consumed stream. A tap could then never select
                        // a slot and a drag could end without a drop, so a piece was refused
                        // even with room for it. One loop decides: under the slop it is a
                        // tap, over it is a drag, and the release ends exactly one of them.
                        val touchSlopPx = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val start = down.position
                            var dragging = false
                            var finished = false
                            while (!finished) {
                                val event = awaitPointerEvent()
                                val change = event.changes
                                    .firstOrNull { it.id == down.id } ?: break
                                if (change.changedToUpIgnoreConsumed()) {
                                    if (dragging) onDragEnd() else onTap()
                                    finished = true
                                } else {
                                    if (!dragging &&
                                        (change.position - start).getDistance() > touchSlopPx
                                    ) {
                                        dragging = true
                                        val root = coords?.localToRoot(start) ?: break
                                        onDragStart(piece, root)
                                    }
                                    if (dragging) {
                                        change.consume()
                                        val root = coords?.localToRoot(change.position) ?: break
                                        onDrag(root)
                                    }
                                }
                            }
                        }
                    }
                },
            )
            .semantics {
                contentDescription = when {
                    piece == null -> "Slot ${slot + 1}, used"
                    selected -> "Slot ${slot + 1}, ${piece.shape.displayName} selected"
                    else -> "Slot ${slot + 1}, ${piece.shape.displayName}, ${piece.color.displayName}"
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        when {
            piece == null -> Text(
                text = "Used",
                style = GlassTheme.type.labelSmall,
                color = palette.onSurfaceVariant,
            )
            dragging -> Text(
                text = "Placing",
                style = GlassTheme.type.labelSmall,
                color = palette.primary,
            )
            else -> {
                // The glyph is measured from the slot's own constraints, not from an aspect
                // ratio: a piece that is taller than it is wide used to be measured taller
                // than its slot and clipped. DockSizing.layout picks one cell size from both
                // the container and the piece's span, so the glyph always fits and always
                // keeps its padding.
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        // The glyph takes the slot's whole height, so a taller drawer draws
                        // larger pieces rather than the same pieces in more empty space.
                        .fillMaxHeight()
                        .padding(horizontal = GlassSpacing.xs),
                ) {
                    val layout = DockSizing.layout(
                        shapeWidth = piece.shape.width,
                        shapeHeight = piece.shape.height,
                        containerWidth = constraints.maxWidth.toFloat(),
                        containerHeight = constraints.maxHeight.toFloat(),
                        preferredCellPx = preferredCellPx,
                    )
                    if (!layout.isEmpty) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            for (offset in piece.shape.offsets) {
                                val (left, top) = layout.cellTopLeft(offset.dx, offset.dy)
                                drawGlassCell(
                                    topLeft = Offset(left, top),
                                    size = Size(layout.cellPx, layout.cellPx),
                                    radius = layout.cellPx * 0.2f,
                                    family = glassFamilyOf(piece.color, !palette.isLight),
                                    material = piece.material,
                                    facet = GlassSurface.facetFor(piece.color),
                                    showFacet = false,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- geometry and preview ---------------------------------------------------------

private fun buildGeometry(widthPx: Float, boardSize: Int, padPx: Float): BoardGeometry {
    val usable = (widthPx - padPx * 2f).coerceAtLeast(1f)
    val gap = usable * 0.012f
    val cell = (usable - gap * (boardSize - 1)) / boardSize
    return BoardGeometry(cellPx = cell, gapPx = gap, boardSize = boardSize)
}

private fun cellTopLeft(geo: BoardGeometry, x: Int, y: Int, padPx: Float): Offset =
    Offset(
        padPx + x * (geo.cellPx + geo.gapPx),
        padPx + y * (geo.cellPx + geo.gapPx),
    )

private fun DrawScope.drawBoardTray(
    geo: BoardGeometry,
    padPx: Float,
    wellColor: Color,
    wellEdge: Color,
) {
    for (y in 0 until geo.boardSize) {
        for (x in 0 until geo.boardSize) {
            val topLeft = cellTopLeft(geo, x, y, padPx)
            drawRoundRect(
                color = wellColor,
                topLeft = topLeft,
                size = geo.sizePx(),
                cornerRadius = CornerRadius(geo.cellPx * 0.16f, geo.cellPx * 0.16f),
            )
            // The cell reads as a well rather than as a tile: a shadow along its top edge
            // where the light stops, and a catchlight along its foot. Both are inside the
            // cell, so an empty board gains depth without gaining decoration that would
            // compete with the glass that lands in it.
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.22f),
                        Color.Transparent,
                    ),
                    startY = topLeft.y,
                    endY = topLeft.y + geo.cellPx * 0.58f,
                ),
                topLeft = topLeft,
                size = geo.sizePx(),
                cornerRadius = CornerRadius(geo.cellPx * 0.16f, geo.cellPx * 0.16f),
            )
            drawLine(
                color = wellEdge.copy(alpha = 0.30f),
                start = Offset(topLeft.x + geo.cellPx * 0.22f, topLeft.y + geo.cellPx - 1f),
                end = Offset(topLeft.x + geo.cellPx * 0.78f, topLeft.y + geo.cellPx - 1f),
                strokeWidth = 1f,
            )
            drawRoundRect(
                color = wellEdge.copy(alpha = 0.55f),
                topLeft = topLeft,
                size = geo.sizePx(),
                cornerRadius = CornerRadius(geo.cellPx * 0.16f, geo.cellPx * 0.16f),
                style = Stroke(width = 1f),
            )
        }
    }
}

/**
 * The one function that decides where a held piece would land.
 *
 * Two faults met here, and both refused a legal drop rather than merely making it awkward:
 *
 * 1. **The cell under the finger was measured with the wrong padding.** The board draws its
 *    cells inside a 2% *board* padding, but the origin was computed by subtracting 2% of a
 *    *cell*; the missing pixels biased every drop by most of a cell, and the bias grew
 *    with the board. A 3×3 piece could be refused while the hole it was aimed at sat a
 *    cell away.
 * 2. **A near miss was a refusal.** The origin was clamped and then tested once, so a
 *    release a fraction of a cell off a genuinely legal position was rejected — the larger
 *    the piece, the fewer origins exist and the more often the drop "would not land
 *    although there was room".
 *
 * The origin is now read from the touched cell using the board's real padding, a tap is
 * read as the piece's top-left and a drag as the piece's centre, and when that origin is
 * not legal the **nearest legal origin within one cell** is used instead. The preview
 * draws the snapped cells, so a release lands exactly where the ghost is.
 */
internal fun resolvePreview(
    state: GameState,
    slot: Int,
    piece: Piece,
    pointerLocal: Offset,
    geometry: BoardGeometry,
    /** The board's own padding in pixels: the inset its cells are drawn inside. */
    padPx: Float,
    thumbOffsetPx: Float,
    snapToCell: Boolean = false,
): PlacementPreview {
    val shape = piece.shape
    val stride = geometry.cellPx + geometry.gapPx
    val anchor = Offset(
        pointerLocal.x,
        if (snapToCell) pointerLocal.y else pointerLocal.y - thumbOffsetPx,
    )

    val anchorX = ((anchor.x - padPx) / stride).roundToInt()
    val anchorY = ((anchor.y - padPx) / stride).roundToInt()
    // A tap places the piece's top-left; a drag centres it on the finger. One rule per
    // gesture, so the meaning of a touch no longer changes with the piece's width.
    val wantedX = if (snapToCell) anchorX else anchorX - (shape.width - 1) / 2
    val wantedY = if (snapToCell) anchorY else anchorY - (shape.height - 1) / 2

    val clampedX = wantedX.coerceIn(0, (state.board.width - shape.width).coerceAtLeast(0))
    val clampedY = wantedY.coerceIn(0, (state.board.height - shape.height).coerceAtLeast(0))
    val nearest = PlacementRules.nearestOrigin(
        board = state.board,
        shape = shape,
        x = clampedX,
        y = clampedY,
        radius = 1,
    )
    val originX = nearest?.x ?: clampedX
    val originY = nearest?.y ?: clampedY

    val valid = PlacementRules.canPlace(state.board, shape, originX, originY)
    val cells = PlacementRules.absoluteCells(shape, originX, originY)

    val lineCells = if (!valid) {
        emptySet()
    } else {
        var probe = state.board
        for (coord in cells) probe = probe.with(coord, piece.toCell())
        val rows = probe.fullRows()
        val columns = probe.fullColumns()
        val highlighted = LinkedHashSet<Coord>()
        for (y in rows) highlighted.addAll(probe.rowCoords(y))
        for (x in columns) highlighted.addAll(probe.columnCoords(x))
        highlighted
    }

    return PlacementPreview(
        slot = slot,
        originX = originX,
        originY = originY,
        isValid = valid,
        cells = cells,
        lineCells = lineCells,
        color = piece.color,
        material = piece.material,
    )
}
