package com.glassblast.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.glassblast.app.audio.LocalGlassHaptics
import com.glassblast.app.ui.theme.GlassSurfaceTokens
import com.glassblast.app.ui.theme.GlassMotion
import com.glassblast.app.ui.theme.GlassRadii
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.glassPanelBrush
import com.glassblast.app.ui.theme.glassPanelFill
import com.glassblast.app.ui.theme.glassPanelRaised
import com.glassblast.app.ui.theme.glassPanelRim
import com.glassblast.app.ui.theme.glassCtaBrush
import com.glassblast.app.ui.theme.glassModalFill
import com.glassblast.app.ui.theme.glassModalScrim
import com.glassblast.app.ui.theme.glassPillBrush

/**
 * The shared component inventory from the engineering handoff.
 *
 * Every control here is a real, working control — a press state that scales, a role for
 * TalkBack, a disabled state that says why. Nothing is a painted mock-up.
 */

@Composable
fun GlassPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    /** Drawn art before the label, for the jewel glyphs the latest export uses. */
    leading: (@Composable () -> Unit)? = null,
) {
    val palette = GlassTheme.palette
    // Every ordinary press is the same subtle tick, whatever screen the button is on.
    val haptics = LocalGlassHaptics.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = tween(GlassMotion.StateChangeMs),
        label = "primary-press",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .semantics {
                role = Role.Button
                contentDescription = label
            },
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(GlassSurfaceTokens.BorderWidth, glassPanelRim(palette)),
    ) {
        Box(
            modifier = Modifier.background(
                brush = if (enabled) glassCtaBrush(palette) else SolidColor(palette.surfaceHighest),
                shape = CircleShape,
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = enabled,
                        role = Role.Button,
                        onClick = {
                            haptics?.tap()
                            onClick()
                        },
                    )
                    .padding(horizontal = GlassSpacing.xl, vertical = GlassSpacing.md),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leading != null) {
                    leading()
                    Spacer(Modifier.width(GlassSpacing.sm))
                }
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) palette.onSurface else palette.outline,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(GlassSpacing.sm))
                }
                Text(
                    text = label,
                    style = GlassTheme.type.titleSmall,
                    color = if (enabled) palette.onSurface else palette.outline,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun GlassSecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    /** Filled with the primary action's surface; every other value stays on the card ramp. */
    emphasis: Boolean = false,
    /** Drawn art before the label, for the jewel glyphs the export uses. */
    leading: (@Composable () -> Unit)? = null,
) {
    val palette = GlassTheme.palette
    val haptics = LocalGlassHaptics.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = tween(GlassMotion.StateChangeMs),
        label = "secondary-press",
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .semantics {
                role = Role.Button
                contentDescription = label
            },
        shape = CircleShape,
        // One button system: the same shape, height, padding and type for every action. The
        // only difference between an emphasised action and a quiet one is which of the two
        // palette surfaces it is filled with.
        color = if (emphasis) Color.Transparent else glassPanelFill(palette),
        border = BorderStroke(GlassSurfaceTokens.BorderWidth, glassPanelRim(palette)),
    ) {
        Box(
            modifier = Modifier.background(
                brush = if (emphasis) glassCtaBrush(palette) else glassPillBrush(palette),
                shape = CircleShape,
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = enabled,
                        role = Role.Button,
                        onClick = {
                            haptics?.tap()
                            onClick()
                        },
                    )
                    .padding(horizontal = GlassSpacing.xl, vertical = GlassSpacing.sm),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leading != null) {
                    leading()
                    Spacer(Modifier.width(GlassSpacing.sm))
                }
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (emphasis) palette.onSurface else palette.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(GlassSpacing.sm))
                }
                Text(
                    text = label,
                    style = GlassTheme.type.titleSmall,
                    color = when {
                        !enabled -> palette.onSurfaceVariant
                        emphasis -> palette.onSurface
                        else -> palette.onSurface
                    },
                )
            }
        }
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
) {
    val palette = GlassTheme.palette
    val haptics = LocalGlassHaptics.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(GlassMotion.StateChangeMs),
        label = "icon-press",
    )
    // Bind the label to a differently named local first: inside `semantics { }` the receiver
    // also has a `contentDescription` property, and assigning one to the other by simple name
    // reads the receiver's getter, which throws.
    val label = contentDescription

    Surface(
        modifier = modifier
            .size(48.dp)
            .scale(scale)
            .semantics {
                role = Role.Button
                this.contentDescription = label
            },
        shape = CircleShape,
        // One neutral glass for on and off, like every other icon control: the state is
        // read from the fill's own brightness and rim, not from an accent hue that made
        // the speaker button look like a different control family.
        color = if (active) glassPanelRaised(palette) else glassPanelFill(palette),
        border = BorderStroke(GlassSurfaceTokens.BorderWidth, glassPanelRim(palette)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = {
                        haptics?.tap()
                        onClick()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = when {
                    !enabled -> palette.outline
                    active -> palette.onSurface
                    else -> palette.onSurfaceVariant
                },
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * A compact on/off switch for the gameplay screen.
 *
 * It is the same glass as the icon button and the same state language as a settings row: a
 * lighter step of the panel with a rim when on, the panel itself when off. The glyph, the
 * label *and* the state word all change, so the switch never depends on colour alone, and it
 * stays one capsule at the same 48dp touch target as the icon button beside it.
 */
@Composable
fun GlassQuickToggle(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val palette = GlassTheme.palette
    val haptics = LocalGlassHaptics.current
    val interaction = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .height(48.dp)
            .semantics {
                role = Role.Switch
                contentDescription = label
                stateDescription = if (checked) "On" else "Off"
            },
        shape = CircleShape,
        // The same neutral glass as the Undo button beside it, on both states: a filled
        // violet capsule here was the one control that did not belong to the screen's own
        // palette. On is a lighter step of the panel with a rim, off is the panel itself;
        // the state word and the glyph carry the meaning, not a second accent colour.
        color = if (checked) glassPanelRaised(palette) else glassPanelFill(palette),
        border = BorderStroke(GlassSurfaceTokens.BorderWidth, glassPanelRim(palette)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = enabled,
                    role = Role.Switch,
                ) {
                    // The switch demonstrates its own new strength on the next tick.
                    haptics?.tap()
                    onCheckedChange(!checked)
                }
                .padding(horizontal = GlassSpacing.md),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) palette.onSurface else palette.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(GlassSpacing.xs))
            Text(
                text = label,
                style = GlassTheme.type.labelSmall,
                color = palette.onSurface,
                maxLines = 1,
            )
            Spacer(Modifier.width(GlassSpacing.xs))
            // The state as a word, not only a colour: the same rule the facet symbols follow.
            Text(
                text = if (checked) "ON" else "OFF",
                style = GlassTheme.type.labelSmall,
                color = if (checked) palette.onSurface else palette.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val palette = GlassTheme.palette
    // One card, one surface: the fill, a hairline of the brand outline, and the content. The
    // coloured elevation that used to sit under it was the "second card" the review saw.
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            ),
        shape = RoundedCornerShape(GlassRadii.lg),
        color = glassPanelFill(palette),
        border = BorderStroke(1.dp, glassPanelRim(palette)),
    ) {
        Column(modifier = Modifier.padding(GlassSpacing.lg)) {
            content()
        }
    }
}

