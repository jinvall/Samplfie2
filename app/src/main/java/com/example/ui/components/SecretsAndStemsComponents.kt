package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.config.SecretsVaultRepository
import com.example.config.SecretsVaultState
import com.example.stems.DisbandStem
import com.example.stems.MvsepAlgorithm
import com.example.stems.MvsepOutputFormat
import com.example.stems.SeparatedStemTrack
import com.example.stems.StemCategory
import com.example.stems.StemPreset
import com.example.stems.StemProvider
import com.example.stems.StemSeparationUiState
import com.example.stems.StemUploadEncoding
import com.example.ui.theme.AmberHot
import com.example.ui.theme.BrushedPanel
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.GunmetalDeck
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.MagentaFx
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianChassis
import com.example.ui.theme.TacCoral
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletMod

@Composable
fun SecretsVaultDialog(
    secretsState: SecretsVaultState,
    onSaveSecret: (keyName: String, secretValue: String, providerHint: String) -> Unit,
    onDeleteSecret: (keyName: String) -> Unit,
    onDismiss: () -> Unit
) {
    var disbandKeyInput by remember { mutableStateOf("") }
    var showDisbandKey by remember { mutableStateOf(false) }
    var baseUrlInput by remember(secretsState.disbandBaseUrl) { mutableStateOf(secretsState.disbandBaseUrl) }
    var mvsepKeyInput by remember { mutableStateOf("") }
    var showMvsepKey by remember { mutableStateOf(false) }
    var mvsepUrlInput by remember(secretsState.mvsepBaseUrl) { mutableStateOf(secretsState.mvsepBaseUrl) }
    var customKeyName by remember { mutableStateOf("") }
    var customKeyValue by remember { mutableStateOf("") }
    var showCustomValue by remember { mutableStateOf(false) }
    val hasAnyStemKey = secretsState.hasDisbandKey || secretsState.hasMvsepKey

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GunmetalDeck,
        modifier = Modifier.testTag("secrets_vault_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Key,
                    contentDescription = "Keys and Secrets Store",
                    tint = if (hasAnyStemKey) EmeraldSignal else AmberHot
                )
                Column {
                    Text(
                        text = "SECRETS & KEYS VAULT",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Text(
                        text = "AES-GCM • Disband: ${secretsState.disbandKeySource} • MVSEP: ${secretsState.mvsepKeySource}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasAnyStemKey) EmeraldSignal else AmberHot,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Disband API Key Card
                Surface(
                    color = ObsidianChassis,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (secretsState.hasDisbandKey) EmeraldSignal else AmberHot)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "DISBAND STEM API KEY",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = NeonCyan,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 6.dp)
                            )
                            Text(
                                text = if (secretsState.hasDisbandKey) "SET" else "MISSING",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (secretsState.hasDisbandKey) EmeraldSignal else TacCoral,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.testTag("secrets_disband_status")
                            )
                        }
                        OutlinedTextField(
                            value = disbandKeyInput,
                            onValueChange = { disbandKeyInput = it },
                            label = { Text("Enter DISBAND_API_KEY (Bearer)") },
                            singleLine = true,
                            visualTransformation = if (showDisbandKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showDisbandKey = !showDisbandKey }) {
                                    Icon(
                                        imageVector = if (showDisbandKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "Toggle key visibility",
                                        tint = TextSecondary
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("secrets_disband_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (disbandKeyInput.isNotBlank()) {
                                        onSaveSecret(
                                            SecretsVaultRepository.KEY_DISBAND_API_KEY,
                                            disbandKeyInput,
                                            "Disband Stem API"
                                        )
                                        disbandKeyInput = ""
                                    }
                                },
                                enabled = disbandKeyInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSignal),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("secrets_save_disband_button")
                            ) {
                                Text("SAVE KEY", color = ObsidianChassis)
                            }
                            OutlinedButton(
                                onClick = { onDeleteSecret(SecretsVaultRepository.KEY_DISBAND_API_KEY) },
                                border = BorderStroke(1.dp, TacCoral),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("CLEAR", color = TacCoral)
                            }
                        }

                        OutlinedTextField(
                            value = baseUrlInput,
                            onValueChange = { baseUrlInput = it },
                            label = { Text("Disband API Base URL") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("secrets_disband_url_input")
                        )
                        OutlinedButton(
                            onClick = {
                                onSaveSecret(
                                    SecretsVaultRepository.KEY_DISBAND_BASE_URL,
                                    baseUrlInput,
                                    "Disband Endpoint"
                                )
                            },
                            border = BorderStroke(1.dp, NeonCyan),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("SAVE ENDPOINT URL", color = NeonCyan)
                        }
                    }
                }

                // MVSEP API Token Card
                Surface(
                    color = ObsidianChassis,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (secretsState.hasMvsepKey) EmeraldSignal else VioletMod)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "MVSEP API TOKEN (MVSEP.COM)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MagentaFx,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 6.dp)
                            )
                            Text(
                                text = if (secretsState.hasMvsepKey) "SET" else "MISSING",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (secretsState.hasMvsepKey) EmeraldSignal else TacCoral,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.testTag("secrets_mvsep_status")
                            )
                        }
                        OutlinedTextField(
                            value = mvsepKeyInput,
                            onValueChange = { if (it.length <= 256) mvsepKeyInput = it },
                            label = { Text("Enter MVSEP_API_KEY") },
                            singleLine = true,
                            visualTransformation = if (showMvsepKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showMvsepKey = !showMvsepKey }) {
                                    Icon(
                                        imageVector = if (showMvsepKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "Toggle MVSEP token visibility",
                                        tint = TextSecondary
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("secrets_mvsep_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (mvsepKeyInput.isNotBlank()) {
                                        onSaveSecret(
                                            SecretsVaultRepository.KEY_MVSEP_API_KEY,
                                            mvsepKeyInput,
                                            "MVSEP Stem API"
                                        )
                                        mvsepKeyInput = ""
                                    }
                                },
                                enabled = mvsepKeyInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSignal),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("secrets_save_mvsep_button")
                            ) {
                                Text("SAVE MVSEP KEY", color = ObsidianChassis)
                            }
                            OutlinedButton(
                                onClick = { onDeleteSecret(SecretsVaultRepository.KEY_MVSEP_API_KEY) },
                                border = BorderStroke(1.dp, TacCoral),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("CLEAR", color = TacCoral)
                            }
                        }

                        OutlinedTextField(
                            value = mvsepUrlInput,
                            onValueChange = { if (it.length <= 256) mvsepUrlInput = it },
                            label = { Text("MVSEP API Base URL") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("secrets_mvsep_url_input")
                        )
                        OutlinedButton(
                            onClick = {
                                onSaveSecret(
                                    SecretsVaultRepository.KEY_MVSEP_BASE_URL,
                                    mvsepUrlInput,
                                    "MVSEP Endpoint"
                                )
                            },
                            border = BorderStroke(1.dp, MagentaFx),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("SAVE MVSEP URL", color = MagentaFx)
                        }
                    }
                }

                // Stored Entries List
                Surface(
                    color = ObsidianChassis,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, HairlineDivider)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "STORED KEYS & SECRETS (${secretsState.entries.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        if (secretsState.entries.isEmpty()) {
                            Text(
                                text = "No keys stored yet. Add DISBAND_API_KEY above or custom tokens below.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        } else {
                            secretsState.entries.forEach { entry ->
                                Surface(
                                    color = BrushedPanel,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, HairlineDivider)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.keyName,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = NeonCyan,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${entry.maskedValue} • ${entry.providerHint}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (!entry.isFromBuildConfig) {
                                            IconButton(
                                                onClick = { onDeleteSecret(entry.keyName) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Delete,
                                                    contentDescription = "Delete ${entry.keyName}",
                                                    tint = TacCoral
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Add Custom Secret Key/Value
                Surface(
                    color = ObsidianChassis,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, HairlineDivider)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "ADD CUSTOM KEY / SECRET",
                            style = MaterialTheme.typography.labelMedium,
                            color = VioletMod
                        )
                        OutlinedTextField(
                            value = customKeyName,
                            onValueChange = { customKeyName = it },
                            label = { Text("Key Name (e.g. STUDIO_WEBHOOK_TOKEN)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("secrets_custom_name_input")
                        )
                        OutlinedTextField(
                            value = customKeyValue,
                            onValueChange = { customKeyValue = it },
                            label = { Text("Secret Value") },
                            singleLine = true,
                            visualTransformation = if (showCustomValue) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showCustomValue = !showCustomValue }) {
                                    Icon(
                                        imageVector = if (showCustomValue) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "Toggle custom secret visibility",
                                        tint = TextSecondary
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("secrets_custom_value_input")
                        )
                        Button(
                            onClick = {
                                if (customKeyName.isNotBlank() && customKeyValue.isNotBlank()) {
                                    onSaveSecret(customKeyName, customKeyValue, "Custom Secret")
                                    customKeyName = ""
                                    customKeyValue = ""
                                }
                            },
                            enabled = customKeyName.isNotBlank() && customKeyValue.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = VioletMod),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("secrets_save_custom_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = ObsidianChassis)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("STORE SECRET", color = ObsidianChassis)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("DONE", color = NeonCyan)
            }
        }
    )
}

@Composable
fun AllStemsConfirmationDialog(
    estimatedCredits: Int,
    durationSec: Float,
    onConfirmAllStems: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GunmetalDeck,
        modifier = Modifier.testTag("all_stems_confirm_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = "High Credit Cost Warning",
                    tint = AmberHot
                )
                Text(
                    text = "SEPARATE ALL STEMS?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AmberHot
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "No specific stem set is selected. Running Disband without selecting stems separates ALL 6 core stems (Vocals, Drums, Bass, Guitar, Piano, Other).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                Surface(
                    color = ObsidianChassis,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, AmberHot.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = "Audio: ${"%.1f".format(durationSec)}s • Est. Cost: ~$estimatedCredits Disband credits.\nTip: Pick individual stems (e.g. Vocals Only or Vocals + Drums) to lower credit usage.",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberHot,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmAllStems,
                colors = ButtonDefaults.buttonColors(containerColor = AmberHot),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_all_stems_button")
            ) {
                Text("CONFIRM ALL STEMS", color = ObsidianChassis)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, NeonCyan),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("cancel_all_stems_button")
            ) {
                Text("PICK STEMS INSTEAD", color = NeonCyan)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DisbandStemSeparationPanel(
    stemState: StemSeparationUiState,
    secretsState: SecretsVaultState,
    hasAudio: Boolean,
    onToggleStem: (DisbandStem) -> Unit,
    onApplyPreset: (StemPreset) -> Unit,
    onSetUseSelectionOnly: (Boolean) -> Unit,
    onRequestSeparation: () -> Unit,
    onCancelSeparation: () -> Unit,
    onOpenSecretsVault: () -> Unit,
    onLoadStemToDeck: (String) -> Unit,
    onSendStemToLooper: (String, Int) -> Unit,
    onAddStemToTimeline: (String, Int) -> Unit,
    onSendAllStemsToTimeline: () -> Unit,
    onSendAllStemsToLooper: () -> Unit = {},
    onExportStemWav: (String) -> Unit = {},
    onSetProvider: (StemProvider) -> Unit = {},
    onSetUploadUrlOnly: (Boolean) -> Unit = {},
    onSetUploadEncoding: (StemUploadEncoding) -> Unit = {},
    onSetRemoteAudioUrl: (String) -> Unit = {},
    onSetMvsepAlgorithm: (MvsepAlgorithm) -> Unit = {},
    onSetMvsepOutputFormat: (MvsepOutputFormat) -> Unit = {},
    onSetCustomMvsepSepType: (String) -> Unit = {},
    onClearDebugLog: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showSubStems by remember { mutableStateOf(false) }
    var showFullErrorDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val isMvsep = stemState.provider == StemProvider.MVSEP
    val activeHasKey = if (isMvsep) secretsState.hasMvsepKey else secretsState.hasDisbandKey
    val activeKeySource = if (isMvsep) secretsState.mvsepKeySource else secretsState.disbandKeySource
    val hasRemoteUrl = stemState.remoteAudioUrl.trim().let {
        it.startsWith("http://") || it.startsWith("https://")
    }

    fun copyDiagnosticsText(text: String, toastLabel: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("samplfie_stem_diagnostics", text))
        Toast.makeText(context, toastLabel, Toast.LENGTH_SHORT).show()
    }

    HardwarePanel(
        borderColor = MagentaFx.copy(alpha = 0.55f),
        modifier = modifier.testTag("stem_separation_panel")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AI STEM SEPARATION (${stemState.provider.badge})",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MagentaFx
                )
                Text(
                    text = if (activeHasKey) {
                        if (isMvsep) {
                            "MVSEP KEY READY ($activeKeySource) • ${stemState.mvsepAlgorithm.label}"
                        } else {
                            "KEY READY ($activeKeySource) • ${stemState.selectedStems.size.let { if (it == 0) "ALL-STEMS PROMPT" else "$it STEM(S)" }}"
                        }
                    } else {
                        "${stemState.provider.badge} KEY MISSING — TAP KEYS VAULT"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (activeHasKey) EmeraldSignal else AmberHot,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                color = if (activeHasKey) EmeraldSignal.copy(alpha = 0.16f) else AmberHot.copy(alpha = 0.18f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (activeHasKey) EmeraldSignal else AmberHot),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenSecretsVault)
                    .testTag("stems_open_secrets_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Key,
                        contentDescription = "Open Keys and Secrets Store",
                        tint = if (activeHasKey) EmeraldSignal else AmberHot,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (activeHasKey) "KEYS OK" else "SET KEY",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (activeHasKey) EmeraldSignal else AmberHot
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Provider Selector Row (Disband vs MVSEP)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HardwareChipToggle(
                label = "DISBAND API",
                selected = stemState.provider == StemProvider.DISBAND,
                onClick = { onSetProvider(StemProvider.DISBAND) },
                accentColor = MagentaFx,
                modifier = Modifier.testTag("stem_provider_disband")
            )
            HardwareChipToggle(
                label = "MVSEP API",
                selected = stemState.provider == StemProvider.MVSEP,
                onClick = { onSetProvider(StemProvider.MVSEP) },
                accentColor = NeonCyan,
                modifier = Modifier.testTag("stem_provider_mvsep")
            )
            if (!isMvsep) {
                HardwareChipToggle(
                    label = if (stemState.uploadUrlOnly) "UPLOAD URL ONLY: ON" else "UPLOAD URL ONLY: OFF",
                    selected = stemState.uploadUrlOnly,
                    onClick = { onSetUploadUrlOnly(!stemState.uploadUrlOnly) },
                    accentColor = EmeraldSignal,
                    modifier = Modifier.testTag("stem_upload_url_only_toggle")
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Upload Payload Encoding (<= 4.2MB limit for Vercel / MVSEP)
        Text(
            text = "UPLOAD ENCODING (<=4.2MB MP3 / MONO CAP)",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StemUploadEncoding.entries.forEach { enc ->
                HardwareChipToggle(
                    label = enc.label,
                    selected = stemState.uploadEncoding == enc,
                    onClick = { onSetUploadEncoding(enc) },
                    accentColor = AmberHot,
                    modifier = Modifier.testTag("stem_encoding_${enc.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = stemState.remoteAudioUrl,
            onValueChange = { if (it.length <= 512) onSetRemoteAudioUrl(it) },
            label = { Text("Optional Remote Audio URL (skip upload)") },
            singleLine = true,
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 58.dp)
                .testTag("stem_remote_url_input")
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (!isMvsep) {
            // Quick Preset Row
            Text("QUICK STEM PRESETS", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StemPreset.entries.forEach { preset ->
                    val isMatch = preset.stems == stemState.selectedStems
                    HardwareChipToggle(
                        label = preset.label,
                        selected = isMatch,
                        onClick = { onApplyPreset(preset) },
                        accentColor = if (preset == StemPreset.UNSPECIFIED_ALL) AmberHot else NeonCyan,
                        modifier = Modifier.testTag("stem_preset_${preset.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Individual Stem Toggle Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "INDIVIDUAL STEMS (EMPTY = PROMPT ALL STEMS)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { showSubStems = !showSubStems }) {
                    Text(if (showSubStems) "HIDE PRO SUBS" else "+ PRO SUB-STEMS", color = VioletMod)
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DisbandStem.entries.filter { it.category == StemCategory.PRIMARY }.forEach { stem ->
                    HardwareChipToggle(
                        label = stem.label,
                        selected = stemState.selectedStems.contains(stem),
                        onClick = { onToggleStem(stem) },
                        accentColor = MagentaFx,
                        modifier = Modifier.testTag("stem_chip_${stem.apiId}")
                    )
                }
            }

            AnimatedVisibility(visible = showSubStems) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DisbandStem.entries.filter { it.category != StemCategory.PRIMARY }.forEach { stem ->
                        HardwareChipToggle(
                            label = stem.label,
                            selected = stemState.selectedStems.contains(stem),
                            onClick = { onToggleStem(stem) },
                            accentColor = VioletMod,
                            modifier = Modifier.testTag("stem_chip_${stem.apiId}")
                        )
                    }
                }
            }
        } else {
            // MVSEP Model & Format Configuration
            Text("MVSEP SEPARATION MODEL", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MvsepAlgorithm.entries.forEach { algo ->
                    HardwareChipToggle(
                        label = algo.label,
                        selected = stemState.mvsepAlgorithm == algo && stemState.customMvsepSepType.isBlank(),
                        onClick = {
                            onSetCustomMvsepSepType("")
                            onSetMvsepAlgorithm(algo)
                        },
                        accentColor = NeonCyan,
                        modifier = Modifier.testTag("mvsep_algo_${algo.name.lowercase()}")
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = stemState.customMvsepSepType,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(4)
                        onSetCustomMvsepSepType(digits)
                    },
                    label = { Text("Custom ID", maxLines = 1, softWrap = false) },
                    singleLine = true,
                    maxLines = 1,
                    modifier = Modifier
                        .width(120.dp)
                        .heightIn(max = 58.dp)
                        .testTag("mvsep_custom_septype_input")
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MvsepOutputFormat.entries.forEach { fmt ->
                        HardwareChipToggle(
                            label = fmt.label,
                            selected = stemState.mvsepOutputFormat == fmt,
                            onClick = { onSetMvsepOutputFormat(fmt) },
                            accentColor = EmeraldSignal,
                            modifier = Modifier.testTag("mvsep_fmt_${fmt.name.lowercase()}")
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Source Scope & Separate Action Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HardwareChipToggle(
                label = if (stemState.useSelectionOnly) "IN-OUT SEL" else "FULL DECK",
                selected = stemState.useSelectionOnly,
                onClick = { onSetUseSelectionOnly(!stemState.useSelectionOnly) },
                accentColor = NeonCyan,
                modifier = Modifier.testTag("stem_scope_toggle")
            )
            if (stemState.isRunning) {
                Button(
                    onClick = onCancelSeparation,
                    colors = ButtonDefaults.buttonColors(containerColor = TacCoral),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("disband_cancel_button")
                ) {
                    Text("CANCEL (${stemState.jobStatusLabel})", color = ObsidianChassis)
                }
            } else {
                val btnLabel = when {
                    isMvsep -> "GET STEMS (MVSEP)"
                    stemState.selectedStems.isEmpty() -> "GET STEMS (ALL - CONFIRM)"
                    else -> "GET ${stemState.selectedStems.size} STEM(S)"
                }
                Button(
                    onClick = onRequestSeparation,
                    enabled = hasAudio || hasRemoteUrl,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (!isMvsep && stemState.selectedStems.isEmpty()) AmberHot else if (isMvsep) NeonCyan else MagentaFx
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("disband_separate_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ObsidianChassis, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(btnLabel, color = ObsidianChassis, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (stemState.isRunning) {
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = if (isMvsep) NeonCyan else MagentaFx,
                trackColor = ObsidianChassis
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stemState.errorMessage ?: stemState.statusMessage,
            style = MaterialTheme.typography.labelSmall,
            color = if (stemState.errorMessage != null) TacCoral else TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("disband_status_text")
        )

        val errPayload = stemState.errorPayloadDetail
        if (!errPayload.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = ObsidianChassis,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, TacCoral),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("disband_error_payload_panel")
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ERROR PAYLOAD & HEADERS (FULL)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TacCoral,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HardwareChipToggle(
                                label = "COPY",
                                selected = false,
                                onClick = { copyDiagnosticsText(errPayload, "Copied full error payload & headers") },
                                accentColor = NeonCyan,
                                modifier = Modifier.testTag("disband_error_copy_button")
                            )
                            HardwareChipToggle(
                                label = "EXPAND",
                                selected = false,
                                onClick = { showFullErrorDialog = true },
                                accentColor = TacCoral,
                                modifier = Modifier.testTag("disband_error_expand_button")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val vScroll = rememberScrollState()
                    val hScroll = rememberScrollState()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 300.dp)
                            .verticalScroll(vScroll)
                            .horizontalScroll(hScroll)
                    ) {
                        SelectionContainer {
                            Text(
                                text = errPayload,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                ),
                                color = TextPrimary,
                                modifier = Modifier.testTag("disband_error_payload_text")
                            )
                        }
                    }
                }
            }
        }

        // Fixed-height Live Stem Separation Debug Trace Panel
        if (stemState.debugLog.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = ObsidianChassis,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stem_debug_log_panel")
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LIVE DEBUG TRACE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = NeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HardwareChipToggle(
                                label = "COPY LOG",
                                selected = false,
                                onClick = { copyDiagnosticsText(stemState.debugLog, "Copied live stem debug log") },
                                accentColor = NeonCyan,
                                modifier = Modifier.testTag("stem_debug_copy_button")
                            )
                            HardwareChipToggle(
                                label = "CLEAR",
                                selected = false,
                                onClick = onClearDebugLog,
                                accentColor = TacCoral,
                                modifier = Modifier.testTag("stem_debug_clear_button")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val dbgVScroll = rememberScrollState()
                    val dbgHScroll = rememberScrollState()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .verticalScroll(dbgVScroll)
                            .horizontalScroll(dbgHScroll)
                    ) {
                        SelectionContainer {
                            Text(
                                text = stemState.debugLog,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.5.sp,
                                    lineHeight = 14.sp
                                ),
                                color = TextPrimary,
                                modifier = Modifier.testTag("stem_debug_log_text")
                            )
                        }
                    }
                }
            }
        }

        if (showFullErrorDialog && !errPayload.isNullOrBlank()) {
            AlertDialog(
                onDismissRequest = { showFullErrorDialog = false },
                containerColor = GunmetalDeck,
                modifier = Modifier.testTag("disband_error_dialog"),
                title = {
                    Text(
                        text = "FULL ERROR PAYLOAD & HEADERS",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TacCoral
                    )
                },
                text = {
                    val vScroll = rememberScrollState()
                    val hScroll = rememberScrollState()
                    Surface(
                        color = ObsidianChassis,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, HairlineDivider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 220.dp, max = 440.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(10.dp)
                                .verticalScroll(vScroll)
                                .horizontalScroll(hScroll)
                        ) {
                            SelectionContainer {
                                Text(
                                    text = errPayload,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp
                                    ),
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { copyDiagnosticsText(errPayload, "Copied full error payload & headers") },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("COPY ALL", color = ObsidianChassis)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showFullErrorDialog = false },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("CLOSE", color = TextSecondary)
                    }
                }
            )
        }

        // Separated Stem Outputs
        if (stemState.separatedStems.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "SEPARATED STEMS (${stemState.separatedStems.size})",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldSignal,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HardwareChipToggle(
                        label = "ALL -> LOOPS",
                        selected = false,
                        onClick = onSendAllStemsToLooper,
                        accentColor = NeonCyan,
                        modifier = Modifier.testTag("stems_all_to_looper_button")
                    )
                    HardwareChipToggle(
                        label = "ALL -> TRACKS",
                        selected = false,
                        onClick = onSendAllStemsToTimeline,
                        accentColor = EmeraldSignal,
                        modifier = Modifier.testTag("stems_all_to_tracks_button")
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                stemState.separatedStems.forEachIndexed { idx, stem ->
                    SeparatedStemRow(
                        stem = stem,
                        suggestedSlot = idx % 4,
                        onLoadToDeck = { onLoadStemToDeck(stem.stemId) },
                        onSendToLooper = { onSendStemToLooper(stem.stemId, idx % 4) },
                        onSendToTrack = { onAddStemToTimeline(stem.stemId, idx % 4) },
                        onSaveWav = { onExportStemWav(stem.stemId) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SeparatedStemRow(
    stem: SeparatedStemTrack,
    suggestedSlot: Int,
    onLoadToDeck: () -> Unit,
    onSendToLooper: () -> Unit,
    onSendToTrack: () -> Unit,
    onSaveWav: () -> Unit
) {
    Surface(
        color = ObsidianChassis,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, HairlineDivider),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("separated_stem_row_${stem.stemId}")
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stem.label.uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = NeonCyan,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                )
                Text(
                    text = "${"%.2f".format(stem.buffer.durationSeconds)}s • ${stem.sizeBytes / 1024}KB",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    softWrap = false
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HardwareChipToggle(
                    label = "-> DECK",
                    selected = false,
                    onClick = onLoadToDeck,
                    accentColor = NeonCyan,
                    modifier = Modifier.testTag("stem_to_deck_${stem.stemId}")
                )
                HardwareChipToggle(
                    label = "-> LOOP ${'A' + suggestedSlot}",
                    selected = false,
                    onClick = onSendToLooper,
                    accentColor = EmeraldSignal,
                    modifier = Modifier.testTag("stem_to_loop_${stem.stemId}")
                )
                HardwareChipToggle(
                    label = "-> TRK ${suggestedSlot + 1}",
                    selected = false,
                    onClick = onSendToTrack,
                    accentColor = MagentaFx,
                    modifier = Modifier.testTag("stem_to_track_${stem.stemId}")
                )
                HardwareChipToggle(
                    label = "-> .WAV",
                    selected = false,
                    onClick = onSaveWav,
                    accentColor = AmberHot,
                    modifier = Modifier.testTag("stem_save_wav_${stem.stemId}")
                )
            }
        }
    }
}
