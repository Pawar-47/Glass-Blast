package com.glassblast.app.ui.game

import com.glassblast.engine.piece.ShapeLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The dock glyph maths, checked on the JVM for every shape in the library and for slots
 * from a tiny one to a very large one.
 *
 * The bug this replaces is stated as a property: a piece that is taller than it is wide must
 * still fit inside its container. The old implementation sized the Canvas by the piece's own
 * aspect ratio and the slot's width, so a 2×3 piece was drawn 1.5× the slot's width tall and
 * clipped. The property below would have failed on it immediately.
 */
class DockSizingTest {

    private val containers = listOf(
        48f to 48f,
        56f to 76f,
        76f to 56f,
        108f to 76f,
        96f to 96f,
        160f to 64f,
        64f to 160f,
        240f to 240f,
    )

    private fun preferred() = DockSizing.preferredCell(48f)

    @Test
    fun `every piece fits inside every container`() {
        for (shape in ShapeLibrary.all) {
            for ((width, height) in containers) {
                val layout = DockSizing.layout(
                    shapeWidth = shape.width,
                    shapeHeight = shape.height,
                    containerWidth = width,
                    containerHeight = height,
                    preferredCellPx = preferred(),
                )
                assertTrue("${shape.id} in ${width}x$height was empty", !layout.isEmpty)
                assertTrue(
                    "${shape.id} overflows ${width}x$height: ${layout.widthPx}",
                    layout.widthPx <= width + EPSILON,
                )
                assertTrue(
                    "${shape.id} overflows ${width}x$height: ${layout.heightPx}",
                    layout.heightPx <= height + EPSILON,
                )
            }
        }
    }

    @Test
    fun `every piece keeps its padding and is centred`() {
        for (shape in ShapeLibrary.all) {
            for ((width, height) in containers) {
                val layout = DockSizing.layout(
                    shapeWidth = shape.width,
                    shapeHeight = shape.height,
                    containerWidth = width,
                    containerHeight = height,
                    preferredCellPx = preferred(),
                )
                val padding = minOf(width, height) * DockSizing.PADDING_FRACTION
                assertTrue(
                    "${shape.id}: the glyph touches the left edge",
                    layout.originX >= padding - EPSILON,
                )
                assertTrue(
                    "${shape.id}: the glyph touches the right edge",
                    layout.originX + layout.widthPx <= width - padding + EPSILON,
                )
                assertTrue(
                    "${shape.id}: the glyph touches the top edge",
                    layout.originY >= padding - EPSILON,
                )
                assertEquals(
                    "${shape.id}: the glyph is not centred horizontally",
                    (width - layout.widthPx) / 2f,
                    layout.originX,
                    0.01f,
                )
                assertEquals(
                    "${shape.id}: the glyph is not centred vertically",
                    (height - layout.heightPx) / 2f,
                    layout.originY,
                    0.01f,
                )
            }
        }
    }

    @Test
    fun `small pieces stay balanced and large pieces shrink`() {
        val preferred = preferred()
        val dot = ShapeLibrary.requireShape("dot")
        val wide = ShapeLibrary.requireShape("i5h")
        val tall = ShapeLibrary.requireShape("o3")

        val roomy = DockSizing.layout(dot.width, dot.height, 240f, 240f, preferred)
        assertEquals("a single cell is capped, not inflated", preferred, roomy.cellPx, 0.01f)

        val narrow = DockSizing.layout(wide.width, wide.height, 96f, 96f, preferred)
        assertTrue(
            "a five-wide bar must shrink to its container",
            narrow.cellPx < preferred,
        )

        val shortSlot = DockSizing.layout(tall.width, tall.height, 108f, 60f, preferred)
        assertTrue("a three-tall square shrinks in a short slot", shortSlot.cellPx < preferred)
        assertTrue(shortSlot.heightPx <= 60f + EPSILON)
    }

    @Test
    fun `all pieces in one dock row share one cell size`() {
        // The three slots have the same size, so every piece whose span fits at the
        // preferred cell must be drawn with exactly that cell size — which is what makes the
        // row look like one dock rather than three rescales.
        val preferred = preferred()
        val shapes = ShapeLibrary.all.filter { it.width <= 2 && it.height <= 2 }
        assertTrue("there must be small shapes to compare", shapes.size >= 3)
        // The slot is derived from the preferred cell instead of being written as 96x76: a
        // slot that is too short for the preferred cell legitimately shrinks a two-tall piece,
        // so a fixed 96x76 pinned the value of OF_BOARD rather than the property in the name.
        // Sized from the cell, the container can hold every small piece at the preferred size,
        // which is the case this test is about.
        val slot = preferred * 3f
        val cells = shapes.map { shape ->
            DockSizing.layout(shape.width, shape.height, slot, slot, preferred).cellPx
        }
        assertEquals("small pieces share one cell size", 1, cells.distinct().size)
        assertEquals(preferred, cells.first(), 0.01f)
    }

    @Test
    fun `a two by three piece no longer overflows a short slot`() {
        // The reported bug, pinned: the slot is wide and short, the piece is tall.
        val shape = ShapeLibrary.requireShape("r2x3")
        val layout = DockSizing.layout(
            shapeWidth = shape.width,
            shapeHeight = shape.height,
            containerWidth = 108f,
            containerHeight = 56f,
            preferredCellPx = preferred(),
        )
        assertTrue(layout.heightPx <= 56f + EPSILON)
        assertTrue(layout.widthPx <= 108f + EPSILON)
        // The old sizing would have produced width = 108 and height = 162.
        assertTrue("the old sizing produced 1.5x the slot width", layout.heightPx < 162f)
    }

    @Test
    fun `an unmeasured container draws nothing rather than dividing by zero`() {
        val shape = ShapeLibrary.requireShape("dot")
        assertTrue(DockSizing.layout(1, 1, 0f, 0f, preferred()).isEmpty)
        assertTrue(DockSizing.layout(1, 1, 96f, 0f, preferred()).isEmpty)
        assertEquals(0f, DockSizing.preferredCell(0f), 0.0001f)
        assertEquals(0f, DockSizing.preferredCell(Float.NaN), 0.0001f)
        assertEquals(0f, DockSizing.preferredCell(Float.POSITIVE_INFINITY), 0.0001f)
        assertTrue(DockSizing.layout(shape.width, shape.height, 0f, 56f, 20f).isEmpty)
    }

    @Test
    fun `a cell position is offset by its own stride`() {
        val layout = DockSizing.layout(2, 2, 96f, 96f, 24f)
        val (x0, y0) = layout.cellTopLeft(0, 0)
        val (x1, y1) = layout.cellTopLeft(1, 1)
        assertEquals(layout.originX, x0, 0.0001f)
        assertEquals(layout.originY, y0, 0.0001f)
        assertEquals(layout.originX + layout.cellPx + layout.gapPx, x1, 0.0001f)
        assertEquals(layout.originY + layout.cellPx + layout.gapPx, y1, 0.0001f)
    }

    private companion object {
        /** Room for float rounding at container sizes of a few hundred pixels. */
        const val EPSILON = 0.02f
    }
}