enum class BadgeTone { NEUTRAL, NUMERIC, SUCCESS, DOT }

@Composable
fun GlassBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: BadgeTone = BadgeTone.NEUTRAL,
    icon: ImageVector? = null,
    /** Drawn jewel art before the label, where the export uses one. */
    leading: (@Composable () -> Unit)? = null,
) {
    val palette = GlassTheme.palette
    // Two fills, not four: a chip is either the card's own surface or the one brand surface
    // reserved for emphasis. A badge is never a third colour.
    val background = when (tone) {
        BadgeTone.NUMERIC -> palette.primaryContainer
        else -> glassPanelFill(palette)
    }
    val foreground = when (tone) {
        BadgeTone.NEUTRAL, BadgeTone.DOT -> palette.onSurfaceVariant
        BadgeTone.NUMERIC -> palette.onPrimaryContainer
        BadgeTone.SUCCESS -> palette.success
    }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = background,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = GlassSpacing.md, vertical = GlassSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(GlassSpacing.xs))
            }
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(GlassSpacing.xs))
            }
            Text(text = text, style = GlassTheme.type.labelSmall, color = foreground)
        }
    }
}

/** Small status dot used by the daily-challenge card. */
@Composable
fun StatusDot(color: Color, contentDescription: String?) {
    Box(
        modifier = Modifier
            .size(10.dp)
            .background(color, CircleShape)
            .semantics { this.contentDescription = contentDescription.orEmpty() },
    )
}

@Composable
fun GlassToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val palette = GlassTheme.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .semantics { role = Role.Switch }
            .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
            .padding(vertical = GlassSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(GlassSpacing.md))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = GlassTheme.type.titleSmall, color = palette.onSurface)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = GlassTheme.type.labelSmall,
                    color = palette.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(GlassSpacing.md))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onPrimary,
                checkedTrackColor = palette.primary,
                uncheckedThumbColor = palette.outline,
                uncheckedTrackColor = palette.surfaceHigh,
                uncheckedBorderColor = palette.outlineVariant,
            ),
        )
    }
}

/** The scrim-backed sheet used for pause, game over, results and confirmations. */
@Composable
fun GlassModal(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissible: Boolean = true,
    content: @Composable () -> Unit,
) {
    val palette = GlassTheme.palette
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glassModalScrim(palette))
            .then(if (dismissible) Modifier.clickable(onClick = onDismiss) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(modifier = modifier.padding(GlassSpacing.xl)) {
            // The palette's deepest tone, nearly opaque, so a sheet's text stays readable and
            // the board behind it stays behind it. Only the alpha differs from the panel.
            Surface(
                modifier = Modifier.shadow(
                    elevation = 24.dp,
                    shape = RoundedCornerShape(GlassRadii.xl),
                ),
                shape = RoundedCornerShape(GlassRadii.xl),
                color = glassModalFill(palette),
                border = BorderStroke(1.dp, glassPanelRim(palette)),
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(GlassSpacing.xl),
                ) {
                    content()
                }
            }
        }
    }
}

/**
 * The one gameplay surface.
 *
 * The Zen board was the reference: a rounded, translucent violet panel with a hairline rim.
 * This is that treatment as a component, so the board, the drawer and the scoreboard are the
 * same surface rather than three lookalikes, and no mode can drift away from the others.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(GlassRadii.lg),
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = GlassTheme.palette
    Box(
        modifier = modifier
            .background(glassPanelBrush(palette), shape)
            .border(1.dp, glassPanelRim(palette), shape),
        content = content,
    )
}

/** A labelled row of content inside a card, used across settings and results. */
@Composable
fun GlassStatRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = GlassTheme.type.labelSmall,
        color = GlassTheme.palette.onSurfaceVariant,
        modifier = modifier,
    )
}

/** A section heading of the latest edition: 14sp semibold at full ink strength. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = GlassTheme.type.label,
        color = GlassTheme.palette.onSurface,
        modifier = modifier,
    )
}

/** The hairline that separates rows inside a card, as the latest edition divides them. */
@Composable
fun GlassDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(glassPanelRim(GlassTheme.palette)),
    )
}
