package io.github.greygrudge.blockforge.desktop.ui.modals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeCard
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeChangelogItem
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeTableContainer
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeTableMonoText
import io.github.greygrudge.blockforge.designsystem.components.BlockForgeTableRow
import io.github.greygrudge.blockforge.designsystem.theme.LocalBlockForgeColors
import io.github.greygrudge.blockforge.designsystem.theme.LocalBlockForgeMonoFontFamily
import io.github.greygrudge.blockforge.desktop.ui.DesktopModal
import io.github.greygrudge.blockforge.desktop.ui.DesktopViewModel
import io.github.greygrudge.blockforge.model.BlockForgeAboutData
import io.github.greygrudge.blockforge.model.SharedCreditCategory

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DesktopAboutAndCreditsModal(viewModel: DesktopViewModel) {
    val colorScheme = MaterialTheme.colorScheme
    val extended = LocalBlockForgeColors.current
    val monoFont = LocalBlockForgeMonoFontFamily.current

    var activeTab by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf(SharedCreditCategory.ALL) }

    val platformChangelog = remember {
        BlockForgeAboutData.getChangelogForPlatform(io.github.greygrudge.blockforge.desktop.DesktopPlatform.changelogPlatform)
    }
    val filteredCredits = remember(selectedCategory) {
        BlockForgeAboutData.getCreditsForPlatform(io.github.greygrudge.blockforge.desktop.DesktopPlatform.changelogPlatform, selectedCategory)
    }

    DesktopM3ModalSurface(width = 880.dp, height = 660.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("BlockForge", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Surface(
                        shape = ShapeDefaults.Small,
                        color = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        border = null
                    ) {
                        Text(
                            text = "v${BlockForgeAboutData.APP_VERSION}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = monoFont),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = ShapeDefaults.Small,
                        color = colorScheme.surfaceContainer,
                        contentColor = colorScheme.onSurfaceVariant,
                        border = null
                    ) {
                        Text(
                            text = "GPL-3.0 Open Source",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = "Cross-Platform Minecraft Java, Modded, Proxy & Bedrock Server Manager",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(
                    onClick = { viewModel.openWhatsNewGuide() },
                    shape = ShapeDefaults.Small
                ) {
                    Text("What's New Guide")
                }
                IconButton(onClick = { viewModel.openModal(DesktopModal.NONE) }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        BlockForgeCard(
            containerColor = colorScheme.surfaceContainer,
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledTonalButton(onClick = { viewModel.openUrlInBrowser(BlockForgeAboutData.GITHUB_REPO_URL) }, shape = ShapeDefaults.Small) {
                    Text("GitHub Repo")
                }
                FilledTonalButton(onClick = { viewModel.openUrlInBrowser(BlockForgeAboutData.GITHUB_ISSUES_URL) }, shape = ShapeDefaults.Small) {
                    Text("Report Issue")
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val tabItems = listOf(
            0 to "Changelog",
            1 to "Open-Source (${filteredCredits.size})"
        )

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            tabItems.forEachIndexed { index, (idx, label) ->
                SegmentedButton(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = tabItems.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = colorScheme.secondaryContainer,
                        activeContentColor = colorScheme.onSecondaryContainer,
                        inactiveContainerColor = colorScheme.surfaceContainer,
                        inactiveContentColor = colorScheme.onSurfaceVariant,
                        activeBorderColor = colorScheme.outlineVariant,
                        inactiveBorderColor = colorScheme.outlineVariant
                    )
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (activeTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(platformChangelog, key = { it.version }) { release ->
                        BlockForgeCard(
                            containerColor = colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            BlockForgeChangelogItem(
                                version = release.version,
                                date = release.date,
                                highlights = release.highlights,
                                initialExpanded = release.initialExpanded
                            )
                        }
                    }
                }
            }
            else -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SharedCreditCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) },
                            border = null
                        )
                    }
                }

                BlockForgeTableContainer(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(filteredCredits, key = { it.name }) { credit ->
                            BlockForgeTableRow(
                                showDivider = credit != filteredCredits.last(),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(credit.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Surface(
                                            shape = ShapeDefaults.ExtraSmall,
                                            color = colorScheme.primaryContainer,
                                            contentColor = colorScheme.onPrimaryContainer,
                                            border = null
                                        ) {
                                            Text(
                                                text = credit.tag,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Surface(
                                            shape = ShapeDefaults.ExtraSmall,
                                            color = colorScheme.surfaceContainerHigh,
                                            contentColor = colorScheme.onSurfaceVariant,
                                            border = null
                                        ) {
                                            Text(
                                                text = credit.license,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = monoFont),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(credit.description, style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                FilledTonalButton(
                                    onClick = { viewModel.openUrlInBrowser(credit.url) },
                                    shape = ShapeDefaults.Small
                                ) {
                                    Text("Open Project")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
}

