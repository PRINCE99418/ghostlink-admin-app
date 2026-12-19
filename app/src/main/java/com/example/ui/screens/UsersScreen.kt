package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GhostUser
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FilterChipRow
import com.example.ui.components.GhostCard
import com.example.ui.components.MetaRow
import com.example.ui.components.SearchInputField
import com.example.ui.components.StatusPill
import com.example.ui.theme.ForestCard
import com.example.ui.theme.ForestHairline
import com.example.ui.theme.GhostEmerald
import com.example.ui.theme.GhostEmeraldContainer
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusPro
import com.example.ui.theme.StatusProContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.FormatUtils
import com.example.viewmodel.UserFilter

@Composable
fun UsersScreen(
    allUsers: List<GhostUser>,
    filteredUsers: List<GhostUser>,
    filter: UserFilter,
    searchQuery: String,
    busyKeys: Set<String>,
    onFilterChange: (UserFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleLock: (GhostUser) -> Unit,
    onExtend7Days: (GhostUser) -> Unit,
    onGrantPro: (GhostUser) -> Unit,
    onToggleBan: (GhostUser) -> Unit,
    onCopied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var banTarget by remember { mutableStateOf<GhostUser?>(null) }

    val activeCount = allUsers.count { !it.locked && !it.isBanned }
    val lockedCount = allUsers.count { it.locked && !it.isBanned }
    val bannedCount = allUsers.count { it.isBanned }
    val proCount = allUsers.count { it.isPro }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SearchInputField(
                query = searchQuery,
                placeholder = stringResource(R.string.users_search_hint),
                onQueryChange = onSearchChange,
                testTag = "users_search_input",
            )
            FilterChipRow(
                items = listOf(
                    UserFilter.ALL to "All (${allUsers.size})",
                    UserFilter.ACTIVE to "Active ($activeCount)",
                    UserFilter.PRO to "Pro ($proCount)",
                    UserFilter.LOCKED to "Locked ($lockedCount)",
                    UserFilter.BANNED to "Banned ($bannedCount)",
                ),
                selected = filter,
                onSelect = onFilterChange,
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("users_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (filteredUsers.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Group,
                        message = stringResource(R.string.users_empty),
                    )
                }
            } else {
                items(filteredUsers, key = { it.userId }) { user ->
                    val isBusy = "usr_${user.userId}" in busyKeys
                    UserAccountCard(
                        user = user,
                        isBusy = isBusy,
                        onCopy = { label, value ->
                            FormatUtils.copyToClipboard(context, label, value)
                            onCopied()
                        },
                        onToggleLock = { onToggleLock(user) },
                        onExtend7Days = { onExtend7Days(user) },
                        onGrantPro = { onGrantPro(user) },
                        onBanClick = {
                            if (user.isBanned) onToggleBan(user) else banTarget = user
                        },
                    )
                }
            }
        }
    }

    banTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { banTarget = null },
            containerColor = ForestCard,
            title = {
                Text(
                    text = stringResource(R.string.users_ban_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
            },
            text = {
                Text(
                    text = "${stringResource(R.string.users_ban_message)}\n\nAccount: ${target.email.ifBlank { target.userId }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toBan = target
                        banTarget = null
                        onToggleBan(toBan)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusDanger,
                        contentColor = TextPrimary,
                    ),
                    modifier = Modifier.testTag("confirm_ban_button"),
                ) {
                    Text(stringResource(R.string.action_confirm_ban))
                }
            },
            dismissButton = {
                TextButton(onClick = { banTarget = null }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun UserAccountCard(
    user: GhostUser,
    isBusy: Boolean,
    onCopy: (String, String) -> Unit,
    onToggleLock: () -> Unit,
    onExtend7Days: () -> Unit,
    onGrantPro: () -> Unit,
    onBanClick: () -> Unit,
) {
    val (statusLabel, statusColor, statusBg) = when {
        user.isBanned -> Triple("BANNED", StatusDanger, StatusDangerContainer)
        user.locked -> Triple("LOCKED", StatusWarning, StatusWarningContainer)
        else -> Triple("ACTIVE", GhostEmerald, GhostEmeraldContainer)
    }
    val (relativeExpiry, isExpired) = FormatUtils.formatRelativeExpiry(user.expiresAtMs)

    GhostCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("user_card_${user.userId}"),
        borderColor = when {
            user.isBanned -> StatusDanger.copy(alpha = 0.4f)
            user.locked -> StatusWarning.copy(alpha = 0.35f)
            else -> ForestHairline
        },
    ) {
        if (isBusy) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                color = GhostEmerald,
                trackColor = GhostEmeraldContainer,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.email.ifBlank { user.userId },
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPill(
                        label = user.plan.uppercase(),
                        textColor = if (user.isPro) StatusPro else StatusInfo,
                        containerColor = if (user.isPro) StatusProContainer else StatusInfoContainer,
                    )
                    StatusPill(
                        label = "${user.maxNumbers} SLOT${if (user.maxNumbers == 1L) "" else "S"}",
                        textColor = TextSecondary,
                        containerColor = ForestCard,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            StatusPill(
                label = statusLabel,
                textColor = statusColor,
                containerColor = statusBg,
                showDot = true,
            )
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = ForestHairline, thickness = 1.dp)
        Spacer(Modifier.height(6.dp))

        MetaRow(
            label = "Phone",
            value = user.phoneMasked,
        )
        MetaRow(
            label = "Device Hash",
            value = FormatUtils.shortHash(user.deviceIdHash, 10, 6),
            onCopy = if (user.deviceIdHash.isNotBlank()) {
                { onCopy("Device Hash", user.deviceIdHash) }
            } else null,
        )
        MetaRow(
            label = "Last IP",
            value = user.lastIp,
        )
        MetaRow(
            label = "Expires",
            value = "${FormatUtils.formatDateTime(user.expiresAtMs)} ($relativeExpiry)",
            monospace = false,
            valueColor = if (isExpired) StatusDanger else TextPrimary,
        )

        Spacer(Modifier.height(12.dp))

        // Compact 2x2 action grid keeping every touch target >= 48.dp
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onToggleLock,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("lock_btn_${user.userId}"),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (user.locked) GhostEmerald.copy(alpha = 0.5f) else StatusWarning.copy(alpha = 0.45f),
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (user.locked) GhostEmerald else StatusWarning,
                    ),
                ) {
                    Icon(
                        imageVector = if (user.locked) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (user.locked) stringResource(R.string.action_unlock) else stringResource(R.string.action_lock),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }

                OutlinedButton(
                    onClick = onExtend7Days,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("plus7d_btn_${user.userId}"),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    border = BorderStroke(1.dp, StatusInfo.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusInfo),
                ) {
                    Text(
                        text = stringResource(R.string.action_plus_7d),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onGrantPro,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .testTag("grant_pro_btn_${user.userId}"),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    border = BorderStroke(1.dp, StatusPro.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusPro),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WorkspacePremium,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.action_grant_pro),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }

                OutlinedButton(
                    onClick = onBanClick,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("ban_btn_${user.userId}"),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (user.isBanned) GhostEmerald.copy(alpha = 0.5f) else StatusDanger.copy(alpha = 0.5f),
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (user.isBanned) GhostEmerald else StatusDanger,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Block,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (user.isBanned) stringResource(R.string.action_unban) else stringResource(R.string.action_ban),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
