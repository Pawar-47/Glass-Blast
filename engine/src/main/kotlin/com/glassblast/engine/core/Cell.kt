package com.glassblast.engine.core

import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.glass.GlassMaterial

/**
 * A board coordinate. Origin is the top-left cell; x grows right, y grows down.
 */
data class Coord(val x: Int, val y: Int) {
    fun offsetBy(dx: Int, dy: Int): Coord = Coord(x + dx, y + dy)

    override fun toString(): String = "($x,$y)"
}

/**
 * One cell of the puzzle board, stored as a packed int so a board is a single [IntArray].
 *
 * Layout: bits 0..3 colour id, bits 4..7 material id, bits 8..9 crack level.
 * `0` is the empty cell and is the only encoding with no colour, which makes
 * `isEmpty` a single comparison.
 *
 * Cracks live in the cell itself rather than in a side table so that saving, loading and
 * undoing a position never has to keep two structures in step.
 */
@JvmInline
value class Cell(val raw: Int) {

    val isEmpty: Boolean get() = raw == 0

    val isOccupied: Boolean get() = raw != 0

    /** 1..6, or 0 for an empty cell. */
    val colorId: Int get() = raw and 0x0F

    /** 1..5, or 0 for an empty cell. */
    val materialId: Int get() = (raw shr 4) and 0x0F

    /** 0 = uncracked, up to [MAX_CRACK_LEVEL] = about to shatter. */
    val crackLevel: Int get() = (raw shr 8) and 0x03

    val isCracked: Boolean get() = crackLevel > 0

    val color: GlassColor get() = GlassColor.byId(colorId) ?: GlassColor.CYAN

    val material: GlassMaterial get() = GlassMaterial.byId(materialId)

    fun withColor(color: GlassColor): Cell =
        Cell(color.id or (materialId shl 4) or (crackLevel shl 8))

    fun withMaterial(material: GlassMaterial): Cell =
        Cell(colorId or (material.id shl 4) or (crackLevel shl 8))

    fun withCrackLevel(level: Int): Cell =
        Cell(colorId or (materialId shl 4) or (level.coerceIn(0, MAX_CRACK_LEVEL) shl 8))

    companion object {
        /** A cell at this crack level shatters on its next resonance quake. */
        const val MAX_CRACK_LEVEL: Int = 2

        val Empty: Cell = Cell(0)

        fun fromRaw(raw: Int): Cell = Cell(raw)

        fun of(
            color: GlassColor,
            material: GlassMaterial = GlassMaterial.NORMAL,
            crackLevel: Int = 0,
        ): Cell = Cell(
            color.id or
                (material.id shl 4) or
                (crackLevel.coerceIn(0, MAX_CRACK_LEVEL) shl 8),
        )
    }
}
