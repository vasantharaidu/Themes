package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Input
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.FirebaseAuthHelper
import com.example.model.ThemeConfig
import com.example.ui.components.SectionHeader
import com.example.ui.theme.FontPairingId
import com.example.ui.theme.parseHexColor
import com.example.viewmodel.StudioUiState

@Composable
fun CloudScreen(
    uiState: StudioUiState,
    onRefreshFirebase: () -> Unit,
    onAuthSuccess: () -> Unit,
    onSignedOut: () -> Unit,
    onSyncNow: () -> Unit,
    onToggleAutoExtract: (Boolean) -> Unit,
    onSelectFolder: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onImportThemePack: (String) -> Unit,
    onLoadTheme: (ThemeConfig) -> Unit,
    onApplyUserTheme: (ThemeConfig) -> Unit,
    onDeleteTheme: (ThemeConfig) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isSigningIn by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showPastePackDialog by remember { mutableStateOf(false) }

    val packFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Could not read selected file.")
                }.fold(
                    onSuccess = { jsonText -> onImportThemePack(jsonText) },
                    onFailure = { err -> onShowMessage(err.localizedMessage ?: "Failed to open theme pack") },
                )
            }
        },
    )

    val fb = uiState.firebaseInfo
    val user = uiState.authUser
    val folderFilter = uiState.selectedFolderFilter
    val displayedThemes = remember(uiState.allSavedThemes, folderFilter) {
        if (folderFilter == "All") {
            uiState.allSavedThemes
        } else {
            uiState.allSavedThemes.filter { it.folder.equals(folderFilter, ignoreCase = true) }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // External Theme Pack Loader Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SectionHeader(
                        title = "Load External Theme Packs",
                        subtitle = "Import .json theme pack files or paste shared pack tokens to load palettes, fonts, Liquid Glass & FX immediately",
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                packFilePicker.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("import_pack_file_button"),
                        ) {
                            Icon(Icons.Filled.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Load .json File")
                        }
                        OutlinedButton(
                            onClick = { showPastePackDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("paste_pack_json_button"),
                        ) {
                            Icon(Icons.Filled.Input, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Paste JSON")
                        }
                    }

                    if (uiState.loadedExternalPacks.isNotEmpty()) {
                        Text(
                            text = "Imported Packs (${uiState.loadedExternalPacks.size})",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(uiState.loadedExternalPacks, key = { it.packId }) { pack ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onLoadTheme(pack.themes.first()) },
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        Text(pack.packName, style = MaterialTheme.typography.labelLarge)
                                        Text(
                                            text = "${pack.themes.size} theme(s) · ${pack.author}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Folder Browser + Vault Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SectionHeader(
                    title = "Theme Folders (${displayedThemes.size})",
                    subtitle = if (user != null) "Synced to Firebase · Organized by folder" else "Browse & organize themes locally",
                    trailing = {
                        OutlinedButton(
                            onClick = { showCreateFolderDialog = true },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("create_folder_button"),
                        ) {
                            Icon(Icons.Filled.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Folder")
                        }
                    },
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("All") + uiState.customFolders) { folder ->
                        FilterChip(
                            selected = folderFilter.equals(folder, ignoreCase = true),
                            onClick = { onSelectFolder(folder) },
                            leadingIcon = if (folder != "All") {
                                { Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(15.dp)) }
                            } else null,
                            label = { Text(folder, maxLines = 1) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("folder_filter_${folder.lowercase().replace(" ", "_")}"),
                        )
                    }
                }
            }
        }

        if (displayedThemes.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkBorder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            text = if (folderFilter == "All") "No saved themes yet" else "No themes in $folderFilter",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Tap Save to Folder in Studio or load an external .json theme pack above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(displayedThemes, key = { it.id }) { saved ->
                val font = FontPairingId.fromId(saved.fontPairingId)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onLoadTheme(saved) }
                        .testTag("saved_theme_${saved.id}"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(parseHexColor(saved.seedHex)),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = saved.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = font.displayFamily),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                    ) {
                                        Text(
                                            text = saved.folder,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "${saved.seedHex} · ${saved.iconPackStyle.label} · ${saved.wallpaperEffect.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { onDeleteTheme(saved) }) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete_theme),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { onApplyUserTheme(saved) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("apply_user_theme_${saved.id}"),
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Apply Full Theme", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onLoadTheme(saved) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("edit_user_theme_${saved.id}"),
                            ) {
                                Text("Edit", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Firebase Account & Cloud Sync Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(
                    1.dp,
                    if (fb?.isConfigured == true) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (fb?.isConfigured == true) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (fb?.isConfigured == true) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = if (fb?.isConfigured == true) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    user != null -> user.displayName
                                    fb?.isConfigured == true -> "Firebase Connected"
                                    else -> "External Firebase Ready"
                                },
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = when {
                                    user != null -> user.email.ifBlank { "Signed in · ${fb?.projectId.orEmpty()}" }
                                    fb?.isConfigured == true -> "Project: ${fb.projectId} · Photos never leave device"
                                    else -> "Project ${fb?.expectedProjectNumber ?: "700727133987"}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = onRefreshFirebase) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh Firebase status")
                        }
                    }

                    if (!uiState.cloudError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = uiState.cloudError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    if (fb?.isConfigured == true) {
                        if (user == null) {
                            Button(
                                onClick = {
                                    isSigningIn = true
                                    FirebaseAuthHelper.onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onAuthSuccess = {
                                            isSigningIn = false
                                            onAuthSuccess()
                                        },
                                        onAuthError = { msg ->
                                            isSigningIn = false
                                            onShowMessage(msg)
                                        },
                                        onAuthCancelled = { isSigningIn = false },
                                    )
                                },
                                enabled = !isSigningIn && fb.hasWebClientId,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("google_sign_in_button"),
                            ) {
                                if (isSigningIn) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Text(
                                        if (fb.hasWebClientId) stringResource(R.string.action_sign_in_google)
                                        else "Enable Google Sign-In in Firebase Console"
                                    )
                                }
                            }
                            if (!fb.hasWebClientId) {
                                CopyInfoRow(
                                    label = "SHA-1",
                                    value = fb.debugSha1,
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(fb.debugSha1))
                                        onShowMessage("Copied SHA-1 fingerprint")
                                    },
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = onSyncNow,
                                    enabled = !uiState.isSyncingCloud,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("sync_now_button"),
                                ) {
                                    if (uiState.isSyncingCloud) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_sync_now))
                                }
                                OutlinedButton(
                                    onClick = {
                                        FirebaseAuthHelper.signOut(context, credentialManager, scope) {
                                            onSignedOut()
                                        }
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("sign_out_button"),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_sign_out))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sync Preferences
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Extract Colors on Photo Pick", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Generate theme colors locally whenever you add a photo",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = uiState.autoExtractOnPick,
                        onCheckedChange = onToggleAutoExtract,
                        modifier = Modifier.testTag("auto_extract_switch"),
                    )
                }
            }
        }
    }

    if (showCreateFolderDialog) {
        var folderInput by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showCreateFolderDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("New Theme Folder", style = MaterialTheme.typography.headlineSmall)
                    OutlinedTextField(
                        value = folderInput,
                        onValueChange = { folderInput = it.take(28) },
                        label = { Text("e.g. Cyberpunk, Racing, Sports") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = { showCreateFolderDialog = false }, modifier = Modifier.height(48.dp)) {
                            Text("Cancel")
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onCreateFolder(folderInput)
                                showCreateFolderDialog = false
                            },
                            enabled = folderInput.isNotBlank(),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("Create")
                        }
                    }
                }
            }
        }
    }

    if (showPastePackDialog) {
        var jsonInput by remember {
            mutableStateOf(
                """
                {
                  "packName": "Cyber Tokyo",
                  "author": "Community",
                  "themes": [
                    {
                      "name": "Shibuya Glass",
                      "folder": "Sci-Fi",
                      "seedHex": "#00E5FF",
                      "osDesignStyle": "REALME_LIQUID_GLASS",
                      "iconPackStyle": "LIQUID_GLASS",
                      "wallpaperEffect": "RAIN_GLASS",
                      "liquidGlassEnabled": true
                    }
                  ]
                }
                """.trimIndent()
            )
        }
        Dialog(onDismissRequest = { showPastePackDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Import Theme Pack JSON", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Paste any Vasanth JSON Theme Pack or edit this starter pack to load it immediately.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = jsonInput,
                        onValueChange = { jsonInput = it },
                        label = { Text("Theme Pack JSON") },
                        minLines = 5,
                        maxLines = 9,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("paste_pack_json_input"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = { showPastePackDialog = false }, modifier = Modifier.height(48.dp)) {
                            Text("Cancel")
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onImportThemePack(jsonInput)
                                showPastePackDialog = false
                            },
                            enabled = jsonInput.isNotBlank(),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("confirm_import_pack_button"),
                        ) {
                            Text("Load Pack")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CopyInfoRow(
    label: String,
    value: String,
    onCopy: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .clickable(onClick = onCopy)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Filled.ContentCopy,
            contentDescription = "Copy $label",
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
