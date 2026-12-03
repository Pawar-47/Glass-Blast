package com.glassblast.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.components.BadgeTone
import com.glassblast.app.ui.components.GlassBadge
import com.glassblast.app.ui.components.GlassIconButton
import com.glassblast.app.ui.components.GlassPrimaryButton
import com.glassblast.app.ui.game.DockSizing
import com.glassblast.app.ui.glass.GlassSurface
import com.glassblast.app.ui.glass.drawGlassCell
import com.glassblast.app.ui.theme.GlassRadii
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.app.ui.theme.glassFamilyOf
import com.glassblast.app.ui.theme.glassPanelFill
import com.glassblast.app.ui.theme.glassPanelRim
import com.glassblast.engine.game.DailyChallenge
import com.glassblast.engine.game.GameEngine
import com.glassblast.engine.piece.Piece
import kotlin.math.abs

/**
 * The Daily Challenge entry point, in the latest edition's layout: a date-and-seed eyebrow over
 * the title, the streak as a flame pill, today's board card, and the week as seven glass
 * circles.
 *
 * The screen states plainly what the daily puzzle is: the same board, the same pieces, for
 * everyone, generated on the device from the date. No network is involved at any point.
 *
 * The export's card also names each day's puzzle and its objective ("Solar Prism", "Clear 40
 * Amber & Ruby blocks"). A daily puzzle in this game has no per-day name or objective — its
 * config is the shared board and a seed — so the card states the seed's real promise and
 * deals the three pieces that seed actually opens with, rather than inventing a title and a
 * goal the engine would not honour.
 */
