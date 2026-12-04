package com.glassblast.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.components.GlassIconButton
import com.glassblast.app.ui.components.GlassModal
import com.glassblast.app.ui.components.GlassPanel
import com.glassblast.app.ui.components.GlassPrimaryButton
import com.glassblast.app.ui.components.GlassSecondaryButton
import com.glassblast.app.ui.glass.DailyCalendar3DIcon
import com.glassblast.app.ui.glass.FallingBlocksMiniIcon
import com.glassblast.app.ui.glass.GlassHeroComposition
import com.glassblast.app.ui.glass.JourneyPath3DIcon
import com.glassblast.app.ui.glass.LotusZen3DIcon
import com.glassblast.app.ui.glass.PlayTriangle3DIcon
import com.glassblast.app.ui.glass.Star3DIcon
import com.glassblast.app.ui.glass.Trophy3DIcon
import com.glassblast.app.ui.theme.GlassRadii
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.app.ui.theme.glassPanelBrush
import com.glassblast.app.ui.theme.glassPanelFill
import com.glassblast.app.ui.theme.glassPanelRim
import com.glassblast.app.ui.theme.glassWellFill
import com.glassblast.engine.game.LevelLibrary

/**
 * The home screen, following the upgraded export: two crystal pills stating the best score and
 * the level reached, the crowned wordmark over its orbital ring, the jewel cluster on its glowing
 * pedestal, Play Classic, the 2×2 crystal mode grid and the three-tab dock.
 *
 * The wordmark and the cluster are the design's own renders, drawn with the export's blend —
 * the wordmark with `Screen`, which turns its black backdrop into nothing, and the cluster with
 * a radial `DstIn` mask, so neither arrives as a rectangle on the violet canvas. Every glyph
 * beside them is the export's own jewel drawing: gold trophy, faceted star, crystal path with a
 * pennant, gold calendar, lotus and glass play triangle. The screen scrolls rather than
 * compressing, so the full composition fits a 640dp phone as well as an 884dp reference.
 *
 * One control the export does not draw is kept below the grid: the full mode list, where each
 * mode's progress is one tap away without opening the mode itself.
 */
