package com.glassblast.engine.fall

import com.glassblast.engine.core.Board
import com.glassblast.engine.core.Cell
import com.glassblast.engine.game.Objective
import com.glassblast.engine.game.ObjectiveKind
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.save.SaveFormatException

/**
 * The save format for the falling mode.
 *
 * A save records the *logical* position: the field's glass and panes, the piece in flight,
 * the queue and the remaining bag, the gravity accumulator, the RNG state that continues the
 * bag, and every counter. It never records a picture, which is why a restored run resumes
 * with the same pieces, the same speed and the same score.
 *
 * The format is line-based, versioned and dependency-free, exactly like the placement save:
 * a version mismatch is a clean rejection, never a corrupt field.
 */
object CascadeCodec {

    private const val HEADER = "GBCASC"

    /**
     * Version 2 adds the field's height, because the falling field became taller than it is
     * wide. A version 1 save is rejected cleanly rather than read as the wrong shape.
     */
    private const val VERSION = 2
    private const val SEPARATOR = '|'
    private const val LIST = ';'
    private const val NONE = "-"

    fun encode(state: CascadeState): String = buildString {
        append(HEADER).append(' ').append(VERSION).append('\n')
        append(encodeConfig(state.config)).append('\n')
        append(encodeState(state)).append('\n')
    }

    fun decode(text: String): CascadeState {
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.size < 3) throw SaveFormatException("Cascade save is truncated")

        val header = lines[0].split(' ')
        if (header.size != 2 || header[0] != HEADER) {
            throw SaveFormatException("Not a Glass Blast cascade save")
        }
        val version = header[1].toIntOrNull()
            ?: throw SaveFormatException("Cascade save version is not a number")
        if (version != VERSION) {
            throw SaveFormatException("Cascade save version $version is not supported")
        }