@Composable
fun DailyScreen(ui: UiState, viewModel: GameViewModel) {
    val palette = GlassTheme.palette
    val today = DailyChallenge.today()
    val key = DailyChallenge.keyFor(today)
    val played = ui.stored.dailyScores[key]
    val opening = remember(today) {
        val engine = GameEngine()
        engine.newGame(DailyChallenge.configFor(today)).state.slots
    }
    val seedDigits = abs(DailyChallenge.seedFor(today) % 1000)
    val week = remember(today) { (0..6).map { today.minusDays((6 - it).toLong()) } }
    val weekDone = week.count { ui.stored.dailyScores.containsKey(DailyChallenge.keyFor(it)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .auroraBackground(palette)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = GlassSpacing.pageMargin, vertical = GlassSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(GlassSpacing.md),
    ) {
        // --- header ---------------------------------------------------------------
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(
                icon = Icons.Rounded.ArrowBack,
                contentDescription = "Back to game modes",
                onClick = { viewModel.openModes() },
            )
            Spacer(Modifier.width(GlassSpacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${DailyChallenge.shortLabel(today)} · Seed #$seedDigits",
                    style = GlassTheme.type.labelSmall,
                    color = palette.tertiary,
                )
                Text(
                    text = "Daily Challenge",
                    style = GlassTheme.type.headlineSmall,
                    color = palette.onSurface,
                )
            }
            GlassBadge(
                text = "${ui.stored.dailyStreak}d",
                tone = BadgeTone.NUMERIC,
                icon = Icons.Rounded.LocalFireDepartment,
            )
        }

        // --- today's puzzle -------------------------------------------------------
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(GlassRadii.lg),
            color = glassPanelFill(palette),
            border = BorderStroke(1.dp, glassPanelRim(palette)),
            shadowElevation = 10.dp,
        ) {
            Column(
                modifier = Modifier.padding(GlassSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(GlassSpacing.md),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Today's board",
                            style = GlassTheme.type.title,
                            color = palette.onSurface,
                        )
                        Text(
                            text = "The same board and pieces for every player.",
                            style = GlassTheme.type.bodySmall,
                            color = palette.onSurfaceVariant,
                        )
                    }
                    GlassBadge(
                        text = played?.let { "+${formatScore(it)}" } ?: "+0",
                        tone = BadgeTone.NUMERIC,
                    )
                }

                // The three pieces this seed deals first, taken from the engine itself.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            palette.surfaceLowest.copy(alpha = 0.7f),
                            RoundedCornerShape(GlassRadii.md),
                        )
                        .padding(GlassSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
                ) {
                    for (piece in opening.filterNotNull()) {
                        OpeningPiece(piece = piece, modifier = Modifier.weight(1f))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Offline · deterministic seed",
                        style = GlassTheme.type.labelSmall,
                        color = palette.onSurfaceVariant,
                    )
                    Text(
                        text = "Best ${played?.let { formatScore(it) } ?: "not played"}",
                        style = GlassTheme.type.labelSmall,
                        color = palette.onPrimaryContainer,
                    )
                }
            }
        }

        // --- the week -------------------------------------------------------------
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(GlassRadii.lg),
            color = glassPanelFill(palette),
            border = BorderStroke(1.dp, glassPanelRim(palette)),
        ) {
            Column(
                modifier = Modifier.padding(GlassSpacing.md),
                verticalArrangement = Arrangement.spacedBy(GlassSpacing.sm),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Weekly Streak",
                        style = GlassTheme.type.titleSmall,
                        color = palette.onSurface,
                    )
                    Text(
                        text = "$weekDone / 7 complete",
                        style = GlassTheme.type.labelSmall,
                        color = palette.success,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    for (day in week) {
                        val done = ui.stored.dailyScores.containsKey(DailyChallenge.keyFor(day))
                        val isToday = DailyChallenge.keyFor(day) == key
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(
                                        when {
                                            isToday -> palette.primaryContainer
                                            done -> palette.secondaryContainer
                                            else -> palette.surfaceLow
                                        },
                                        RoundedCornerShape(GlassRadii.full),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (done) "✓" else "${day.dayOfMonth}",
                                    style = GlassTheme.type.labelSmall,
                                    color = when {
                                        isToday -> palette.onPrimaryContainer
                                        done -> palette.onSecondaryContainer
                                        else -> palette.onSurfaceVariant
                                    },
                                )
                            }
                            Text(
                                text = day.dayOfWeek.name.take(1),
                                style = GlassTheme.type.labelSmall,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        GlassPrimaryButton(
            label = if (played == null) "Play Today's Challenge" else "Play Again",
            icon = Icons.Rounded.PlayArrow,
            onClick = { viewModel.startDaily() },
        )
        Spacer(Modifier.height(GlassSpacing.md))
    }
}

/**
 * One of the three pieces the daily seed deals first, drawn by the same [DockSizing]
 * arithmetic as the dock and the falling queue, so a tall piece and a wide piece both fit
 * inside their third of the row.
 */
@Composable
private fun OpeningPiece(piece: Piece, modifier: Modifier = Modifier) {
    val palette = GlassTheme.palette
    val showFacets = GlassTheme.facetSymbols
    val dark = !palette.isLight

    BoxWithConstraints(
        modifier = modifier.height(52.dp),
        contentAlignment = Alignment.Center,
    ) {
        val layout = DockSizing.layout(
            shapeWidth = piece.shape.width,
            shapeHeight = piece.shape.height,
            containerWidth = constraints.maxWidth.toFloat(),
            containerHeight = constraints.maxHeight.toFloat(),
            preferredCellPx = DockSizing.preferredCell(constraints.maxWidth.toFloat() / 4f),
        )
        if (layout.isEmpty) return@BoxWithConstraints
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (offset in piece.shape.offsets) {
                val (left, top) = layout.cellTopLeft(offset.dx, offset.dy)
                drawGlassCell(
                    topLeft = Offset(left, top),
                    size = Size(layout.cellPx, layout.cellPx),
                    radius = layout.cellPx * 0.2f,
                    family = glassFamilyOf(piece.color, dark),
                    facet = GlassSurface.facetFor(piece.color),
                    showFacet = showFacets,
                )
            }
        }
    }
}