@Composable
fun HomeScreen(ui: UiState, viewModel: GameViewModel, onExit: () -> Unit = {}) {
    val palette = GlassTheme.palette
    val stored = ui.stored
    val levelsDone = stored.highestLevelCompleted

    var showStats by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .auroraBackground(palette)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = GlassSpacing.pageMargin)
                .padding(top = GlassSpacing.md, bottom = GlassSpacing.sm),
        ) {
            // Every section keeps its designed size. The centre column is weighted, and its
            // hero is the one weighted child inside it: all the unused height collects in
            // the hero's own box, so the mode rows and the "All game modes (5)" row sit
            // directly above the dock instead of leaving a large hole under the last row.
            // Nothing is scaled as a whole; only the decorative hero shrinks, and only
            // when its own box is genuinely short.
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
            ) {
            // --- the two crystal pills ------------------------------------------
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeaderPill(
                    label = "Best Score",
                    value = formatScore(stored.bestScore),
                    leading = { Trophy3DIcon() },
                )
                HeaderPill(
                    label = "Level",
                    // The export states the level as one number; "Lv." belongs on the map.
                    value = levelsDone.toString(),
                    alignEnd = true,
                    leading = { Star3DIcon() },
                )
            }

            // --- the hero: the wordmark and the cluster as one picture -------------
            // The hero holds the slack between the header and the actions: its box is
            // weighted and its art is centred inside it, so spare height becomes balanced
            // space around the wordmark rather than a hole above the dock. It is the only
            // element that can shrink, and only when its own box is short; every button,
            // label and card keeps its designed size on every device.
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                val heroScale = (maxHeight / HeroBlockHeight).coerceIn(HeroMinScale, 1f)
                Column(
                    modifier = Modifier.graphicsLayer {
                        scaleX = heroScale
                        scaleY = heroScale
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    GlassHeroComposition()
                    HomeTagline()
                }
            }

            if (ui.resumeAvailable) {
                GlassSecondaryButton(
                    label = "Resume game",
                    onClick = { viewModel.resumeSaved() },
                )
            }

            GlassPrimaryButton(
                label = "Play Classic",
                onClick = { viewModel.startClassic() },
                leading = { PlayTriangle3DIcon(modifier = Modifier.size(22.dp)) },
            )

            // --- the 2×2 crystal mode grid -------------------------------------
            // Each tile carries its mode's own jewel tint on the medallion behind its glyph.
            // That is the identity: one card system, one shape, one type scale — and a splash
            // of the colour that mode's glass is made of.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
            ) {
                HomeModeTile(
                    line1 = "Glass",
                    line2 = "Journey",
                    tint = Color(0xFFFBBF24),
                    onClick = { viewModel.openJourney() },
                    leading = { JourneyPath3DIcon(modifier = Modifier.size(26.dp)) },
                    modifier = Modifier.weight(1f),
                )
                HomeModeTile(
                    line1 = "Daily",
                    line2 = "Challenge",
                    tint = Color(0xFF38BDF8),
                    onClick = { viewModel.openDaily() },
                    leading = { DailyCalendar3DIcon(modifier = Modifier.size(24.dp)) },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
            ) {
                HomeModeTile(
                    line1 = "Falling",
                    line2 = "Blocks",
                    tint = Color(0xFFA78BFA),
                    onClick = { viewModel.openCascade() },
                    leading = { FallingBlocksMiniIcon(modifier = Modifier.size(24.dp)) },
                    modifier = Modifier.weight(1f),
                )
                HomeModeTile(
                    line1 = "Zen",
                    line2 = "Glass",
                    tint = Color(0xFF34D399),
                    onClick = { viewModel.startZen() },
                    leading = { LotusZen3DIcon(modifier = Modifier.size(26.dp)) },
                    modifier = Modifier.weight(1f),
                )
            }

            // The full mode list and the way out of the game, side by side: the Exit control
            // is a real button rather than a gesture, because a player who wants to stop should
            // not have to press Back until the task is empty.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassSecondaryButton(
                    label = "All game modes (5)",
                    onClick = { viewModel.openModes() },
                    modifier = Modifier.weight(1f),
                )
                GlassIconButton(
                    icon = Icons.Rounded.ExitToApp,
                    contentDescription = "Exit the game",
                    onClick = { confirmExit = true },
                )
            }
            Spacer(Modifier.height(GlassSpacing.xs))
            }

            HomeDock(
                onHome = { },
                onAchievements = { showStats = true },
                onSettings = { viewModel.openSettings() },
            )
        }

        // --- exit confirmation ---------------------------------------------------
        // Exiting is asked about rather than done on one tap, because a game is long and the
        // button sits beside the mode list. The sheet states that nothing is lost.
        if (confirmExit) {
            GlassModal(onDismiss = { confirmExit = false }) {
                Text(
                    text = "Exit Glass Blast?",
                    style = GlassTheme.type.title,
                    color = palette.onSurface,
                )
                Spacer(Modifier.height(GlassSpacing.sm))
                Text(
                    text = "Every move is saved as you play, so the game picks up exactly " +
                        "where you leave it next time.",
                    style = GlassTheme.type.bodySmall,
                    color = palette.onSurfaceVariant,
                )
                Spacer(Modifier.height(GlassSpacing.lg))
                GlassPrimaryButton(
                    label = "Exit game",
                    icon = Icons.Rounded.ExitToApp,
                    onClick = {
                        confirmExit = false
                        onExit()
                    },
                )
                Spacer(Modifier.height(GlassSpacing.sm))
                GlassSecondaryButton(
                    label = "Keep playing",
                    onClick = { confirmExit = false },
                )
            }
        }

        // --- the achievements sheet ---------------------------------------------
        if (showStats) {
            GlassModal(onDismiss = { showStats = false }) {
                Text(
                    text = "Achievements and statistics",
                    style = GlassTheme.type.title,
                    color = palette.onSurface,
                )
                Spacer(Modifier.height(GlassSpacing.md))
                StatLine("Personal best", formatScore(stored.bestScore))
                StatLine("Runs played", stored.gamesPlayed.toString())
                StatLine("Lines cleared", stored.totalLines.toString())
                StatLine("Glass shattered", stored.totalShattered.toString())
                StatLine(
                    "Journey",
                    "${stored.highestLevelCompleted} of ${LevelLibrary.levels.size} levels",
                )
                StatLine("Stars", stored.levelStars.values.sum().toString())
                StatLine("Falling Blocks", "${stored.cascadeHighestLevel} of 12 levels")
                StatLine("Daily streak", "${stored.dailyStreak} days")
                Spacer(Modifier.height(GlassSpacing.lg))
                GlassPrimaryButton(label = "Close", onClick = { showStats = false })
            }
        }
    }
}

/** One of the export's two header pills: jewel art, a label and a score. */
@Composable
private fun HeaderPill(
    label: String,
    value: String,
    leading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false,
) {
    val palette = GlassTheme.palette
    Row(
        modifier = modifier
            // The card colour itself, with no white rim and no second shape behind it.
            .background(glassPanelBrush(palette), CircleShape)
            .padding(horizontal = GlassSpacing.md, vertical = GlassSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
    ) {
        leading()
        Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
            Text(
                text = label,
                style = GlassTheme.type.labelSmall,
                color = palette.onSurfaceVariant,
            )
            Text(
                // The export pairs a 12sp eyebrow with a 16sp number, not a 12sp label with an
                // 18sp score, which is what made "Lv. 0" look oversized.
                text = value,
                style = GlassTheme.type.titleSmall,
                color = palette.onSurface,
            )
        }
    }
}

