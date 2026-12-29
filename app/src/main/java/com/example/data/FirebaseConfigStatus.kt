package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.FirebaseApp

data class FirebaseEnvironmentInfo(
    val isConfigured: Boolean,
    val hasWebClientId: Boolean,
    val projectId: String?,
    val databaseId: String,
    val packageName: String,
    val expectedProjectNumber: String,
    val debugSha1: String,
    val debugSha256: String,
)

object FirebaseConfigStatus {
    const val DEBUG_SHA1 = "EB:8B:25:0B:17:7F:F3:BE:78:85:BC:FA:27:9C:AA:80:20:0D:AC:F8"
    const val DEBUG_SHA256 = "7D:88:C5:06:E7:C7:12:D1:3C:FD:7E:AF:94:E2:C6:A0:60:53:73:C5:2B:14:C1:01:EF:F0:9E:D5:F3:9B:DB:32"

    fun resolveWebClientId(context: Context): String? {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName,
        )
        if (resId == 0) return null
        return runCatching { context.getString(resId) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    fun inspect(context: Context): FirebaseEnvironmentInfo {
        val app = runCatching {
            FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(context)
        }.getOrNull()
        val webClientId = resolveWebClientId(context)
        val projectId = app?.options?.projectId?.takeIf {
            it.isNotBlank() && it != "remixed-project-id"
        }
        val databaseId = runCatching {
            context.getString(R.string.firebase_firestore_db)
        }.getOrDefault("(default)")

        return FirebaseEnvironmentInfo(
            isConfigured = app != null && !projectId.isNullOrBlank(),
            hasWebClientId = !webClientId.isNullOrBlank(),
            projectId = projectId,
            databaseId = databaseId,
            packageName = context.packageName,
            expectedProjectNumber = runCatching {
                context.getString(R.string.firebase_project_hint)
            }.getOrDefault("700727133987"),
            debugSha1 = DEBUG_SHA1,
            debugSha256 = DEBUG_SHA256,
        )
    }
}
