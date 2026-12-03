package com.glassblast.engine.piece

import com.glassblast.engine.core.Cell
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.glass.GlassMaterial

/** A cell position relative to a piece's own top-left corner. */
data class CellOffset(val dx: Int, val dy: Int)

/**
 * A polyomino.
 *
 * Shapes are pure data: an id, a set of cell offsets normalised so the minimum x and y are
 * both zero, and a generation weight. Rotation is deliberately *not* applied implicitly.
 * Every shape in the launch library is [rotationAllowed] = false — fixed orientation is
 * what keeps a Block-Blast-style board readable and keeps the fairness maths honest.
 * [rotateClockwise] exists so rotation can be evaluated as a separate, opt-in feature
 * without reshaping the rest of the engine.
 */
class PieceShape(
    val id: String,
    val displayName: String,
    val offsets: List<CellOffset>,
    val weight: Int,
    val rotationAllowed: Boolean = false,
) {
    init {
        require(offsets.isNotEmpty()) { "Shape $id has no cells" }
        require(weight > 0) { "Shape $id must have a positive generation weight" }
        require(offsets.all { it.dx >= 0 && it.dy >= 0 }) {
            "Shape $id is not normalised to a zero origin"
        }
    }

    val cellCount: Int get() = offsets.size

    val width: Int = offsets.maxOf { it.dx } + 1

    val height: Int = offsets.maxOf { it.dy } + 1

    /** True when the shape occupies every cell of its bounding box. */
    val isRectangle: Boolean = cellCount == width * height

    fun containsCell(dx: Int, dy: Int): Boolean = offsets.any { it.dx == dx && it.dy == dy }

    /** Quarter-turn clockwise, re-normalised so the minimum offset is zero. */
    fun rotateClockwise(): PieceShape {
        val rotated = offsets.map { CellOffset(dx = height - 1 - it.dy, dy = it.dx) }
        val minX = rotated.minOf { it.dx }
        val minY = rotated.minOf { it.dy }
        return PieceShape(
            id = "$id@r90",
            displayName = displayName,
            offsets = rotated.map { CellOffset(it.dx - minX, it.dy - minY) },
            weight = weight,
            rotationAllowed = rotationAllowed,
        )
    }

    override fun toString(): String = id
}

/**
 * A concrete piece handed to the player.
 *
 * [slot] is its index in the three-slot dock; [instanceId] exists so the UI can drive
 * per-piece animations without comparing shapes.
 */
data class Piece(
    val instanceId: Long,
    val shape: PieceShape,
    val color: GlassColor,
    val material: GlassMaterial = GlassMaterial.NORMAL,
) {
    val cellCount: Int get() = shape.cellCount

    fun toCell(): Cell = Cell.of(color, material)
}
