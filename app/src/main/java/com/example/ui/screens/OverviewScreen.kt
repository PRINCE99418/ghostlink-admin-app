package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.LockPerson
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.OverviewStats
import com.example.data.model.PaymentRequest
import com.example.data.model.TrialRegistryEntry
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GhostCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ForestCard
import com.example.ui.theme.ForestCardElevated
import com.example.ui.theme.ForestHairline
import com.example.ui.theme.GhostEmerald
import com.example.ui.theme.GhostEmeraldContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusPro
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.FormatUtils

@Composable
fun OverviewScreen(
    stats: OverviewStats,
    pendingPayments: List<PaymentRequest>,
    trialRegistry: List<TrialRegistryEntry>,
    onOpenPayments: () -> Unit,
    onOpenUsers: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("overview_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            RevenueHeroCard(
                revenuePkr = stats.approvedRevenuePkr,
                activeUsers = stats.activeUsersCount,
                proUsers = stats.proUsersCount,
                totalUsers = stats.totalUsers,
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KpiMetricCard(
                        title = stringResource(R.string.overview_total_users),
                        value = FormatUtils.formatNumber(stats.totalUsers.toLong()),
                        icon = Icons.Outlined.Group,
                        accent = GhostEmerald,
                        accentBg = GhostEmeraldContainer,
                        onClick = onOpenUsers,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_total_users"),
                    )
                    KpiMetricCard(
                        title = stringResource(R.string.overview_locked_banned),
                        value = FormatUtils.formatNumber(stats.lockedOrBannedCount.toLong()),
                        icon = Icons.Outlined.LockPerson,
                        accent = StatusDanger,
                        accentBg = StatusDangerContainer,
                        onClick = onOpenUsers,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_locked_banned"),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KpiMetricCard(
                        title = stringResource(R.string.overview_pending_payments),
                        value = FormatUtils.formatNumber(stats.pendingPaymentsCount.toLong()),
                        icon = Icons.Outlined.Payments,
                        accent = StatusWarning,
                        accentBg = StatusWarningContainer,
                        onClick = onOpenPayments,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_pending_payments"),
                    )
                    KpiMetricCard(
                        title = stringResource(R.string.overview_trial_locks),
                        value = FormatUtils.formatNumber(stats.cloudTrialLocksCount.toLong()),
                        icon = Icons.Outlined.Shield,
                        accent = StatusInfo,
                        accentBg = StatusInfoContainer,
                        onClick = null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_trial_locks"),
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = stringResource(R.string.overview_pending_queue),
                actionLabel = stringResource(R.string.overview_view_all),
                onAction = onOpenPayments,
            )
        }

        if (pendingPayments.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.ReceiptLong,
                    message = stringResource(R.string.overview_no_pending),
                )
            }
        } else {
            items(pendingPayments.take(3), key = { it.docId.ifBlank { it.tid } }) { req ->
                GhostCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenPayments,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = req.tid,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${req.planLabel} · ${req.senderName.ifBlank { req.email }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = FormatUtils.formatPkr(req.amountPkr),
                                style = MaterialTheme.typography.titleSmall,
                                color = GhostEmerald,
                            )
                            Spacer(Modifier.height(4.dp))
                            StatusPill(
                                label = req.method.ifBlank { "PENDING" }.uppercase(),
                                textColor = StatusWarning,
                                containerColor = StatusWarningContainer,
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(2.dp))
            SectionHeader(
                title = stringResource(R.string.overview_trial_registry),
                actionLabel = null,
                onAction = null,
            )
        }

        if (trialRegistry.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Shield,
                    message = stringResource(R.string.overview_no_trials),
                )
            }
        } else {
            item {
                GhostCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    trialRegistry.take(5).forEachIndexed { index, entry ->
                        if (index > 0) {
                            HorizontalDivider(color = ForestHairline, thickness = 1.dp)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = FormatUtils.shortHash(entry.phoneHash, 10, 6),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                    ),
                                    color = TextPrimary,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "IP ${entry.lastIp.ifBlank { "—" }} · Dev ${FormatUtils.shortHash(entry.deviceIdHash, 6, 4)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            StatusPill(
                                label = entry.status.uppercase(),
                                textColor = StatusInfo,
                                containerColor = StatusInfoContainer,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun RevenueHeroCard(
    revenuePkr: Long,
    activeUsers: Int,
    proUsers: Int,
    totalUsers: Int,
) {
    val proRatio = if (totalUsers > 0) (proUsers.toFloat() / totalUsers.toFloat()).coerceIn(0f, 1f) else 0f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(ForestCard)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(GhostEmerald.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.9f, size.height * 0.15f),
                        radius = size.width * 0.7f,
                    ),
                    center = Offset(size.width * 0.9f, size.height * 0.15f),
                    radius = size.width * 0.7f,
                )
            }
            .padding(20.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.overview_revenue_label).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
                StatusPill(
                    label = "APPROVED",
                    textColor = GhostEmerald,
                    containerColor = GhostEmeraldContainer,
                    showDot = true,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = FormatUtils.formatPkr(revenuePkr),
                style = MaterialTheme.typography.displayLarge,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("overview_revenue_value"),
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Active accounts: $activeUsers",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Text(
                    text = "Pro mix: $proUsers / $totalUsers",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusPro,
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(ForestCardElevated),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(proRatio)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(GhostEmerald, StatusPro)
                            )
                        ),
                )
            }
        }
    }
}

@Composable
private fun KpiMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    accentBg: Color,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    GhostCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accentBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = GhostEmerald,
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = GhostEmerald,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
