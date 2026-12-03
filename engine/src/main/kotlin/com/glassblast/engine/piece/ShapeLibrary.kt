package com.glassblast.engine.piece

/**
 * The shape library is authored as rows of '#' characters. That keeps the balance table
 * readable and reviewable — changing a weight or adding a shape is a one-line data edit,
 * never a code change.
 *
 * Weights were tuned for an 8x8 board: small flexible pieces are common, board-filling
 * 3x3 and 5-long bars are rare, and no shape appears so often that the dock repeats
 * itself.
 */
object ShapeLibrary {

    private data class Spec(
        val id: String,
        val name: String,
        val weight: Int,
        val rows: List<String>,
        val rotationAllowed: Boolean = false,
    )

    private val specs: List<Spec> = listOf(
        // --- Single cell -------------------------------------------------------------
        Spec("dot", "Single", weight = 5, rows = listOf("#")),

        // --- Straight runs -----------------------------------------------------------
        Spec("i2h", "Two across", weight = 9, rows = listOf("##")),
        Spec("i2v", "Two down", weight = 9, rows = listOf("#", "#")),
        Spec("i3h", "Three across", weight = 7, rows = listOf("###")),
        Spec("i3v", "Three down", weight = 7, rows = listOf("#", "#", "#")),
        Spec("i4h", "Four across", weight = 4, rows = listOf("####")),
        Spec("i4v", "Four down", weight = 4, rows = listOf("#", "#", "#", "#")),
        Spec("i5h", "Five across", weight = 2, rows = listOf("#####")),
        Spec("i5v", "Five down", weight = 2, rows = listOf("#", "#", "#", "#", "#")),

        // --- Squares and slabs -------------------------------------------------------
        Spec("o2", "Two by two", weight = 10, rows = listOf("##", "##")),
        Spec("o3", "Three by three", weight = 2, rows = listOf("###", "###", "###")),
        Spec("r3x2", "Three by two", weight = 3, rows = listOf("###", "###")),
        Spec("r2x3", "Two by three", weight = 3, rows = listOf("##", "##", "##")),

        // --- Corners (triomino) ------------------------------------------------------
        Spec("cornerTL", "Corner", weight = 6, rows = listOf("##", "#.")),
        Spec("cornerTR", "Corner", weight = 6, rows = listOf("##", ".#")),
        Spec("cornerBL", "Corner", weight = 6, rows = listOf("#.", "##")),
        Spec("cornerBR", "Corner", weight = 6, rows = listOf(".#", "##")),

        // --- L / J tetromino ---------------------------------------------------------
        Spec("lTL", "Long corner", weight = 4, rows = listOf("#.", "#.", "##")),
        Spec("lTR", "Long corner", weight = 4, rows = listOf(".#", ".#", "##")),
        Spec("lBL", "Long corner", weight = 4, rows = listOf("##", "#.", "#.")),
        Spec("lBR", "Long corner", weight = 4, rows = listOf("##", ".#", ".#")),
        Spec("lTopL", "Long corner", weight = 4, rows = listOf("###", "#..")),
        Spec("lTopR", "Long corner", weight = 4, rows = listOf("###", "..#")),
        Spec("lBottomL", "Long corner", weight = 4, rows = listOf("#..", "###")),
        Spec("lBottomR", "Long corner", weight = 4, rows = listOf("..#", "###")),

        // --- T tetromino -------------------------------------------------------------
        Spec("tUp", "Tee", weight = 3, rows = listOf("###", ".#.")),
        Spec("tDown", "Tee", weight = 3, rows = listOf(".#.", "###")),
        Spec("tLeft", "Tee", weight = 3, rows = listOf("#.", "##", "#.")),
        Spec("tRight", "Tee", weight = 3, rows = listOf(".#", "##", ".#")),

        // --- S / Z tetromino ---------------------------------------------------------
        Spec("sUp", "Zigzag", weight = 2, rows = listOf(".##", "##.")),
        Spec("sDown", "Zigzag", weight = 2, rows = listOf("##.", ".##")),
        Spec("sLeft", "Zigzag", weight = 2, rows = listOf("#.", "##", ".#")),
        Spec("sRight", "Zigzag", weight = 2, rows = listOf(".#", "##", "#.")),

        // --- Plus --------------------------------------------------------------------
        Spec("plus", "Plus", weight = 1, rows = listOf(".#.", "###", ".#.")),
    )

    /** Every shape, keyed by id. Built once; immutable thereafter. */
    val all: List<PieceShape> = specs.map { spec ->
        val offsets = buildList {
            spec.rows.forEachIndexed { dy, row ->
                row.forEachIndexed { dx, ch ->
                    if (ch == '#') add(CellOffset(dx, dy))
                }
            }
        }
        require(spec.rows.all { it.length == spec.rows.first().length }) {
            "Shape ${spec.id} has ragged rows"
        }
        PieceShape(
            id = spec.id,
            displayName = spec.name,
            offsets = offsets,
            weight = spec.weight,
            rotationAllowed = spec.rotationAllowed,
        )
    }

    val byId: Map<String, PieceShape> = all.associateBy { it.id }

    val totalWeight: Int = all.sumOf { it.weight }

    /** Largest piece in the library, in cells. Used for fairness sanity checks. */
    val largestCellCount: Int = all.maxOf { it.cellCount }

    /**
     * Shapes that can still be placed somewhere on a board with [freeCells] empty cells.
     * A shape larger than the number of free cells is impossible by definition.
     */
    fun feasibleShapes(freeCells: Int): List<PieceShape> = all.filter { it.cellCount <= freeCells }

    fun requireShape(id: String): PieceShape =
        byId[id] ?: throw IllegalArgumentException("Unknown shape id '$id'")
}
