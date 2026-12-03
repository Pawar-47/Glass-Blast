package com.glassblast.app.ui.nav

/**
 * The application's screens.
 *
 * A hand-rolled state machine rather than a navigation library: there are eight screens,
 * no deep links and no back-stack semantics beyond "return to where you came from". This
 * keeps the whole flow visible in one file and avoids a dependency that would add nothing.
 */
sealed interface Screen {
    data object Home : Screen
    data object Modes : Screen
    data object Journey : Screen
    data object Daily : Screen
    data object Settings : Screen
    data object Tutorial : Screen
    data object Game : Screen
    data object Results : Screen
}
