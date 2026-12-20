package com.smartlock.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow

/** Persists which apps are protected. Errors are contained so the UI never crashes on a bad DB. */
class AppLockRepository(private val dao: ProtectedAppDao) {

    val protectedApps: Flow<List<ProtectedAppEntity>> =
        dao.observeAll().catch { emit(emptyList()) }

    suspend fun protect(packageName: String, label: String) = runCatching {
        dao.upsert(ProtectedAppEntity(packageName, label, enabled = true, addedAtMillis = System.currentTimeMillis()))
    }

    suspend fun unprotect(packageName: String) = runCatching { dao.delete(packageName) }

    suspend fun setEnabled(packageName: String, enabled: Boolean) =
        runCatching { dao.setEnabled(packageName, enabled) }

    /** Packages that should currently be gated. Empty on any database error. */
    suspend fun enabledPackages(): Set<String> =
        runCatching { dao.getEnabled().map { it.packageName }.toSet() }.getOrDefault(emptySet())
}
