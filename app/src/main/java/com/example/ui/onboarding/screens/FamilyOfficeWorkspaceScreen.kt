package com.example.ui.onboarding.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AgentClientRow
import com.example.data.model.AuthMeResponse
import com.example.ui.auth.ServerConfigUiState
import com.example.ui.theme.ObsidianPalette
import com.example.ui.theme.QuestionnaireStageCanvas
import com.example.ui.theme.QuestionnaireStyleTokens
import com.example.ui.theme.QuestionnaireVisualStyle
import com.example.util.OnboardingFormatters

@Composable
fun FamilyOfficeWorkspaceScreen(
    agentProfile: AuthMeResponse,
    clients: List<AgentClientRow>,
    searchQuery: String,
    serverConfig: ServerConfigUiState,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenClient: (AgentClientRow) -> Unit,
    onStartNewOnboarding: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenServerConfig: () -> Unit,
    onOpenDesignConcepts: () -> Unit = {}
) {
    val filteredClients = clients.filter { client ->
        if (searchQuery.isBlank()) true
        else {
            val q = searchQuery.trim().lowercase()
            client.displayName.lowercase().contains(q) ||
                (client.email?.lowercase()?.contains(q) == true) ||
                (client.phone?.lowercase()?.contains(q) == true)
        }
    }
    val activePlansCount = clients.count { it.hasAnyPfp }
    val obsidianTokens = remember {
        QuestionnaireStyleTokens.forStyle(QuestionnaireVisualStyle.OBSIDIAN_GOLD)
    }

    QuestionnaireStageCanvas(tokens = obsidianTokens, modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = onStartNewOnboarding,
                    shape = RoundedCornerShape(999.dp),
                    containerColor = ObsidianPalette.Gold,
                    contentColor = ObsidianPalette.GoldInk,
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null
                        )
                    },
                    text = { Text("Новый ПФП", fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier
                        .navigationBarsPadding()
                        .testTag("workspace_new_pfp_fab")
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 22.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 580.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "FAMILY OFFICE • ПОРТФЕЛЬ ПФП",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ObsidianPalette.Gold
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    IconButton(
                                        onClick = onRefresh,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("workspace_refresh_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Обновить список",
                                            tint = ObsidianPalette.TextSecondary
                                        )
                                    }
                                    Surface(
                                        onClick = onOpenProfile,
                                        shape = CircleShape,
                                        color = ObsidianPalette.CardSurface,
                                        border = BorderStroke(1.dp, ObsidianPalette.BorderGold),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("workspace_profile_btn")
                                    ) {
                                        Box(
                                            modifier = Modifier.size(38.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AccountCircle,
                                                contentDescription = "Профиль",
                                                tint = ObsidianPalette.Gold
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = agentProfile.displayName,
                                style = MaterialTheme.typography.displayLarge,
                                color = ObsidianPalette.TextPrimary
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                WorkspaceMetricChip(label = "Клиентов", value = clients.size.toString())
                                WorkspaceMetricChip(label = "Активных ПФП", value = activePlansCount.toString())
                            }
                        }
                    }
                }

                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = {
                                Text(
                                    "Поиск по имени, телефону или email",
                                    color = ObsidianPalette.TextMuted
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = null,
                                    tint = ObsidianPalette.TextSecondary
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(999.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = ObsidianPalette.CardSurface,
                                unfocusedContainerColor = ObsidianPalette.InsetSurface,
                                focusedBorderColor = ObsidianPalette.Gold,
                                unfocusedBorderColor = ObsidianPalette.BorderSubtle,
                                focusedTextColor = ObsidianPalette.TextPrimary,
                                unfocusedTextColor = ObsidianPalette.TextPrimary,
                                cursorColor = ObsidianPalette.Gold
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 580.dp)
                                .testTag("workspace_search_input")
                        )
                    }
                }

                items(filteredClients, key = { it.id }) { client ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ClientPlanRowCard(
                            client = client,
                            onClick = { onOpenClient(client) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 580.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceMetricChip(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = ObsidianPalette.CardSurface,
        border = BorderStroke(1.dp, ObsidianPalette.BorderGold)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = ObsidianPalette.TextSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = ObsidianPalette.Gold
            )
        }
    }
}

@Composable
private fun ClientPlanRowCard(
    client: AgentClientRow,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = ObsidianPalette.CardSurface,
        border = BorderStroke(1.dp, ObsidianPalette.BorderSubtle),
        modifier = modifier.testTag("client_card_${client.id}")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = client.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ObsidianPalette.TextPrimary
                    )
                    val subtitle = listOfNotNull(
                        client.email?.takeIf { it.isNotBlank() },
                        client.phone?.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = ObsidianPalette.TextSecondary
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (client.hasAnyPfp) ObsidianPalette.EmeraldSoft else ObsidianPalette.GoldSoft,
                    border = BorderStroke(
                        0.8.dp,
                        if (client.hasAnyPfp) ObsidianPalette.BorderEmerald else ObsidianPalette.BorderGold
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (client.hasAnyPfp) Icons.Default.CheckCircle else Icons.Outlined.TrendingUp,
                            contentDescription = null,
                            tint = if (client.hasAnyPfp) ObsidianPalette.Emerald else ObsidianPalette.Gold,
                            modifier = Modifier.size(14.dp)
                        )
                        val badgeLabel = when {
                            client.hasAnyPfp && client.parsedSummaryGoalsCount != null ->
                                "ПФП • ${client.parsedSummaryGoalsCount} цел."
                            client.hasAnyPfp -> "ПФП активен"
                            else -> "Без плана"
                        }
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (client.hasAnyPfp) ObsidianPalette.Emerald else ObsidianPalette.Gold
                        )
                    }
                }
            }

            if (client.parsedSummaryTotalCapital != null || client.netWorth != null || client.avgMonthlyIncome != null) {
                HorizontalDivider(color = ObsidianPalette.BorderSubtle)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val leftLabel: String
                    val leftValue: Double?
                    if (client.parsedSummaryTotalCapital != null) {
                        leftLabel = "Прогноз капитала"
                        leftValue = client.parsedSummaryTotalCapital
                    } else {
                        leftLabel = "Доход/мес"
                        leftValue = client.avgMonthlyIncome
                    }
                    if (leftValue != null) {
                        Column {
                            Text(
                                text = leftLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianPalette.TextSecondary
                            )
                            Text(
                                text = OnboardingFormatters.formatRub(leftValue),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ObsidianPalette.Gold
                            )
                        }
                    }
                    client.netWorth?.let { nw ->
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Чистый капитал",
                                style = MaterialTheme.typography.bodySmall,
                                color = ObsidianPalette.TextSecondary
                            )
                            Text(
                                text = OnboardingFormatters.formatRub(nw),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ObsidianPalette.TextPrimary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (client.hasAnyPfp) "Открыть дашборд ПФП" else "Открыть карточку",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianPalette.Gold
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = ObsidianPalette.Gold,
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(16.dp)
                )
            }
        }
    }
}
