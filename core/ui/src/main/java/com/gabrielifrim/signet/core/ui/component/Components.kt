package com.gabrielifrim.signet.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.gabrielifrim.signet.core.ui.theme.SignetShapes
import com.gabrielifrim.signet.core.ui.theme.SignetSpacing
import com.gabrielifrim.signet.core.ui.theme.SignetTheme

@Composable
fun SignetPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: SignetIconKind? = null,
) {
    val p = SignetTheme.palette
    Row(
        modifier = modifier
            .heightIn(min = SignetSpacing.minTouch)
            .clip(SignetShapes.chip)
            .background(p.accent)
            .semantics(mergeDescendants = true) { contentDescription = label }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = SignetSpacing.lg, vertical = SignetSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            SignetIcon(kind = icon, tint = p.onAccent, size = 18.dp)
            Spacer(Modifier.width(SignetSpacing.sm))
        }
        BasicText(
            text = label,
            style = SignetTheme.type.action.copy(color = p.onAccent),
        )
    }
}

@Composable
fun SignetSecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: SignetIconKind? = null,
) {
    val p = SignetTheme.palette
    Row(
        modifier = modifier
            .heightIn(min = SignetSpacing.minTouch)
            .clip(SignetShapes.chip)
            .background(p.surface)
            .border(1.dp, p.border, SignetShapes.chip)
            .semantics(mergeDescendants = true) { contentDescription = label }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = SignetSpacing.lg, vertical = SignetSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            SignetIcon(kind = icon, tint = p.text, size = 18.dp)
            Spacer(Modifier.width(SignetSpacing.sm))
        }
        BasicText(
            text = label,
            style = SignetTheme.type.action.copy(color = p.text),
        )
    }
}

@Composable
fun SignetIconButton(
    icon: SignetIconKind,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
) {
    val p = SignetTheme.palette
    val bg = if (active) p.accentTint else Color.Transparent
    val tint = if (active) p.accent else p.text
    Box(
        modifier = modifier
            .sizeIn(minWidth = SignetSpacing.minTouch, minHeight = SignetSpacing.minTouch)
            .clip(SignetShapes.chip)
            .background(bg)
            .semantics { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        SignetIcon(kind = icon, tint = tint, size = 20.dp)
    }
}

@Composable
fun SignetChoiceChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = SignetTheme.palette
    val bg = if (isSelected) p.accentTint else p.background
    val borderColor = if (isSelected) p.accent else p.border
    val textColor = if (isSelected) p.accent else p.text
    Box(
        modifier = modifier
            .sizeIn(minWidth = SignetSpacing.minTouch, minHeight = SignetSpacing.minTouch)
            .clip(SignetShapes.chip)
            .background(bg)
            .border(if (isSelected) 1.5.dp else 1.dp, borderColor, SignetShapes.chip)
            .semantics(mergeDescendants = true) {
                selected = isSelected
                contentDescription = label
            }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = SignetSpacing.md, vertical = SignetSpacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = label,
            style = SignetTheme.type.action.copy(color = textColor),
        )
    }
}

@Composable
fun SignetBottomSheet(
    title: String,
    closeDescription: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = SignetTheme.palette
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .semantics { contentDescription = closeDescription }
            .clickable(role = Role.Button, onClick = onDismiss)
            .statusBarsPadding()
            .padding(top = SignetSpacing.xl),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SignetShapes.sheet)
                .background(p.surface)
                .border(1.dp, p.rule, SignetShapes.sheet)
                .clickable(enabled = false, onClick = {})
                .padding(horizontal = SignetSpacing.lg, vertical = SignetSpacing.md),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(SignetShapes.page)
                    .background(p.border),
            )
            Spacer(Modifier.height(SignetSpacing.sm))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BasicText(
                    text = title,
                    style = SignetTheme.type.title.copy(color = p.text),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                SignetIconButton(
                    icon = SignetIconKind.Close,
                    description = closeDescription,
                    onClick = onDismiss,
                )
            }
            Spacer(Modifier.height(SignetSpacing.sm))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                content()
                Spacer(Modifier.height(SignetSpacing.lg))
            }
        }
    }
}
