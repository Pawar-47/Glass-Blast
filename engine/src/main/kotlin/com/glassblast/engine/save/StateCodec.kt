package com.glassblast.engine.save

import com.glassblast.engine.core.Board
import com.glassblast.engine.core.Cell
import com.glassblast.engine.core.PresetCell
import com.glassblast.engine.game.GameConfig
import com.glassblast.engine.game.GameMode
import com.glassblast.engine.game.GameSession
import com.glassblast.engine.game.GameState
import com.glassblast.engine.game.GameStatus
import com.glassblast.engine.game.Objective
import com.glassblast.engine.game.ObjectiveKind
import com.glassblast.engine.generator.SpecialsProfile
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.glass.GlassMaterial
import com.glassblast.engine.piece.Piece
import com.glassblast.engine.piece.ShapeLibrary

/** Raised when a stored save cannot be trusted. The caller discards it. */
class SaveFormatException(message: String) : Exception(message)

/**
 * The save format.
 *
 * A save records the *logical* position — cell encodings, dock contents, counters, the RNG
 * state that continues the piece sequence, and the undo stack. It never records a picture
 * of the board, which is why a game restored from disk is exactly the game that was
 * interrupted: same pieces, same future pieces, same undo depth.
 *
 * The format is line-based, versioned and deliberately dependency-free: no serialisation
 * library, no schema migration framework, and nothing that could fail to load because a
 * library changed. A version mismatch is a clean rejection, never a corrupt board.
 */
object StateCodec {

    private const val HEADER = "GBSAVE"
    private const val VERSION = 1
    private const val UNDO_PREFIX = "U "
    private const val SEPARATOR = '|'
    private const val NONE = "-"

    fun encode(session: GameSession): String = buildString {
        append(HEADER).append(' ').append(VERSION).append('\n')
        append(encodeConfig(session.state.config)).append('\n')
        append(encodeState(session.state)).append('\n')
        for (snapshot in session.undoStack) {
            append(UNDO_PREFIX).append(encodeState(snapshot)).append('\n')
        }
    }

    fun decode(text: String): GameSession {
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.size < 3) throw SaveFormatException("Save is truncated")

        val header = lines[0].split(' ')
        if (header.size != 2 || header[0] != HEADER) {
            throw SaveFormatException("Not a Glass Blast save")
        }
        val version = header[1].toIntOrNull()
            ?: throw SaveFormatException("Save version is not a number")
        if (version != VERSION) {
            throw SaveFormatException("Save version $version is not supported")
        }

