package com.glassblast.app.ui.nav

/**
 * The application's screens.
 *
 * A hand-rolled state machine rather than a navigation library: there are ten screens, no deep
 * links and no back-stack semantics beyond "return to where you came from". This keeps the
 * whole flow visible in one file and avoids a dependency that would add nothing.
 *
 * [Cascade], [CascadeIntro] and [CascadeGame] are the falling mode's map, its level
 * briefing and its playfield. They are separate screens rather than a flag on [Game]
 * because their state is a different type: nothing in the placement screens has to know
 * the falling mode exists.
 */
sealed interface Screen {
    data object Home : Screen
    data object Modes : Screen
    data object Journey : Screen
    data object JourneyIntro : Screen
    data object Daily : Screen
    data object Settings : Screen
    data object Tutorial : Screen
    data object Game : Screen
    data object Results : Screen
    data object Cascade : Screen
    data object CascadeIntro : Screen
    data object CascadeGame : Screen
}
