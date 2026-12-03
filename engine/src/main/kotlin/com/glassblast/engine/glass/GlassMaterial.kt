package com.glassblast.engine.glass

/**
 * The glass materials the puzzle rules understand.
 *
 * Normal glass is the only material present in a fresh Classic game. The special
 * materials are introduced by Glass Journey levels and by the progressive unlocks of the
 * generator, so a first-time player only ever meets normal glass.
 */
enum class GlassMaterial(val id: Int, val displayName: String, val ruleSummary: String) {
    NORMAL(
        id = 1,
        displayName = "Glass",
        ruleSummary = "Clears with its line.",
    ),
    REINFORCED(
        id = 2,
        displayName = "Reinforced glass",
        ruleSummary = "Survives the first clear — the tempered frame strips away — then breaks.",
    ),
    FROSTED(
        id = 3,
        displayName = "Frosted glass",
        ruleSummary = "Thaws into clear glass when a piece is placed directly beside it.",
    ),
    PRISM(
        id = 4,
        displayName = "Prism glass",
        ruleSummary = "When cleared, shatters every glass block of its own colour.",
    ),
    EXPLOSIVE(
        id = 5,
        displayName = "Explosive glass",
        ruleSummary = "When cleared, shatters the surrounding 3×3 block.",
    ),
    ;

    /** True when a single completed line is enough to destroy this cell. */
    val breaksInOneClear: Boolean
        get() = this != REINFORCED

    companion object {
        val all: List<GlassMaterial> = GlassMaterial.entries

        fun byId(id: Int): GlassMaterial = GlassMaterial.entries.firstOrNull { it.id == id } ?: NORMAL
    }
}
