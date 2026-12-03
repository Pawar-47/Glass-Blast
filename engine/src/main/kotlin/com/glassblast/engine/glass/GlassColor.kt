package com.glassblast.engine.glass

/**
 * The six optical glass families from the approved design system.
 *
 * Colour is *not* purely decorative: it drives Glass Journey objectives, Prism Blast
 * colour-match shattering, and the accessibility facet glyph the player can enable.
 * The [id] is what gets written into a board cell, so it must never change once shipped —
 * it is part of the save format.
 */
enum class GlassColor(val id: Int, val displayName: String) {
    RUBY(1, "Ruby"),
    SAPPHIRE(2, "Sapphire"),
    EMERALD(3, "Emerald"),
    AMBER(4, "Amber"),
    AMETHYST(5, "Amethyst"),
    CYAN(6, "Cyan"),
    ;

    companion object {
        /** Every family, in design-system order. */
        val all: List<GlassColor> = GlassColor.entries

        /** Colour families that may be handed to a generated piece. */
        val spawnable: List<GlassColor> = GlassColor.entries

        fun byId(id: Int): GlassColor? = GlassColor.entries.firstOrNull { it.id == id }
    }
}
