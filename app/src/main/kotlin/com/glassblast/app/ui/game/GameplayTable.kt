package com.glassblast.app.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.shadow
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
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.glassFamilyOf
import com.glassblast.app.ui.theme.glassPanelFill
import com.glassblast.app.ui.theme.glassPanelRim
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
        return resolvePreview(state, slot, piece, local, geo, thumbOffsetPx)
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(GlassSpacing.md),
    ) {
        // --- Board ---------------------------------------------------------------
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .onGloballyPositioned { coordinates ->
                    boardCoords = coordinates
                    boardWidthPx = coordinates.size.width.toFloat()
                }
                .shadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(GlassRadii.lg),
                    ambientColor = palette.primary.copy(alpha = 0.52f),
                    spotColor = palette.primary.copy(alpha = 0.72f),
                )
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF542A91).copy(alpha = 0.98f),
                            Color(0xFF2E155F).copy(alpha = 0.99f),
                            Color(0xFF1A0B3B),
                        ),
                    ),
                    RoundedCornerShape(GlassRadii.lg),
                )
                .border(
                    1.2.dp,
                    Brush.linearGradient(
                        listOf(
                            Color(0xFFF5D0FE).copy(alpha = 0.86f),
                            Color(0xFFA78BFA).copy(alpha = 0.58f),
                            Color(0xFF6D28D9).copy(alpha = 0.92f),
                        ),
                    ),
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
                        drawRoundRect(
                            color = tint.copy(alpha = if (active.isValid) 0.95f else 0.8f),
                            topLeft = topLeft,
                            size = geo.sizePx(),
                            cornerRadius = CornerRadius(geo.cellPx * 0.16f, geo.cellPx * 0.16f),
                            style = Stroke(width = geo.cellPx * 0.06f),
                        )
                    }
                    // Lines that would clear: the design's cyan "line ready" ring.
                    if (active.isValid) {
                        for (coord in active.lineCells) {
                            val topLeft = cellTopLeft(geo, coord.x, coord.y, boardWidthPx * 0.02f)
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

        // --- Crystal piece vault -------------------------------------------------
        // A constructed, recessed tray gives the three playable pieces a deliberate home.
        // The cells and drag targets are unchanged; only their presentation is upgraded.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF452078).copy(alpha = 0.98f), Color(0xFF1B0B38)),
                    ),
                    RoundedCornerShape(22.dp),
                )
                .border(
                    1.2.dp,
                    Brush.linearGradient(
                        listOf(Color(0xFFE9D5FF).copy(alpha = 0.78f), Color(0xFFA855F7).copy(alpha = 0.52f), Color(0xFF6D28D9).copy(alpha = 0.88f)),
                    ),
                    RoundedCornerShape(22.dp),
                )
                .padding(horizontal = GlassSpacing.sm, vertical = GlassSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(GlassSpacing.xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = GlassSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "CRYSTAL VAULT",
                    style = GlassTheme.type.labelSmall,
                    color = Color(0xFFF3E8FF),
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${state.slots.count { it != null }} PIECES",
                    style = GlassTheme.type.labelSmall,
                    color = Color(0xFFD8B4FE),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 70.dp),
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
                            if (selectedSlot != null) onPickup()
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
            .heightIn(min = 76.dp)
            .background(
                Brush.verticalGradient(
                    if (selected) {
                        listOf(Color(0xFF8B5CF6), Color(0xFF4C1D95))
                    } else {
                        listOf(Color(0xFF35175F), Color(0xFF1C0C37))
                    },
                ),
                RoundedCornerShape(GlassRadii.md),
            )
            .border(
                width = if (selected) 1.8.dp else 1.dp,
                brush = Brush.linearGradient(
                    if (selected) {
                        listOf(Color(0xFFF5D0FE), Color(0xFFC4B5FD), Color(0xFF34D399))
                    } else {
                        listOf(Color(0xFFE9D5FF).copy(alpha = 0.52f), Color(0xFF8B5CF6).copy(alpha = 0.42f))
                    },
                ),
                shape = RoundedCornerShape(GlassRadii.md),
            )
            .onGloballyPositioned { coords = it }
            .then(
                if (piece == null) {
                    Modifier
                } else {
                    Modifier
                        .pointerInput(piece.instanceId) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val root = coords?.localToRoot(offset) ?: return@detectDragGestures
                                    onDragStart(piece, root)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val root = coords?.localToRoot(change.position) ?: return@detectDragGestures
                                    onDrag(root)
                                },
                                onDragEnd = { onDragEnd() },
                                onDragCancel = { onDragEnd() },
                            )
                        }
                        .pointerInput(piece.instanceId) {
                            detectTapGestures { onTap() }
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
                        .height(56.dp)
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
 * [pointerLocal] is the finger in board-local pixels. The piece floats a thumb's height
 * above the finger so it never covers the cells being judged — the single biggest cause of
 * accidental placement in games like this — and the origin is then snapped to the nearest
 * cell and clamped to the board.
 */
internal fun resolvePreview(
    state: GameState,
    slot: Int,
    piece: Piece,
    pointerLocal: Offset,
    geometry: BoardGeometry,
    thumbOffsetPx: Float,
    snapToCell: Boolean = false,
): PlacementPreview {
    val shape = piece.shape
    val stride = geometry.cellPx + geometry.gapPx
    val anchor = Offset(
        pointerLocal.x,
        if (snapToCell) pointerLocal.y else pointerLocal.y - thumbOffsetPx,
    )

    val halfWidth = shape.width * stride / 2f
    val halfHeight = shape.height * stride / 2f
    val topLeftX = anchor.x - halfWidth
    val topLeftY = anchor.y - halfHeight

    val rawX = if (snapToCell) {
        ((pointerLocal.x - geometry.cellPx * 0.02f) / stride).roundToInt() - shape.width / 2
    } else {
        (topLeftX / stride).roundToInt()
    }
    val rawY = if (snapToCell) {
        ((pointerLocal.y - geometry.cellPx * 0.02f) / stride).roundToInt() - shape.height / 2
    } else {
        (topLeftY / stride).roundToInt()
    }

    // Clamping keeps edge drops usable without ever inventing an illegal position: the
    // validity test below is still the real rule.
    val originX = rawX.coerceIn(0, (state.board.width - shape.width).coerceAtLeast(0))
    val originY = rawY.coerceIn(0, (state.board.height - shape.height).coerceAtLeast(0))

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
