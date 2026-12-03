package com.glassblast.engine.fall

import com.glassblast.engine.core.Cell
import com.glassblast.engine.core.Coord
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.piece.CellOffset
import com.glassblast.engine.piece.PieceShape
import com.glassblast.engine.piece.PlacementRules
import com.glassblast.engine.rng.Rng

/**
 * One of the seven falling shapes, with its four orientation states.
 *
 * The states are precomputed once from the shape's own geometry through
 * [PieceShape.rotateClockwise], so a rotation can never drift from the shape it belongs to
 * and a save can record the orientation as a small index rather than a whole cell list.
 */
class CascadeShape(
    val id: String,
    val displayName: String,
    val color: GlassColor,
    val states: List<PieceShape>,
) {
    init {
        require(states.isNotEmpty()) { "Shape $id has no orientation states" }
    }

    /** Cells in the spawn orientation. */
    val cellCount: Int get() = states.first().cellCount

    /** The widest or tallest span across every orientation, in cells. */
    val span: Int get() = states.maxOf { maxOf(it.width, it.height) }

    fun state(rotation: Int): PieceShape {
        val size = states.size
        val index = ((rotation % size) + size) % size
        return states[index]
    }

    fun widthAt(rotation: Int): Int = state(rotation).width

    fun heightAt(rotation: Int): Int = state(rotation).height

    override fun toString(): String = id
}

/**
 * The falling library.
 *
 * Seven shapes, one of every polyomino family a falling game needs, all of them rotatable.
 * The colour of a shape is fixed for the whole run: it is what makes a piece recognisable
 * after it has locked, and what the colour objectives count. Shape is the gameplay identity,
 * colour is secondary — which is why two shapes may share a colour and no shape ever changes
 * colour mid-run.
 */
object CascadeShapes {

    private const val ORIENTATIONS = 4

    private data class Spec(
        val id: String,
        val name: String,
        val color: GlassColor,
        val rows: List<String>,
    )

    private val specs: List<Spec> = listOf(
        Spec("i", "Bar", GlassColor.CYAN, listOf("####")),
        Spec("o", "Square", GlassColor.AMBER, listOf("##", "##")),
        Spec("t", "Tee", GlassColor.AMETHYST, listOf("###", ".#.")),
        Spec("s", "Zigzag", GlassColor.EMERALD, listOf(".##", "##.")),
        Spec("z", "Zagzig", GlassColor.RUBY, listOf("##.", ".##")),
        Spec("j", "Jay", GlassColor.SAPPHIRE, listOf("#..", "###")),
        Spec("l", "Ell", GlassColor.CYAN, listOf("..#", "###")),
    )

    /** Every shape, indexed by [CascadePiece.shapeIndex]. Built once. */
    val all: List<CascadeShape> = specs.map { spec ->
        require(spec.rows.isNotEmpty()) { "Shape ${spec.id} has no rows" }
        require(spec.rows.all { it.length == spec.rows.first().length }) {
            "Shape ${spec.id} has ragged rows"
        }
        val offsets = buildList {
            spec.rows.forEachIndexed { dy, row ->
                row.forEachIndexed { dx, ch ->
                    if (ch == '#') add(CellOffset(dx, dy))
                }
            }
        }

        var state = PieceShape(
            id = spec.id,
            displayName = spec.name,
            offsets = offsets,
            weight = 1,
            rotationAllowed = true,
        )
        val states = ArrayList<PieceShape>(ORIENTATIONS)
        repeat(ORIENTATIONS) {
            states.add(state)
            state = state.rotateClockwise()
        }
        CascadeShape(spec.id, spec.name, spec.color, states)
    }

    val size: Int get() = all.size

    fun byIndex(index: Int): CascadeShape? = all.getOrNull(index)

    fun requireIndex(index: Int): CascadeShape =
        all.getOrNull(index) ?: throw IllegalArgumentException("Unknown falling shape $index")
}

/**
 * A falling piece: which shape, and which of its four orientations.
 *
 * [rotation] is kept inside `0 until states.size` at all times, so two states that look the
 * same are the same state, and a save cannot record an orientation that does not exist.
 */
data class CascadePiece(val shapeIndex: Int, val rotation: Int = 0) {

