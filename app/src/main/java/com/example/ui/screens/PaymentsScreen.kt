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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.data.model.PaymentRequest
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
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnGhostEmerald
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.FormatUtils
import com.example.viewmodel.PaymentFilter

@Composable
fun PaymentsScreen(
    allRequests: List<PaymentRequest>,
    filteredRequests: List<PaymentRequest>,
    filter: PaymentFilter,
    searchQuery: String,
    busyKeys: Set<String>,
    onFilterChange: (PaymentFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onApprove: (PaymentRequest) -> Unit,
    onReject: (PaymentRequest, String) -> Unit,
    onCopied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var rejectTarget by remember { mutableStateOf<PaymentRequest?>(null) }
    var rejectNote by remember { mutableStateOf("") }

    val pendingCount = allRequests.count { it.isPending }
    val approvedCount = allRequests.count { it.isApproved }
    val rejectedCount = allRequests.count { it.isRejected }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SearchInputField(
                query = searchQuery,
                placeholder = stringResource(R.string.payments_search_hint),
                onQueryChange = onSearchChange,
                testTag = "payments_search_input",
            )
            FilterChipRow(
                items = listOf(
                    PaymentFilter.PENDING to "Pending ($pendingCount)",
                    PaymentFilter.ALL to "All (${allRequests.size})",
                    PaymentFilter.APPROVED to "Approved ($approvedCount)",
                    PaymentFilter.REJECTED to "Rejected ($rejectedCount)",
                ),
                selected = filter,
                onSelect = onFilterChange,
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("payments_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (filteredRequests.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Payments,
                        message = stringResource(R.string.payments_empty),
                    )
                }
            } else {
                items(filteredRequests, key = { it.docId.ifBlank { it.tid } }) { req ->
                    val isBusy = "pay_${req.docId.ifBlank { req.tid }}" in busyKeys
                    PaymentRequestCard(
                        request = req,
                        isBusy = isBusy,
                        onCopy = { label, value ->
                            FormatUtils.copyToClipboard(context, label, value)
                            onCopied()
                        },
                        onApprove = { onApprove(req) },
                        onRejectClick = {
                            rejectNote = ""
                            rejectTarget = req
                        },
                    )
                }
            }
        }
    }

    rejectTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            containerColor = ForestCard,
            title = {
                Text(
                    text = stringResource(R.string.payments_reject_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "TID: ${target.tid}\n${FormatUtils.formatPkr(target.amountPkr)} · ${target.planLabel}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = TextSecondary,
                    )
                    OutlinedTextField(
                        value = rejectNote,
                        onValueChange = { rejectNote = it },
                        label = { Text(stringResource(R.string.payments_reject_note_label)) },
                        placeholder = { Text(stringResource(R.string.payments_reject_note_placeholder)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reject_note_input"),
                        singleLine = false,
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StatusDanger,
                            unfocusedBorderColor = ForestHairline,
                            focusedLabelColor = StatusDanger,
                            cursorColor = StatusDanger,
                        ),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toReject = target
                        val note = rejectNote
                        rejectTarget = null
                        onReject(toReject, note)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusDanger,
                        contentColor = TextPrimary,
                    ),
                    modifier = Modifier.testTag("confirm_reject_button"),
                ) {
                    Text(stringResource(R.string.action_confirm_reject))
                }
            },
            dismissButton = {
                TextButton(onClick = { rejectTarget = null }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun PaymentRequestCard(
    request: PaymentRequest,
    isBusy: Boolean,
    onCopy: (String, String) -> Unit,
    onApprove: () -> Unit,
    onRejectClick: () -> Unit,
) {
    val (statusTextColor, statusBgColor) = when {
        request.isApproved -> GhostEmerald to GhostEmeraldContainer
        request.isRejected -> StatusDanger to StatusDangerContainer
        else -> StatusWarning to StatusWarningContainer
    }

    GhostCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payment_card_${request.tid}"),
        borderColor = if (request.isPending) StatusWarning.copy(alpha = 0.3f) else ForestHairline,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = FormatUtils.formatPkr(request.amountPkr),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${request.planLabel} · ${request.planDays}d · ${request.method.ifBlank { "Manual" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = GhostEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            StatusPill(
                label = request.status,
                textColor = statusTextColor,
                containerColor = statusBgColor,
                showDot = request.isPending,
            )
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = ForestHairline, thickness = 1.dp)
        Spacer(Modifier.height(6.dp))

        MetaRow(
            label = "TID",
            value = request.tid,
            valueColor = TextPrimary,
            onCopy = { onCopy("TID", request.tid) },
        )
        MetaRow(
            label = "Sender",
            value = request.senderName,
            monospace = false,
        )
        MetaRow(
            label = "Email",
            value = request.email,
            monospace = false,
            onCopy = if (request.email.isNotBlank()) ({ onCopy("Email", request.email) }) else null,
        )
        MetaRow(
            label = "Phone",
            value = request.userNumberMasked,
        )
        MetaRow(
            label = "IP Address",
            value = request.ipAddress,
        )
        MetaRow(
            label = "Device Hash",
            value = FormatUtils.shortHash(request.deviceIdHash, 10, 6),
            onCopy = if (request.deviceIdHash.isNotBlank()) {
                { onCopy("Device Hash", request.deviceIdHash) }
            } else null,
        )
        if (request.createdAtMs > 0L) {
            MetaRow(
                label = "Submitted",
                value = FormatUtils.formatShortDate(request.createdAtMs),
            )
        }

        if (request.adminNote.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Note: ${request.adminNote}",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
            )
        }

        if (request.isPending) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onRejectClick,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("reject_btn_${request.tid}"),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, StatusDanger.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusDanger),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_reject))
                }
                Button(
                    onClick = onApprove,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1.35f)
                        .height(48.dp)
                        .testTag("approve_btn_${request.tid}"),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GhostEmerald,
                        contentColor = OnGhostEmerald,
                    ),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = OnGhostEmerald,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_approve),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
