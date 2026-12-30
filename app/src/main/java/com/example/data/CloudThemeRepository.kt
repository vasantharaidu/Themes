package com.example.data

import android.content.Context
import com.example.R
import com.example.model.SavedThemeDoc
import com.example.model.ThemeConfig
import com.example.model.UserPreferencesDoc
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Cloud Firestore repository for Vasanth Themes external Firebase project.
 * Scoped strictly to /users/{userId}/themes/{themeId} and /users/{userId}/preferences/settings.
 * User photos (customWallpaperUri) are intentionally NEVER stored in Firestore.
 */
class CloudThemeRepository(
    private val context: Context,
) {
    private fun getDbOrNull(): FirebaseFirestore? {
        if (!FirebaseConfigStatus.inspect(context).isConfigured) return null
        val dbId = runCatching { context.getString(R.string.firebase_firestore_db) }.getOrDefault("(default)")
        return runCatching { FirebaseFirestore.getInstance(dbId) }.getOrNull()
    }

    private fun requireUserId(): String {
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Sign in with Google before syncing themes to Firebase.")
        }
        return uid
    }

    fun observeThemes(uid: String): Flow<List<ThemeConfig>> = flow {
        val db = getDbOrNull() ?: return@flow
        if (uid.isBlank()) return@flow
        val path = "users/$uid/themes"
        emitAll(
            db.collection("users").document(uid).collection("themes")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedThemeDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).map { it.toThemeConfig() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && runCatching { Firebase.auth.currentUser?.uid }.getOrNull() == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePreferences(uid: String): Flow<UserPreferencesDoc?> = flow {
        val db = getDbOrNull() ?: return@flow
        if (uid.isBlank()) return@flow
        val path = "users/$uid/preferences/settings"
        emitAll(
            db.collection("users").document(uid)
                .collection("preferences").document("settings")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserPreferencesDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && runCatching { Firebase.auth.currentUser?.uid }.getOrNull() == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveTheme(theme: ThemeConfig): Result<String> {
        var docPath = "users/unauthenticated/themes"
        return try {
            val db = getDbOrNull() ?: error("Firebase is not configured yet.")
            val uid = requireUserId()
            val cleanName = theme.name.trim().take(60).ifBlank { "Custom Theme" }
            val cleanFolder = theme.folder.trim().take(32).ifBlank { "Nature" }
            val safeDocId = theme.id
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .take(100)
                .ifBlank { db.collection("users").document(uid).collection("themes").document().id }

            val docRef = db.collection("users").document(uid).collection("themes").document(safeDocId)
            docPath = docRef.path

            val existing = docRef.get().await()
            if (existing.exists()) {
                val updatePayload = mutableMapOf<String, Any?>(
                    "name" to cleanName,
                    "folder" to cleanFolder,
                    "seedHex" to theme.seedHex,
                    "secondaryHex" to theme.secondaryHex,
                    "tertiaryHex" to theme.tertiaryHex,
                    "harmonyMode" to theme.harmonyMode.name,
                    "darkModeOption" to theme.darkModeOption.name,
                    "amoledBlack" to theme.amoledBlack,
                    "contrastLevel" to theme.contrastLevel.toDouble().coerceIn(0.0, 1.0),
                    "fontPairingId" to theme.fontPairingId,
                    "fontScale" to theme.fontScale.toDouble().coerceIn(0.88, 1.15),
                    "iconPackStyle" to theme.iconPackStyle.name,
                    "iconShape" to theme.iconShape.name,
                    "osDesignStyle" to theme.osDesignStyle.name,
                    "liquidGlassEnabled" to theme.liquidGlassEnabled,
                    "wallpaperId" to theme.wallpaperId,
                    "proceduralStyle" to theme.proceduralStyle?.name,
                    "wallpaperEffect" to theme.wallpaperEffect.name,
                    "effectIntensity" to theme.effectIntensity.toDouble().coerceIn(0.0, 1.0),
                    "effectSpeed" to theme.effectSpeed.toDouble().coerceIn(0.1, 1.5),
                    "wallpaperDim" to theme.wallpaperDim.toDouble().coerceIn(0.0, 0.7),
                    "fingerprintAnimId" to theme.fingerprintAnimId.take(32),
                    "fingerprintSoundEnabled" to theme.fingerprintSoundEnabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "name" to cleanName,
                    "folder" to cleanFolder,
                    "seedHex" to theme.seedHex,
                    "secondaryHex" to theme.secondaryHex,
                    "tertiaryHex" to theme.tertiaryHex,
                    "harmonyMode" to theme.harmonyMode.name,
                    "darkModeOption" to theme.darkModeOption.name,
                    "amoledBlack" to theme.amoledBlack,
                    "contrastLevel" to theme.contrastLevel.toDouble().coerceIn(0.0, 1.0),
                    "fontPairingId" to theme.fontPairingId,
                    "fontScale" to theme.fontScale.toDouble().coerceIn(0.88, 1.15),
                    "iconPackStyle" to theme.iconPackStyle.name,
                    "iconShape" to theme.iconShape.name,
                    "osDesignStyle" to theme.osDesignStyle.name,
                    "liquidGlassEnabled" to theme.liquidGlassEnabled,
                    "wallpaperId" to theme.wallpaperId,
                    "proceduralStyle" to theme.proceduralStyle?.name,
                    "wallpaperEffect" to theme.wallpaperEffect.name,
                    "effectIntensity" to theme.effectIntensity.toDouble().coerceIn(0.0, 1.0),
                    "effectSpeed" to theme.effectSpeed.toDouble().coerceIn(0.1, 1.5),
                    "wallpaperDim" to theme.wallpaperDim.toDouble().coerceIn(0.0, 0.7),
                    "fingerprintAnimId" to theme.fingerprintAnimId.take(32),
                    "fingerprintSoundEnabled" to theme.fingerprintSoundEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            }
            Result.success(safeDocId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTheme(themeId: String): Result<Unit> {
        var docPath = "users/unauthenticated/themes/$themeId"
        return try {
            val db = getDbOrNull() ?: error("Firebase is not configured yet.")
            val uid = requireUserId()
            require(themeId.isNotBlank()) { "Theme ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("themes").document(themeId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePreferences(
        activeTheme: ThemeConfig,
        preferredDeviceBrand: String,
        autoExtractOnPick: Boolean,
    ): Result<Unit> {
        var docPath = "users/unauthenticated/preferences/settings"
        return try {
            val db = getDbOrNull() ?: error("Firebase is not configured yet.")
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("preferences").document("settings")
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "activeThemeId" to activeTheme.id.take(100).ifBlank { "custom" },
                "preferredDarkMode" to activeTheme.darkModeOption.name,
                "amoledEnabled" to activeTheme.amoledBlack,
                "preferredDeviceBrand" to preferredDeviceBrand.take(40).ifBlank { "realme" },
                "fontScale" to activeTheme.fontScale.toDouble().coerceIn(0.88, 1.15),
                "autoExtractOnPick" to autoExtractOnPick,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