    init {
        require(shapeIndex in CascadeShapes.all.indices) { "Unknown falling shape $shapeIndex" }
    }

    val shape: CascadeShape get() = CascadeShapes.all[shapeIndex]

    val color: GlassColor get() = shape.color

    val form: PieceShape get() = shape.state(rotation)

    val cellCount: Int get() = form.cellCount

    /** Quarter turn, normalised back into the shape's own orientation range. */
    fun rotated(clockwise: Boolean): CascadePiece {
        val count = shape.states.size
        val next = if (clockwise) {
            (rotation + 1) % count
        } else {
            (rotation + count - 1) % count
        }
        return copy(rotation = next)
    }

    fun toCell(): Cell = Cell.of(color)
}

/** A piece in flight: its identity and the top-left cell of its bounding box. */
data class ActivePiece(val piece: CascadePiece, val x: Int, val y: Int) {

    val form: PieceShape get() = piece.form

    val color: GlassColor get() = piece.color

    fun cells(): List<Coord> = PlacementRules.absoluteCells(form, x, y)

    fun movedTo(newX: Int, newY: Int): ActivePiece = copy(x = newX, y = newY)

    fun rotated(clockwise: Boolean): ActivePiece = copy(piece = piece.rotated(clockwise))
}

/** What one gravity step did, so the caller knows whether a cell moved. */
data class CascadeInput(val state: CascadeState, val accepted: Boolean) {
    val moved: Boolean get() = accepted
}

/** What one locked piece did. Everything the presentation layer needs to animate and speak. */
data class CascadeStep(
    val state: CascadeState,
    val locked: Int = 0,
    val clearedRows: List<Int> = emptyList(),
    val shattered: List<com.glassblast.engine.rules.ShatteredCell> = emptyList(),
    val destroyedObstacles: List<Coord> = emptyList(),
    val awards: List<CascadeAward> = emptyList(),
    val levelUp: Boolean = false,
) {
    val totalPoints: Int get() = awards.sumOf { it.breakdown.total }

    val latestAward: CascadeAward? get() = awards.lastOrNull()

    val didClear: Boolean get() = clearedRows.isNotEmpty()

    val collapsed: Boolean get() = locked > 0

    companion object {
        fun idle(state: CascadeState): CascadeStep = CascadeStep(state)
    }
}

/**
 * The shape bag.
 *
 * A seven-bag randomiser, in the same spirit as the placement generator's fairness rule: every
 * bag of seven pieces contains each shape exactly once, so a run can never deal the same shape
 * four times while another is withheld, and no shape is ever missing for long enough to make a
 * level unwinnable for reasons the player could not see.
 *
 * The bag is fully deterministic given the RNG state, and the RNG state is saved, so a restored
 * game deals the same pieces it was going to deal.
 */
object CascadeBag {

    /** One of every shape in a bag. A getter, not a constant: it reads the shape library. */
    val BAG_SIZE: Int = CascadeShapes.size

    /** How many upcoming shapes are held in the queue. */
    const val PREVIEW: Int = 5

    data class Deal(
        val upcoming: List<CascadePiece>,
        val bag: List<Int>,
        val rngState: Long,
    )

    /** Fills [upcoming] up to [count] pieces, shuffling fresh bags as needed. */
    fun deal(
        bag: List<Int>,
        upcoming: List<CascadePiece>,
        rngState: Long,
        count: Int = PREVIEW,
    ): Deal {
        var workingBag = bag
        var workingRng = rngState
        val queued = upcoming.toMutableList()
        var guard = 0
        while (queued.size < count && guard < MAX_FILL) {
            if (workingBag.isEmpty()) {
                val rng = Rng.fromState(workingRng)
                workingBag = shuffled(rng)
                workingRng = rng.stateValue
            }
            queued.add(CascadePiece(workingBag.first()))
            workingBag = workingBag.drop(1)
            guard++
        }
        return Deal(queued.toList(), workingBag, workingRng)
    }

    /** A Fisher-Yates shuffle of one bag, drawn from the game's own RNG. */
    fun shuffled(rng: Rng): List<Int> {
        val order = MutableList(BAG_SIZE) { it }
        for (i in order.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val swap = order[i]
            order[i] = order[j]
            order[j] = swap
        }
        return order.toList()
    }

    private const val MAX_FILL = 256
}
