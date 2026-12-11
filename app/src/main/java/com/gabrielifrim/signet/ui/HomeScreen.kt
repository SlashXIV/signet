package com.gabrielifrim.signet.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gabrielifrim.signet.HomeTab
import com.gabrielifrim.signet.R
import com.gabrielifrim.signet.core.domain.ReadingPosition
import com.gabrielifrim.signet.core.ui.component.SignetChoiceChip
import com.gabrielifrim.signet.core.ui.component.SignetIcon
import com.gabrielifrim.signet.core.ui.component.SignetIconButton
import com.gabrielifrim.signet.core.ui.component.SignetIconKind
import com.gabrielifrim.signet.core.ui.component.SignetPrimaryButton
import com.gabrielifrim.signet.core.ui.component.SignetSecondaryButton
import com.gabrielifrim.signet.core.ui.theme.SignetShapes
import com.gabrielifrim.signet.core.ui.theme.SignetSpacing
import com.gabrielifrim.signet.core.ui.theme.SignetTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    activeTab: HomeTab,
    recentPositions: List<ReadingPosition>,
    favoritePositions: List<ReadingPosition>,
    openTabsCount: Int,
    showMissingFileNotice: Boolean,
    onSelectTab: (HomeTab) -> Unit,
    onOpenPdfClick: () -> Unit,
    onOpenImagesToPdfClick: () -> Unit,
    onResumeOpenTabs: () -> Unit,
    onOpenRecentClick: (ReadingPosition) -> Unit,
    onToggleFavorite: (ReadingPosition) -> Unit,
    onOpenSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    val displayed = when (activeTab) {
        HomeTab.RECENTS -> recentPositions
        HomeTab.FAVORITES -> favoritePositions
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(p.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SignetSpacing.lg, vertical = SignetSpacing.md),
    ) {
        // En-tête de l'établi : titre serif, filet horizontal signature, bouton réglages
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = stringResource(R.string.app_name),
                    style = t.poster.copy(color = p.text),
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(SignetSpacing.xs))
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(2.dp)
                        .clip(SignetShapes.page)
                        .background(p.accent),
                )
            }
            SignetIconButton(
                icon = SignetIconKind.Settings,
                description = stringResource(R.string.reader_settings),
                onClick = onOpenSettingsClick,
            )
        }

        Spacer(Modifier.height(SignetSpacing.sm))
        BasicText(
            text = stringResource(R.string.home_subtitle),
            style = t.caption.copy(color = p.textSecondary),
        )

        Spacer(Modifier.height(SignetSpacing.lg))

        SignetPrimaryButton(
            label = stringResource(R.string.home_open_pdf),
            icon = SignetIconKind.FolderOpen,
            onClick = onOpenPdfClick,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(SignetSpacing.sm))
        SignetSecondaryButton(
            label = stringResource(R.string.home_images_to_pdf),
            icon = SignetIconKind.ExportImage,
            onClick = onOpenImagesToPdfClick,
            modifier = Modifier.fillMaxWidth(),
        )

        if (openTabsCount > 0) {
            Spacer(Modifier.height(SignetSpacing.sm))
            SignetSecondaryButton(
                label = pluralStringResource(R.plurals.home_resume_tabs, openTabsCount, openTabsCount),
                icon = SignetIconKind.DoublePage,
                onClick = onResumeOpenTabs,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (showMissingFileNotice) {
            Spacer(Modifier.height(SignetSpacing.md))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SignetShapes.card)
                    .background(p.accentTint)
                    .border(1.dp, p.accent, SignetShapes.card)
                    .padding(SignetSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = stringResource(R.string.home_recent_missing),
                    style = t.caption.copy(color = p.text),
                )
            }
        }

        Spacer(Modifier.height(SignetSpacing.lg))

        // Onglets Récents / Favoris
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(SignetSpacing.sm),
        ) {
            SignetChoiceChip(
                label = stringResource(R.string.home_tab_recents),
                isSelected = activeTab == HomeTab.RECENTS,
                onClick = { onSelectTab(HomeTab.RECENTS) },
            )
            SignetChoiceChip(
                label = stringResource(R.string.home_tab_favorites),
                isSelected = activeTab == HomeTab.FAVORITES,
                onClick = { onSelectTab(HomeTab.FAVORITES) },
            )
        }

        Spacer(Modifier.height(SignetSpacing.md))

        BasicText(
            text = stringResource(
                if (activeTab == HomeTab.RECENTS) {
                    R.string.home_recent_section
                } else {
                    R.string.home_favorites_section
                },
            ),
            style = t.section.copy(color = p.text),
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(SignetSpacing.sm))

        if (displayed.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SignetShapes.card)
                    .background(p.surface)
                    .border(1.dp, p.rule, SignetShapes.card)
                    .padding(SignetSpacing.lg),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SignetIcon(
                        kind = if (activeTab == HomeTab.RECENTS) {
                            SignetIconKind.RibbonFilled
                        } else {
                            SignetIconKind.StarFilled
                        },
                        tint = p.accent,
                        size = 20.dp,
                    )
                    Spacer(Modifier.width(SignetSpacing.sm))
                    BasicText(
                        text = stringResource(
                            if (activeTab == HomeTab.RECENTS) {
                                R.string.home_empty_title
                            } else {
                                R.string.home_favorites_empty_title
                            },
                        ),
                        style = t.title.copy(color = p.text),
                    )
                }
                Spacer(Modifier.height(SignetSpacing.sm))
                BasicText(
                    text = stringResource(
                        if (activeTab == HomeTab.RECENTS) {
                            R.string.home_empty_body
                        } else {
                            R.string.home_favorites_empty_body
                        },
                    ),
                    style = t.body.copy(color = p.textSecondary),
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(SignetSpacing.sm)) {
                displayed.forEach { pos ->
                    RecentDocumentRow(
                        position = pos,
                        onClick = { onOpenRecentClick(pos) },
                        onToggleFavorite = { onToggleFavorite(pos) },
                    )
                }
            }
        }

        Spacer(Modifier.height(SignetSpacing.xl))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SignetShapes.card)
                .background(p.surface)
                .border(1.dp, p.rule, SignetShapes.card)
                .padding(horizontal = SignetSpacing.md, vertical = SignetSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SignetIcon(kind = SignetIconKind.Shield, tint = p.accentSecondary, size = 18.dp)
            Spacer(Modifier.width(SignetSpacing.sm))
            BasicText(
                text = stringResource(R.string.home_offline_badge),
                style = t.caption.copy(color = p.textSecondary),
            )
        }
    }
}