        return try {
            val config = decodeConfig(lines[1])
            decodeState(lines[2], config)
        } catch (error: SaveFormatException) {
            throw error
        } catch (error: Exception) {
            throw SaveFormatException("Cascade save is malformed: ${error.message}")
        }
    }

    // --- config ------------------------------------------------------------------

    private fun encodeConfig(config: CascadeConfig): String = listOf(
        config.columns.toString(),
        config.rows.toString(),
        config.seed.toString(),
        config.startLevel.toString(),
        config.linesPerLevel.toString(),
        config.objective
            ?.let { "${it.kind.name}:${it.target}:${it.color?.id ?: 0}" }
            .orEmpty(),
        (config.levelId ?: -1).toString(),
        sanitize(config.title),
        sanitize(config.subtitle),
        config.obstacles.joinToString(LIST.toString()) { "${it.x}:${it.y}:${it.kind.id}" },
        config.blackHole
            ?.let { "${it.x}:${it.y}:${it.width}:${it.height}" }
            ?: NONE,
    ).joinToString(SEPARATOR.toString())

    private fun decodeConfig(line: String): CascadeConfig {
        val parts = line.split(SEPARATOR)
        if (parts.size < 11) throw SaveFormatException("Cascade config is incomplete")

        val columns = parts[0].toIntOrNull()
            ?: throw SaveFormatException("Field width is not a number")
        val rows = parts[1].toIntOrNull()
            ?: throw SaveFormatException("Field height is not a number")
        val seed = parts[2].toLongOrNull()
            ?: throw SaveFormatException("Seed is not a number")
        val startLevel = parts[3].toIntOrNull()
            ?: throw SaveFormatException("Starting level is not a number")
        val linesPerLevel = parts[4].toIntOrNull()
            ?: throw SaveFormatException("Lines per level is not a number")

        val objective = parts[5].ifEmpty { null }?.let { raw ->
            val bits = raw.split(':')
            if (bits.size != 3) throw SaveFormatException("Objective is malformed")
            Objective(
                kind = runCatching { ObjectiveKind.valueOf(bits[0]) }
                    .getOrElse { throw SaveFormatException("Unknown objective ${bits[0]}") },
                target = bits[1].toIntOrNull()
                    ?: throw SaveFormatException("Objective target is not a number"),
                color = GlassColor.byId(bits[2].toIntOrNull() ?: 0),
            )
        }

        val obstacles = if (parts[9].isEmpty()) {
            emptyList()
        } else {
            parts[9].split(LIST).mapNotNull { entry ->
                val bits = entry.split(':')
                if (bits.size != 3) return@mapNotNull null
                BlockCell(
                    x = bits[0].toIntOrNull() ?: return@mapNotNull null,
                    y = bits[1].toIntOrNull() ?: return@mapNotNull null,
                    kind = BlockKind.byId(bits[2].toIntOrNull() ?: 1),
                )
            }
        }

        val blackHole = parts[10].takeIf { it != NONE && it.isNotEmpty() }?.let { raw ->
            val bits = raw.split(':')
            if (bits.size != 4) throw SaveFormatException("Black hole is malformed")
            BlackHole(
                x = bits[0].toIntOrNull() ?: throw SaveFormatException("Void x is not a number"),
                y = bits[1].toIntOrNull() ?: throw SaveFormatException("Void y is not a number"),
                width = bits[2].toIntOrNull() ?: 2,
                height = bits[3].toIntOrNull() ?: 2,
            )
        }

        val levelId = parts[6].toIntOrNull() ?: -1
        return GameConfigGuard.safe {
            CascadeConfig(
                seed = seed,
                columns = columns,
                rows = rows,
                startLevel = startLevel,
                linesPerLevel = linesPerLevel,
                objective = objective,
                obstacles = obstacles,
                blackHole = blackHole,
                levelId = if (levelId >= 0) levelId else null,
                title = parts[7],
                subtitle = parts[8],
            )
        }
    }

    // --- state -------------------------------------------------------------------

    private fun encodeState(state: CascadeState): String = listOf(
        state.score.toString(),
        state.linesCleared.toString(),
        state.level.toString(),
        state.combo.toString(),
        state.bestCombo.toString(),
        state.locks.toString(),
        state.dropAccumMs.toString(),
        state.status.name,
        state.rngState.toString(),
        state.bag.joinToString(","),
        encodeQueue(state.queue),
        encodeActive(state.active),
        encodeColors(state.colorClears),
        state.field.board.rawCells().joinToString(","),
        state.field.rawBlocks().joinToString(","),
        state.shatteredCells.toString(),
    ).joinToString(SEPARATOR.toString())

    private fun decodeState(line: String, config: CascadeConfig): CascadeState {
        val parts = line.split(SEPARATOR)
        if (parts.size < 16) throw SaveFormatException("Cascade state is incomplete")

        val size = config.columns * config.rows
        val glass = decodeIntArray(parts[13], size)
        val blocks = decodeIntArray(parts[14], size)
        val field = FallField.of(config.columns, config.rows, glass, blocks)

        // A field whose glass sits on a pane or in the void is not a position this game can
        // reach; it can only be a corrupt save, and it is rejected rather than drawn.
        for (y in 0 until config.rows) {
            for (x in 0 until config.columns) {
                if (field.blockAt(x, y) != BlockKind.FREE && field.glassAt(x, y).isOccupied) {
                    throw SaveFormatException("Glass is sealed inside a blocked cell at ($x,$y)")
                }
            }
        }

        // A piece in flight must sit on free cells: the engine moves one only where the
        // field is vacant and ends the run rather than placing one that is not.
        val active = decodeActive(parts[11], field)
        val queue = decodeQueue(parts[10])
        val status = runCatching { FallStatus.valueOf(parts[7]) }
            .getOrElse { FallStatus.PLAYING }

        return CascadeState(
            config = config,
            field = field,
            active = active,
            queue = queue,
            bag = decodeBag(parts[9]),
            score = intOf(parts[0], "score"),
            linesCleared = intOf(parts[1], "lines"),
            level = intOf(parts[2], "level").coerceIn(1, CascadeSpeed.maxLevel),
            combo = intOf(parts[3], "combo"),
            bestCombo = intOf(parts[4], "best combo"),
            locks = intOf(parts[5], "locks"),
            dropAccumMs = parts[6].toLongOrNull()
                ?: throw SaveFormatException("Gravity accumulator is not a number"),
            status = status,
            rngState = parts[8].toLongOrNull()
                ?: throw SaveFormatException("RNG state is not a number"),
            colorClears = decodeColors(parts[12]),
            shatteredCells = parts[15].toIntOrNull()
                ?: throw SaveFormatException("The shattered count is not a number"),
        )
    }

    private fun encodeQueue(queue: List<CascadePiece>): String =
        if (queue.isEmpty()) NONE else queue.joinToString(",") { "${it.shapeIndex}:${it.rotation}" }

    private fun decodeQueue(raw: String): List<CascadePiece> {
        if (raw == NONE || raw.isEmpty()) return emptyList()
        return raw.split(',').map { entry ->
            val bits = entry.split(':')
            if (bits.size != 2) throw SaveFormatException("Queue entry is malformed")
            val index = bits[0].toIntOrNull()
                ?: throw SaveFormatException("Queue shape is not a number")
            if (index !in CascadeShapes.all.indices) {
                throw SaveFormatException("Unknown falling shape $index")
            }
            CascadePiece(shapeIndex = index, rotation = bits[1].toIntOrNull() ?: 0)
        }
    }

    private fun encodeActive(active: ActivePiece?): String =
        if (active == null) {
            NONE
        } else {
            "${active.piece.shapeIndex}:${active.piece.rotation}:${active.x}:${active.y}"
        }

    private fun decodeActive(raw: String, field: FallField): ActivePiece? {
        if (raw == NONE || raw.isEmpty()) return null
        val bits = raw.split(':')
        if (bits.size != 4) throw SaveFormatException("Falling piece is malformed")
        val index = bits[0].toIntOrNull()
            ?: throw SaveFormatException("Falling shape is not a number")
        if (index !in CascadeShapes.all.indices) {
            throw SaveFormatException("Unknown falling shape $index")
        }
        val active = ActivePiece(
            piece = CascadePiece(shapeIndex = index, rotation = bits[1].toIntOrNull() ?: 0),
            x = bits[2].toIntOrNull() ?: throw SaveFormatException("Falling x is not a number"),
            y = bits[3].toIntOrNull() ?: throw SaveFormatException("Falling y is not a number"),
        )
        for (coord in active.cells()) {
            if (!field.isVacant(coord.x, coord.y)) {
                throw SaveFormatException("The falling piece overlaps a filled cell at $coord")
            }
        }
        return active
    }

    private fun decodeBag(raw: String): List<Int> {
        if (raw.isEmpty()) return emptyList()
        return raw.split(',').map { entry ->
            val index = entry.toIntOrNull()
                ?: throw SaveFormatException("Bag entry is not a number")
            if (index !in CascadeShapes.all.indices) {
                throw SaveFormatException("Unknown falling shape $index")
            }
            index
        }
    }

    private fun encodeColors(map: Map<GlassColor, Int>): String =
        map.entries.joinToString(",") { "${it.key.id}=${it.value}" }

    private fun decodeColors(raw: String): Map<GlassColor, Int> {
        if (raw.isEmpty()) return emptyMap()
        val result = LinkedHashMap<GlassColor, Int>()
        for (entry in raw.split(',')) {
            val bits = entry.split('=')
            if (bits.size != 2) continue
            val color = GlassColor.byId(bits[0].toIntOrNull() ?: 0) ?: continue
            result[color] = bits[1].toIntOrNull() ?: continue
        }
        return result
    }

    private fun decodeIntArray(raw: String, expected: Int): IntArray {
        val values = raw.split(',')
        if (values.size != expected) {
            throw SaveFormatException("Expected $expected cells, got ${values.size}")
        }
        return IntArray(values.size) { index ->
            values[index].toIntOrNull()
                ?: throw SaveFormatException("Cell $index is not a number")
        }
    }

    private fun intOf(raw: String, label: String): Int =
        raw.toIntOrNull() ?: throw SaveFormatException("The $label is not a number")

    /** Ids and titles must never be able to break the line structure. */
    private fun sanitize(value: String): String = value
        .replace(SEPARATOR, '/')
        .replace(LIST, '/')
        .replace('\n', ' ')
        .replace('\r', ' ')
}

/** A saved configuration is data from disk: a bad one must not crash the constructor. */
private object GameConfigGuard {
    fun safe(block: () -> CascadeConfig): CascadeConfig = try {
        block()
    } catch (error: IllegalArgumentException) {
        throw SaveFormatException("Cascade config is out of range: ${error.message}")
    }
}
