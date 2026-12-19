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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Restore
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PaymentConfig
import com.example.ui.components.GhostCard
import com.example.ui.components.MetaRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.ForestCardElevated
import com.example.ui.theme.ForestHairline
import com.example.ui.theme.GhostEmerald
import com.example.ui.theme.GhostEmeraldContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnGhostEmerald
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.FormatUtils

@Composable
fun ConfigScreen(
    remoteConfig: PaymentConfig,
    isSaving: Boolean,
    onSaveConfig: (PaymentConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    var nayaPayHandle by rememberSaveable { mutableStateOf(remoteConfig.nayaPayHandle) }
    var nayaPayTitle by rememberSaveable { mutableStateOf(remoteConfig.nayaPayTitle.ifBlank { PaymentConfig.DEFAULT_TITLE }) }
    var jazzCashNumber by rememberSaveable { mutableStateOf(remoteConfig.jazzCashNumber) }
    var supportWhatsApp by rememberSaveable { mutableStateOf(remoteConfig.supportWhatsApp) }
    var githubRepoUrl by rememberSaveable { mutableStateOf(remoteConfig.githubRepoUrl) }
    var hasLocalEdits by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(remoteConfig) {
        if (!hasLocalEdits) {
            nayaPayHandle = remoteConfig.nayaPayHandle
            nayaPayTitle = remoteConfig.nayaPayTitle.ifBlank { PaymentConfig.DEFAULT_TITLE }
            jazzCashNumber = remoteConfig.jazzCashNumber
            supportWhatsApp = remoteConfig.supportWhatsApp
            githubRepoUrl = remoteConfig.githubRepoUrl
        }
    }

    val isDirty = nayaPayHandle != remoteConfig.nayaPayHandle ||
        nayaPayTitle != remoteConfig.nayaPayTitle.ifBlank { PaymentConfig.DEFAULT_TITLE } ||
        jazzCashNumber != remoteConfig.jazzCashNumber ||
        supportWhatsApp != remoteConfig.supportWhatsApp ||
        githubRepoUrl != remoteConfig.githubRepoUrl

    val titleError = nayaPayTitle.isBlank()
    val urlError = githubRepoUrl.isNotBlank() && !githubRepoUrl.trim().startsWith("https://")
    val canPush = !isSaving && !titleError && !urlError

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = GhostEmerald,
        unfocusedBorderColor = ForestHairline,
        focusedLabelColor = GhostEmerald,
        unfocusedLabelColor = TextSecondary,
        focusedContainerColor = ForestCardElevated,
        unfocusedContainerColor = ForestCardElevated,
        cursorColor = GhostEmerald,
        errorBorderColor = StatusDanger,
        errorLabelColor = StatusDanger,
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("config_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.config_header),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    StatusPill(
                        label = if (isDirty) "UNSAVED" else "SYNCED",
                        textColor = if (isDirty) StatusWarning else GhostEmerald,
                        containerColor = if (isDirty) StatusWarningContainer else GhostEmeraldContainer,
                        showDot = true,
                    )
                }
                Text(
                    text = stringResource(R.string.config_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                if (remoteConfig.updatedAtMs > 0L) {
                    Text(
                        text = "Last pushed: ${FormatUtils.formatDateTime(remoteConfig.updatedAtMs)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = TextMuted,
                    )
                }
            }
        }

        item {
            GhostCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nayaPayHandle,
                        onValueChange = {
                            nayaPayHandle = it
                            hasLocalEdits = true
                        },
                        label = { Text(stringResource(R.string.config_nayapay_iban)) },
                        placeholder = { Text("PK00NAYA1234567890123456") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("config_nayapay_iban_input"),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = TextPrimary,
                            fontFamily = JetBrainsMonoFontFamily,
                        ),
                        shape = MaterialTheme.shapes.medium,
                        colors = fieldColors,
                    )

                    OutlinedTextField(
                        value = nayaPayTitle,
                        onValueChange = {
                            nayaPayTitle = it
                            hasLocalEdits = true
                        },
                        label = { Text(stringResource(R.string.config_title_label)) },
                        isError = titleError,
                        supportingText = if (titleError) {
                            { Text(stringResource(R.string.config_required_error)) }
                        } else null,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("config_title_input"),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                        shape = MaterialTheme.shapes.medium,
                        colors = fieldColors,
                    )

                    OutlinedTextField(
                        value = jazzCashNumber,
                        onValueChange = {
                            jazzCashNumber = it
                            hasLocalEdits = true
                        },
                        label = { Text(stringResource(R.string.config_jazzcash_label)) },
                        placeholder = { Text("03XX-XXXXXXX") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("config_jazzcash_input"),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = TextPrimary,
                            fontFamily = JetBrainsMonoFontFamily,
                        ),
                        shape = MaterialTheme.shapes.medium,
                        colors = fieldColors,
                    )

                    OutlinedTextField(
                        value = supportWhatsApp,
                        onValueChange = {
                            supportWhatsApp = it
                            hasLocalEdits = true
                        },
                        label = { Text(stringResource(R.string.config_whatsapp_label)) },
                        placeholder = { Text("+923XXXXXXXXX") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("config_whatsapp_input"),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = TextPrimary,
                            fontFamily = JetBrainsMonoFontFamily,
                        ),
                        shape = MaterialTheme.shapes.medium,
                        colors = fieldColors,
                    )

                    OutlinedTextField(
                        value = githubRepoUrl,
                        onValueChange = {
                            githubRepoUrl = it
                            hasLocalEdits = true
                        },
                        label = { Text(stringResource(R.string.config_github_label)) },
                        placeholder = { Text("https://github.com/owner/repo") },
                        isError = urlError,
                        supportingText = if (urlError) {
                            { Text(stringResource(R.string.config_invalid_url)) }
                        } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("config_github_input"),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = TextPrimary,
                            fontFamily = JetBrainsMonoFontFamily,
                        ),
                        shape = MaterialTheme.shapes.medium,
                        colors = fieldColors,
                    )
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            nayaPayHandle = remoteConfig.nayaPayHandle
                            nayaPayTitle = remoteConfig.nayaPayTitle.ifBlank { PaymentConfig.DEFAULT_TITLE }
                            jazzCashNumber = remoteConfig.jazzCashNumber
                            supportWhatsApp = remoteConfig.supportWhatsApp
                            githubRepoUrl = remoteConfig.githubRepoUrl
                            hasLocalEdits = false
                        },
                        enabled = isDirty && !isSaving,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("config_revert_button"),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, ForestHairline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.config_revert))
                    }

                    Button(
                        onClick = {
                            onSaveConfig(
                                PaymentConfig(
                                    nayaPayHandle = nayaPayHandle.trim(),
                                    nayaPayTitle = nayaPayTitle.trim().ifBlank { PaymentConfig.DEFAULT_TITLE },
                                    jazzCashNumber = jazzCashNumber.trim(),
                                    supportWhatsApp = supportWhatsApp.trim(),
                                    githubRepoUrl = githubRepoUrl.trim(),
                                )
                            )
                            hasLocalEdits = false
                        },
                        enabled = canPush,
                        modifier = Modifier
                            .weight(1.6f)
                            .height(50.dp)
                            .testTag("config_push_button"),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GhostEmerald,
                            contentColor = OnGhostEmerald,
                        ),
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = OnGhostEmerald,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.config_push_live),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        item {
            GhostCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = GhostEmerald.copy(alpha = 0.25f),
            ) {
                Text(
                    text = stringResource(R.string.config_preview_title).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = GhostEmerald,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = nayaPayTitle.ifBlank { PaymentConfig.DEFAULT_TITLE },
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(6.dp))
                HorizontalDivider(color = ForestHairline, thickness = 1.dp)
                Spacer(Modifier.height(6.dp))
                MetaRow(label = "NayaPay", value = nayaPayHandle)
                MetaRow(label = "Jazz/Easy", value = jazzCashNumber)
                MetaRow(label = "WhatsApp", value = supportWhatsApp)
                MetaRow(label = "GitHub", value = githubRepoUrl, monospace = false)
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