@Composable
private fun RecentDocumentRow(
    position: ReadingPosition,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val p = SignetTheme.palette
    val t = SignetTheme.type
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = SignetSpacing.minTouch)
            .clip(SignetShapes.card)
            .background(p.surface)
            .border(1.dp, p.rule, SignetShapes.card)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = SignetSpacing.md, top = SignetSpacing.sm, bottom = SignetSpacing.sm, end = SignetSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(32.dp)
                .clip(SignetShapes.page)
                .background(p.accent),
        )
        Spacer(Modifier.width(SignetSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = position.displayName,
                style = t.body.copy(color = p.text),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            BasicText(
                text = stringResource(
                    R.string.home_recent_meta,
                    position.pageIndex + 1,
                    position.pageCount,
                    (position.zoomScale * 100f).toInt().coerceIn(50, 1200),
                ),
                style = t.folio.copy(color = p.textSecondary),
            )
            if (!position.isUriPersistable) {
                Spacer(Modifier.height(2.dp))
                BasicText(
                    text = stringResource(R.string.home_recent_transient),
                    style = t.caption.copy(color = p.accentSecondary),
                )
            }
        }
        SignetIconButton(
            icon = if (position.isFavorite) SignetIconKind.StarFilled else SignetIconKind.StarOutline,
            description = stringResource(
                if (position.isFavorite) R.string.home_favorite_remove else R.string.home_favorite_add,
            ),
            onClick = onToggleFavorite,
            active = position.isFavorite,
        )
    }
}