/** One crystal tile of the 2×2 mode grid: one surface, a tinted medallion, a name, a chevron. */
@Composable
private fun HomeModeTile(
    line1: String,
    line2: String,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
) {
    val palette = GlassTheme.palette
    GlassPanel(
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(GlassRadii.lg),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = GlassSpacing.md, vertical = GlassSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The medallion is the tile's one decorative layer, and it is the mode's own
            // colour rather than an arbitrary one, so the grid reads as a set of modes and
            // not as a set of unrelated cards.
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(
                        (tint ?: palette.accent).copy(alpha = 0.22f),
                        RoundedCornerShape(GlassRadii.md),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                leading()
            }
            Spacer(Modifier.size(GlassSpacing.sm))
            Text(
                text = "$line1 $line2",
                style = GlassTheme.type.titleSmall,
                color = palette.onSurface,
                maxLines = 2,
                // Two tiles sit side by side, so both reserve two lines and the row stays
                // level whichever mode name is longer.
                minLines = 2,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = palette.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** The export's bottom dock: three tabs separated by hairlines, in one glass capsule. */
@Composable
private fun HomeDock(
    onHome: () -> Unit,
    onAchievements: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = GlassTheme.palette
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
        color = glassPanelFill(palette),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = GlassSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DockTab(
                label = "Home",
                icon = Icons.Rounded.Home,
                onClick = onHome,
                active = true,
                modifier = Modifier.weight(1f),
            )
            DockDivider()
            DockTab(
                label = "Achievements",
                onClick = onAchievements,
                leading = { Trophy3DIcon(modifier = Modifier.size(22.dp)) },
                modifier = Modifier.weight(1f),
            )
            DockDivider()
            DockTab(
                label = "Settings",
                icon = Icons.Rounded.Settings,
                onClick = onSettings,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DockDivider() {
    Box(
        modifier = Modifier
            .size(width = 1.dp, height = 28.dp)
            // A violet hairline matched to the dock, not a white line across it.
            .background(glassPanelRim(GlassTheme.palette)),
    )
}

@Composable
private fun DockTab(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    active: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
) {
    val palette = GlassTheme.palette
    Column(
        modifier = modifier
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = GlassSpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            leading != null -> leading()
            icon != null -> Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) palette.accent else palette.onSurface,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = label,
            style = GlassTheme.type.labelSmall,
            color = if (active) palette.onSurface else palette.onSurfaceVariant,
        )
        // The active tab's marker, inside the dock's own capsule rather than under it.
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(width = 18.dp, height = 3.dp)
                .background(
                    if (active) palette.accent else Color.Transparent,
                    CircleShape,
                ),
        )
    }
}

/** One labelled statistic row, for the home screen's achievements sheet. */
@Composable
private fun StatLine(label: String, value: String) {
    val palette = GlassTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = GlassTheme.type.labelSmall, color = palette.onSurfaceVariant)
        Text(text = value, style = GlassTheme.type.scoreSmall, color = palette.onSurface)
    }
}

/**
 * The tagline: three words, each in the colour of a jewel, set as a logo rather than a slogan.
 *
 * It used to be a tracked-out, restrained line that read like a product strapline. A casual
 * game's identity should be playful before the player has pressed anything, so each word now
 * carries one of the palette's own glass tints, sits at a slightly different angle and height,
 * and is separated by a pale dot — a sticker row under the wordmark rather than a caption.
 * It never competes with the logo because it is a third of its height and half its weight.
 */
@Composable
private fun HomeTagline(modifier: Modifier = Modifier) {
    val palette = GlassTheme.palette
    // On the light canvas the pale tints disappear, so the deeper tones of the same jewels are
    // used there; the colour identity is the same either way.
    val words = if (palette.isLight) {
        listOf(
            "SHAPE" to Color(0xFF0284C7),
            "CLEAR" to Color(0xFFB45309),
            "SHATTER" to Color(0xFFBE185D),
        )
    } else {
        listOf(
            "SHAPE" to Color(0xFF7DD3FC),
            "CLEAR" to Color(0xFFFDE68A),
            "SHATTER" to Color(0xFFF9A8D4),
        )
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        words.forEachIndexed { index, (word, tint) ->
            if (index > 0) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = GlassSpacing.sm)
                        .size(6.dp)
                        .background(palette.onSurface.copy(alpha = 0.40f), CircleShape),
                )
            }
            Text(
                text = word,
                style = GlassTheme.type.title.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    letterSpacing = 2.sp,
                ),
                color = tint,
                modifier = Modifier
                    .rotate(if (index == 1) 0f else if (index == 0) -4f else 4f)
                    .offset(y = if (index == 1) 0.dp else (-3).dp),
            )
        }
    }
}

/** Groups a score into thousands, e.g. 98750 → "98,750". */
internal fun formatScore(value: Int): String {
    val digits = value.toString()
    if (digits.length <= 3) return digits
    val builder = StringBuilder()
    digits.reversed().forEachIndexed { index, char ->
        if (index > 0 && index % 3 == 0) builder.append(',')
        builder.append(char)
    }
    return builder.reverse().toString()
}

/** The one-line statement of a level's objective, from the level's own data. */
internal fun levelObjectiveLine(levelId: Int): String {
    val level = LevelLibrary.level(levelId) ?: return ""
    return level.objective.title()
}


/** The hero's designed block height, used only to bound its own decorative scale. */
private val HeroBlockHeight = 250.dp

/** The floor of the hero's scale: art may shrink, never to a stamp. */
private const val HeroMinScale = 0.50f
