package com.example.ui.onboarding.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AgentClientRow
import com.example.data.model.AuthMeResponse
import com.example.ui.auth.ServerConfigUiState
import com.example.ui.auth.components.ServerStatusPill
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
    onOpenServerConfig: () -> Unit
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

    com.example.ui.theme.EditorialBotanicalCanvas(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = onStartNewOnboarding,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                    containerColor = com.example.ui.theme.EmeraldPrimary,
                    contentColor = com.example.ui.theme.IvoryOnPrimary,
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null
                        )
                    },
                    text = { Text("Новый ПФП") },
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
                                    style = MaterialTheme.typography.labelSmall,
                                    color = com.example.ui.theme.BrassSecondary
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ServerStatusPill(
                                        serverConfig = serverConfig,
                                        onClick = onOpenServerConfig,
                                        isOnDark = false
                                    )
                                    IconButton(
                                        onClick = onRefresh,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("workspace_refresh_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Обновить список",
                                            tint = com.example.ui.theme.EmeraldPrimary
                                        )
                                    }
                                    Surface(
                                        onClick = onOpenProfile,
                                        shape = CircleShape,
                                        color = com.example.ui.theme.WarmStoneSurfaceVariant.copy(alpha = 0.85f),
                                        border = BorderStroke(1.dp, com.example.ui.theme.SubtleHairlineOutline),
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
                                                tint = com.example.ui.theme.EmeraldPrimary
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = agentProfile.displayName,
                                style = MaterialTheme.typography.displayLarge,
                                color = com.example.ui.theme.EmeraldPrimary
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
                            placeholder = { Text("Поиск по имени, телефону или email") },
                            leadingIcon = {
                                Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
                            },
                            singleLine = true,
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = com.example.ui.theme.PureCardSurface,
                                unfocusedContainerColor = com.example.ui.theme.PureCardSurface.copy(alpha = 0.86f),
                                focusedBorderColor = com.example.ui.theme.EmeraldPrimary,
                                unfocusedBorderColor = com.example.ui.theme.SubtleHairlineOutline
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
        shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
        color = com.example.ui.theme.MintSageContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, com.example.ui.theme.EmeraldPrimary.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = com.example.ui.theme.CharcoalOnBackground
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = com.example.ui.theme.EmeraldPrimary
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
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val subtitle = listOfNotNull(
                        client.email?.takeIf { it.isNotBlank() },
                        client.phone?.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (client.hasAnyPfp) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (client.hasAnyPfp) Icons.Default.CheckCircle else Icons.Outlined.TrendingUp,
                            contentDescription = null,
                            tint = if (client.hasAnyPfp) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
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
                            style = MaterialTheme.typography.labelSmall,
                            color = if (client.hasAnyPfp) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        )
                    }
                }
            }

            if (client.parsedSummaryTotalCapital != null || client.netWorth != null || client.avgMonthlyIncome != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = OnboardingFormatters.formatRub(leftValue),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    client.netWorth?.let { nw ->
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Чистый капитал",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = OnboardingFormatters.formatRub(nw),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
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
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(16.dp)
                )
            }
        }
    }
}
