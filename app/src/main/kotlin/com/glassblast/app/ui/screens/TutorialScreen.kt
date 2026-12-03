package com.glassblast.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.components.BadgeTone
import com.glassblast.app.ui.components.GlassBadge
import com.glassblast.app.ui.components.GlassCard
import com.glassblast.app.ui.components.GlassPrimaryButton
import com.glassblast.app.ui.components.GlassSecondaryButton
import com.glassblast.app.ui.glass.GlassSurface
import com.glassblast.app.ui.glass.drawGlassCell
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.app.ui.theme.glassFamilyOf
import com.glassblast.engine.glass.GlassColor
import com.glassblast.engine.glass.GlassMaterial

/**
 * The tutorial, laid out as the latest edition lays it out: the step count on the left and a
 * Skip on the right, one card holding a real mini-board with a one-line caption, then the
 * lesson, then Next.
 *
 * Three short cards, each showing one real mechanic on a real mini-board rather than a
 * paragraph of instructions, and a Skip that is available from the first card. Nothing is
 * gated behind the tutorial — a player can leave it and play immediately.
 */
@Composable
fun TutorialScreen(ui: UiState, viewModel: GameViewModel) {
    val palette = GlassTheme.palette
    var step by remember { mutableIntStateOf(0) }
    val pages = tutorialPages()
    val page = pages[step]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .auroraBackground(palette)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = GlassSpacing.pageMargin, vertical = GlassSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(GlassSpacing.lg),
    ) {
        // --- progress and skip ---------------------------------------------------
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassBadge(
                text = "Step ${step + 1} of ${pages.size}",
                tone = BadgeTone.NUMERIC,
            )
            GlassSecondaryButton(
                label = "Skip",
                onClick = { viewModel.finishTutorial() },
                modifier = Modifier.width(104.dp),
            )
        }

        // --- the lesson ----------------------------------------------------------
        GlassCard {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TutorialDiagram(page = page)
            }
            Spacer(Modifier.height(GlassSpacing.sm))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = palette.success,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(GlassSpacing.xs))
                Text(
                    text = page.caption,
                    style = GlassTheme.type.labelSmall,
                    color = palette.onSurface,
                )
            }
            Spacer(Modifier.height(GlassSpacing.lg))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = page.title,
                    style = GlassTheme.type.headlineSmall,
                    color = palette.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(GlassSpacing.xs))
                Text(
                    text = page.body,
                    style = GlassTheme.type.bodySmall,
                    color = palette.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            repeat(pages.size) { index ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (index == step) 10.dp else 8.dp)
                        .background(
                            if (index == step) palette.primary else palette.outlineVariant,
                            CircleShape,
                        ),
                )
            }
        }

        Spacer(Modifier.weight(1f))

        GlassPrimaryButton(
            label = if (step == pages.lastIndex) "Start playing" else "Next lesson",
            icon = Icons.Rounded.ArrowForward,
            onClick = {
                if (step == pages.lastIndex) viewModel.finishTutorial() else step++
            },
        )
        GlassSecondaryButton(
            label = if (step == 0) "Back to menu" else "Back",
            onClick = { if (step > 0) step-- else viewModel.goHome() },
        )
    }
}

private data class TutorialPage(
    val title: String,
    /** One line naming what the mini-board above the lesson shows. */
    val caption: String,
    val body: String,
    val filled: List<Pair<Int, Int>>,
    val color: GlassColor,
    val material: GlassMaterial = GlassMaterial.NORMAL,
)

private fun tutorialPages(): List<TutorialPage> = listOf(
    TutorialPage(
        title = "Place three pieces",
        caption = "Drop a piece onto the board",
        body = "Drag a piece onto the board. The outline shows exactly the cells it will fill, " +
            "and turns green when the drop is legal. Prefer tapping? Tap a piece, then tap a cell.",
        filled = listOf(0 to 1, 1 to 1, 2 to 1, 0 to 2),
        color = GlassColor.SAPPHIRE,
    ),
    TutorialPage(
        title = "Fill a line to shatter it",
        caption = "Complete a row or column to shatter it",
        body = "A complete row or column shatters. Clear two at once and the score jumps far " +
            "more than two single lines would.",
        filled = listOf(
            0 to 2, 1 to 2, 2 to 2, 3 to 2,
            0 to 3, 1 to 3, 2 to 3, 3 to 3,
        ),
        color = GlassColor.EMERALD,
    ),
    TutorialPage(
        title = "Big clears crack their neighbours",
        caption = "Cracks spread to the glass beside them",
        body = "Large clears send a quake through the glass beside them. Cracks already in a " +
            "block mean the next quake shatters it — chain reactions are where the big scores hide.",
        filled = listOf(0 to 1, 1 to 1, 2 to 1, 0 to 2),
        color = GlassColor.AMBER,
    ),
)

@Composable
private fun TutorialDiagram(page: TutorialPage) {
    val palette = GlassTheme.palette
    // Read during composition; a @Composable getter cannot be read inside the draw lambda.
    val showFacets = GlassTheme.facetSymbols
    Canvas(modifier = Modifier.size(160.dp)) {
        val gap = 5.dp.toPx()
        val cells = 4
        val cell = (size.width - gap * (cells - 1)) / cells
        for (y in 0 until cells) {
            for (x in 0 until cells) {
                val topLeft = Offset(x * (cell + gap), y * (cell + gap))
                val filled = page.filled.contains(x to y)
                drawRoundRect(
                    color = palette.surfaceLow,
                    topLeft = topLeft,
                    size = Size(cell, cell),
                    cornerRadius = CornerRadius(cell * 0.16f, cell * 0.16f),
                )
                drawRoundRect(
                    color = palette.outlineVariant.copy(alpha = 0.6f),
                    topLeft = topLeft,
                    size = Size(cell, cell),
                    cornerRadius = CornerRadius(cell * 0.16f, cell * 0.16f),
                    style = Stroke(width = 1f),
                )
                if (filled) {
                    drawGlassCell(
                        topLeft = topLeft,
                        size = Size(cell, cell),
                        radius = cell * 0.16f,
                        family = glassFamilyOf(page.color, !palette.isLight),
                        material = page.material,
                        facet = GlassSurface.facetFor(page.color),
                        showFacet = showFacets,
                    )
                }
            }
        }
    }
}
