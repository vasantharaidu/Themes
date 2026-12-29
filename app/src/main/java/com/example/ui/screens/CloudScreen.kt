package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
    onLoadTheme: (ThemeConfig) -> Unit,
    onDeleteTheme: (ThemeConfig) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isSigningIn by remember { mutableStateOf(false) }

    val fb = uiState.firebaseInfo
    val user = uiState.authUser

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Firebase Account & Connection Status Card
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
                                    fb?.isConfigured == true -> "Project: ${fb.projectId} · Sign in to sync"
                                    else -> "Awaiting google-services.json for project ${fb?.expectedProjectNumber ?: "700727133987"}"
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
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = "Finish Enabling Google Sign-In",
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        Text(
                                            text = "1. Open Firebase Console → Authentication → Sign-in method → Enable Google.\n2. Under Project Settings → Your apps → add both SHA-1 and SHA-256 below.\n3. Re-download google-services.json and upload it here.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        CopyInfoRow(
                                            label = "SHA-1",
                                            value = fb.debugSha1,
                                            onCopy = {
                                                clipboard.setText(AnnotatedString(fb.debugSha1))
                                                onShowMessage("Copied SHA-1 fingerprint")
                                            },
                                        )
                                        CopyInfoRow(
                                            label = "SHA-256",
                                            value = fb.debugSha256,
                                            onCopy = {
                                                clipboard.setText(AnnotatedString(fb.debugSha256))
                                                onShowMessage("Copied SHA-256 fingerprint")
                                            },
                                        )
                                    }
                                }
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
                    } else if (fb != null) {
                        // Clean External Firebase Setup Instructions for Project 700727133987
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Link Your Own Firebase Project (${fb.expectedProjectNumber})",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "1. Add an Android app in Firebase Console using the package name & SHA fingerprints below.\n2. Enable Authentication (Google) and Cloud Firestore.\n3. Upload google-services.json into app/ and rebuild.\n4. Deploy the generated firestore.rules file.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                CopyInfoRow(
                                    label = "Package name",
                                    value = fb.packageName,
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(fb.packageName))
                                        onShowMessage("Copied package name")
                                    },
                                )
                                CopyInfoRow(
                                    label = "SHA-1",
                                    value = fb.debugSha1,
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(fb.debugSha1))
                                        onShowMessage("Copied SHA-1 fingerprint")
                                    },
                                )
                                CopyInfoRow(
                                    label = "SHA-256",
                                    value = fb.debugSha256,
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(fb.debugSha256))
                                        onShowMessage("Copied SHA-256 fingerprint")
                                    },
                                )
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
                            "Immediately regenerate your theme whenever you select a wallpaper photo",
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

        // Saved Themes Vault
        item {
            SectionHeader(
                title = "Saved Themes Vault (${uiState.allSavedThemes.size})",
                subtitle = if (user != null) "Live Firestore sync + offline cache" else "Stored locally on device",
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
            )
        }

        if (uiState.allSavedThemes.isEmpty()) {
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
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkBorder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp),
                        )
                        Text("No saved themes yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Craft a look in Studio and tap Save Theme to keep it in your vault.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(uiState.allSavedThemes, key = { it.id }) { saved ->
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(parseHexColor(saved.seedHex)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = saved.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = font.displayFamily),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${saved.seedHex} · ${saved.harmonyMode.label} · ${saved.iconPackStyle.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
