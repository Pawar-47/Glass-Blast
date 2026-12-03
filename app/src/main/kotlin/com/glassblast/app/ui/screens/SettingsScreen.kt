package com.glassblast.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.components.GlassCard
import com.glassblast.app.ui.components.GlassSecondaryButton
import com.glassblast.app.ui.components.GlassToggleRow
import com.glassblast.app.ui.components.SectionLabel
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.engine.game.GameMode

/**
 * Settings.
 *
 * Every switch here does something real and immediately visible, which is the only reason
 * to show a switch at all. Sound effects and music are separate because they are separate
 * players; motion reduction actually replaces the animations; the facet-symbol switch
 * actually adds a shape cue to every colour.
 */
@Composable
fun SettingsScreen(ui: UiState, viewModel: GameViewModel) {
    val palette = GlassTheme.palette
    val stored = ui.stored

    Column(
        modifier = Modifier
            .fillMaxSize()
            .auroraBackground(palette)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = GlassSpacing.pageMargin, vertical = GlassSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(GlassSpacing.md),
    ) {
        ScreenHeader(title = "Settings", onBack = { viewModel.goHome() })

        GlassCard {
            SectionLabel("Audio")
            GlassToggleRow(
                title = "Sound effects",
                subtitle = "Placement, shattering, combos",
                checked = stored.soundEnabled,
                onCheckedChange = viewModel::setSound,
            )
            GlassToggleRow(
                title = "Ambient music",
                subtitle = "A quiet loop behind the menus",
                checked = stored.musicEnabled,
                onCheckedChange = viewModel::setMusic,
            )
        }

        GlassCard {
            SectionLabel("Feedback")
            GlassToggleRow(
                title = "Haptics",
                subtitle = "Short taps on pickup and shatter",
                checked = stored.hapticsEnabled,
                onCheckedChange = viewModel::setHaptics,
            )
            GlassToggleRow(
                title = "Reduce motion",
                subtitle = "Fades instead of slides and flying fragments",
                checked = stored.reducedMotion,
                onCheckedChange = viewModel::setReducedMotion,
            )
        }

        GlassCard {
            SectionLabel("Accessibility")
            GlassToggleRow(
                title = "Shape cues on glass",
                subtitle = "A distinct glyph per colour, so hue is never the only signal",
                checked = stored.facetSymbols,
                onCheckedChange = viewModel::setFacetSymbols,
            )
            GlassToggleRow(
                title = "Left-handed layout",
                subtitle = "Mirrors the dock controls",
                checked = stored.leftHanded,
                onCheckedChange = viewModel::setLeftHanded,
            )
        }

        GlassCard {
            SectionLabel("Appearance")
            Spacer(Modifier.height(GlassSpacing.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm)) {
                ThemeChoice("Follow system", -1, stored.themeChoice, viewModel::setTheme)
                ThemeChoice("Light", 0, stored.themeChoice, viewModel::setTheme)
                ThemeChoice("Dark", 1, stored.themeChoice, viewModel::setTheme)
            }
        }

        GlassCard {
            SectionLabel("Learn to play")
            Spacer(Modifier.height(GlassSpacing.sm))
            GlassSecondaryButton(
                label = "Replay tutorial",
                onClick = { viewModel.openTutorial() },
            )
        }

        GlassCard {
            SectionLabel("About")
            Spacer(Modifier.height(GlassSpacing.xs))
            Text(
                text = "Glass Blast runs entirely on this device. No account, no connection, " +
                    "no advertising, and no generated sequence designed to make you lose.",
                style = GlassTheme.type.bodySmall,
                color = palette.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(GlassSpacing.xl))
    }
}

@Composable
private fun ThemeChoice(
    label: String,
    value: Int,
    current: Int,
    onSelect: (Int) -> Unit,
) {
    val palette = GlassTheme.palette
    val selected = current == value
    Column(
        modifier = Modifier
            .background(
                if (selected) palette.primaryContainer else palette.surfaceLow,
                CircleShape,
            )
            .border(
                width = 1.dp,
                color = if (selected) palette.primary else palette.outlineVariant,
                shape = CircleShape,
            )
            .clickable { onSelect(value) }
            .padding(horizontal = GlassSpacing.md, vertical = GlassSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = GlassTheme.type.labelSmall,
            color = if (selected) palette.onPrimaryContainer else palette.onSurfaceVariant,
        )
    }
}