        return try {
            val config = decodeConfig(lines[1])
            val state = decodeState(lines[2], config)
            val undo = lines.drop(3)
                .filter { it.startsWith(UNDO_PREFIX) }
                .map { decodeState(it.removePrefix(UNDO_PREFIX), config) }
            GameSession(state, undo)
        } catch (error: SaveFormatException) {
            throw error
        } catch (error: Exception) {
            throw SaveFormatException("Save is malformed: ${error.message}")
        }
    }

    // --- config ------------------------------------------------------------------

    private fun encodeConfig(config: GameConfig): String = listOf(
        config.mode.name,
        config.boardSize.toString(),
        config.seed.toString(),
        config.undosAllowed.toString(),
        (config.moveLimit ?: -1).toString(),
        config.objective?.let { "${it.kind.name}:${it.target}:${it.color?.id ?: 0}" }.orEmpty(),
        encodeSpecials(config.specials),
        encodePresets(config.startingBoard),
        (config.levelId ?: -1).toString(),
        sanitize(config.title),
        sanitize(config.subtitle),
    ).joinToString(SEPARATOR.toString())

    private fun decodeConfig(line: String): GameConfig {
        val parts = line.split(SEPARATOR)
        if (parts.size < 11) throw SaveFormatException("Config is incomplete")

        val mode = runCatching { GameMode.valueOf(parts[0]) }
            .getOrElse { throw SaveFormatException("Unknown mode ${parts[0]}") }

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

        val levelId = parts[8].toIntOrNull() ?: -1
        return GameConfig(
            mode = mode,
            boardSize = parts[1].toIntOrNull()
                ?: throw SaveFormatException("Board size is not a number"),
            seed = parts[2].toLongOrNull()
                ?: throw SaveFormatException("Seed is not a number"),
            undosAllowed = parts[3].toIntOrNull() ?: 3,
            moveLimit = parts[4].toIntOrNull()?.takeIf { it >= 0 },
            objective = objective,
            specials = decodeSpecials(parts[6]),
            startingBoard = decodePresets(parts[7]),
            levelId = if (levelId >= 0) levelId else null,
            title = parts[9],
            subtitle = parts[10],
        )
    }

    private fun encodeSpecials(profile: SpecialsProfile): String =
        profile.materialWeights.entries
            .sortedBy { it.key.id }
            .joinToString(",") { "${it.key.id}=${it.value}" }

    private fun decodeSpecials(raw: String): SpecialsProfile {
        if (raw.isEmpty()) return SpecialsProfile.NormalOnly
        val weights = LinkedHashMap<GlassMaterial, Int>()
        for (entry in raw.split(',')) {
            val bits = entry.split('=')
            if (bits.size != 2) continue
            val material = GlassMaterial.byId(bits[0].toIntOrNull() ?: 1)
            val weight = bits[1].toIntOrNull() ?: continue
            if (weight > 0) weights[material] = weight
        }
        return if (weights.isEmpty()) {
            SpecialsProfile.NormalOnly
        } else {
            SpecialsProfile(weights)
        }
    }

    private fun encodePresets(cells: List<PresetCell>): String =
        cells.joinToString(",") { "${it.x}:${it.y}:${it.color.id}:${it.material.id}:${it.cracks}" }

    private fun decodePresets(raw: String): List<PresetCell> {
        if (raw.isEmpty()) return emptyList()
        val cells = ArrayList<PresetCell>()
        for (entry in raw.split(',')) {
            val bits = entry.split(':')
            if (bits.size != 5) continue
            val color = GlassColor.byId(bits[2].toIntOrNull() ?: 0) ?: continue
            cells.add(
                PresetCell(
                    x = bits[0].toIntOrNull() ?: continue,
                    y = bits[1].toIntOrNull() ?: continue,
                    color = color,
                    material = GlassMaterial.byId(bits[3].toIntOrNull() ?: 1),
                    cracks = (bits[4].toIntOrNull() ?: 0).coerceIn(0, Cell.MAX_CRACK_LEVEL),
                ),
            )
        }
        return cells
    }

    // --- state -------------------------------------------------------------------

    private fun encodeState(state: GameState): String = listOf(
        state.score.toString(),
        state.combo.toString(),
        state.bestCombo.toString(),
        state.moves.toString(),
        state.linesCleared.toString(),
        state.cellsCleared.toString(),
        state.undosLeft.toString(),
        state.status.name,
        state.rngState.toString(),
        state.nextPieceId.toString(),
        encodeColorClears(state.colorClears),
        state.board.rawCells().joinToString(","),
        encodeSlots(state.slots),
    ).joinToString(SEPARATOR.toString())

    private fun decodeState(line: String, config: GameConfig): GameState {
        val parts = line.split(SEPARATOR)
        if (parts.size < 13) throw SaveFormatException("State is incomplete")

        val board = decodeBoard(parts[11], config.boardSize)
        val status = runCatching { GameStatus.valueOf(parts[7]) }
            .getOrElse { GameStatus.PLAYING }

        return GameState(
            config = config,
            board = board,
            slots = decodeSlots(parts[12]),
            score = parts[0].toIntOrNull() ?: throw SaveFormatException("Score is not a number"),
            combo = parts[1].toIntOrNull() ?: 0,
            bestCombo = parts[2].toIntOrNull() ?: 0,
            moves = parts[3].toIntOrNull() ?: 0,
            linesCleared = parts[4].toIntOrNull() ?: 0,
            cellsCleared = parts[5].toIntOrNull() ?: 0,
            colorClears = decodeColorClears(parts[10]),
            undosLeft = parts[6].toIntOrNull() ?: config.effectiveUndoAllowance,
            status = status,
            rngState = parts[8].toLongOrNull() ?: config.seed,
            nextPieceId = parts[9].toLongOrNull() ?: 1L,
        )
    }

    private fun decodeBoard(raw: String, size: Int): Board {
        val values = raw.split(',')
        if (values.size != size * size) {
            throw SaveFormatException("Board has ${values.size} cells, expected ${size * size}")
        }
        val cells = IntArray(values.size)
        values.forEachIndexed { index, value ->
            cells[index] = value.toIntOrNull()
                ?: throw SaveFormatException("Board cell $index is not a number")
        }
        return Board.of(size, size, cells)
    }

    private fun encodeColorClears(map: Map<GlassColor, Int>): String =
        map.entries.joinToString(",") { "${it.key.id}=${it.value}" }

    private fun decodeColorClears(raw: String): Map<GlassColor, Int> {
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

    private fun encodeSlots(slots: List<Piece?>): String = slots.joinToString(",") { piece ->
        if (piece == null) {
            NONE
        } else {
            "${piece.shape.id}:${piece.color.id}:${piece.material.id}:${piece.instanceId}"
        }
    }

    private fun decodeSlots(raw: String): List<Piece?> {
        if (raw.isEmpty()) return listOf(null, null, null)
        return raw.split(',').map { entry ->
            if (entry == NONE) {
                null
            } else {
                val bits = entry.split(':')
                if (bits.size != 4) throw SaveFormatException("Dock entry is malformed")
                val shape = ShapeLibrary.byId[bits[0]]
                    ?: throw SaveFormatException("Unknown shape ${bits[0]}")
                Piece(
                    instanceId = bits[3].toLongOrNull() ?: 0L,
                    shape = shape,
                    color = GlassColor.byId(bits[1].toIntOrNull() ?: 0) ?: GlassColor.CYAN,
                    material = GlassMaterial.byId(bits[2].toIntOrNull() ?: 1),
                )
            }
        }
    }

    /** Defensive: ids and titles must never be able to break the line structure. */
    private fun sanitize(value: String): String = value
        .replace(SEPARATOR, '/')
        .replace('\n', ' ')
        .replace('\r', ' ')
}
