package vn.edu.uet.learning.data

import android.content.Context
import com.google.gson.Gson
import java.time.Instant
import retrofit2.HttpException
import vn.edu.uet.learning.ui.path.PathEngine
import vn.edu.uet.learning.ui.path.PathPackage
import vn.edu.uet.learning.ui.path.PathState
import vn.edu.uet.learning.ui.path.PathStore

/** All operations run on the IO dispatcher, with one worker per signed-in account. */
internal class PathSync(private val context: Context, private val api: LearningApi, private val pkg: PathPackage) {
    private val gson = Gson()
    private val contentVersion = pkg.version.toString()

    suspend fun flushReset(profileId: String, scope: String): Boolean {
        val resetId = PathStore.readForSync(context, scope).second.resetId ?: return false
        api.resetProgress(profileId)
        update(scope, allowPendingReset = true) { state, metadata -> state to metadata.completeReset(resetId) }
        return true
    }

    suspend fun download(profileId: String, scope: String) {
        val (state, metadata) = PathStore.readForSync(context, scope)
        if (metadata.resetId != null) return
        val cleanBeforeDownload = if (metadata.dirty) null else state ?: PathStore.load(context, scope)
        val response = api.pathState(profileId)
        if (!response.isSuccessful) throw HttpException(response)
        val remote = response.body() ?: return
        reconcile(scope, remote, cleanBeforeDownload)
    }

    suspend fun uploadState(profileId: String, scope: String): Boolean {
        repeat(3) {
            val (state, metadata) = PathStore.readForSync(context, scope)
            if (state == null || !metadata.dirty || metadata.resetId != null) return false
            val prepared = state.copy(results = state.results.map { PathEngine.describeResult(pkg, it) })
            val remote = try {
                api.savePathState(profileId, PathStateInput(snapshotJson(prepared), contentVersion, metadata.serverVersion))
            } catch (error: HttpException) {
                if (error.code() != 409) throw error
                val body = error.response()?.errorBody()?.string() ?: throw error
                val conflict = gson.fromJson(body, PathStateConflict::class.java) ?: throw error
                reconcile(scope, conflict.current)
                return@repeat
            }
            // A new local save may arrive while the request is in flight. Acknowledge only the sent revision.
            update(scope) { latest, current ->
                val sameRevision = current.revision == metadata.revision
                (if (sameRevision) prepared else latest) to current.copy(
                    updatedAt = if (sameRevision) remote.updatedAt else current.updatedAt,
                    serverVersion = remote.version,
                    dirty = !sameRevision
                )
            }
            return true
        }
        return false
    }

    suspend fun uploadResults(profileId: String, scope: String): Boolean {
        val (state, metadata) = PathStore.readForSync(context, scope)
        if (metadata.results.isEmpty() || metadata.resetId != null) return false
        val results = state?.results.orEmpty().associateBy { it.clientId }
        for (batch in metadata.results.chunked(200)) {
            if (PathStore.readForSync(context, scope).second.resetId != null) return false
            val uploads = batch.map { payload ->
                results[payload.clientId]?.let { PathEngine.describeResult(pkg, it).upload() } ?: payload
            }
            api.postPathResults(profileId, uploads)
            val sent = batch.mapTo(hashSetOf()) { it.clientId }
            update(scope) { latest, current ->
                latest to current.copy(results = current.results.filterNot { it.clientId in sent })
            }
        }
        return true
    }

    private fun reconcile(scope: String, remote: PathStateSnapshot?, cleanBeforeDownload: PathState? = null) {
        if (remote == null) {
            update(scope) { state, local -> state to local.copy(serverVersion = null) }
            return
        }
        val decoded = PathStore.decode(remote.stateJson)
            ?.takeIf { remote.contentVersion == contentVersion }
        update(scope) { state, local ->
            val remoteTime = Instant.parse(remote.updatedAt)
            val localTime = local.updatedAt?.let(Instant::parse)
            val preferLocal = localTime != null && localTime > remoteTime
            when {
                decoded == null -> state to local.copy(serverVersion = remote.version)
                local.dirty && state != null && local.serverVersion != remote.version -> {
                    val sessionBaseline = cleanBeforeDownload?.takeIf { baseline ->
                        state.results != baseline.results || state.done.size > baseline.done.size ||
                            (state.activeReviewIds != null && state.activeReviewIds != baseline.activeReviewIds)
                    }
                    val merged = if (sessionBaseline == null) {
                        PathEngine.mergeState(state, decoded, preferLocal)
                    } else {
                        // Keep the late download available to the next session and retain new answers.
                        PathEngine.mergeSessionUpdate(
                            sessionBaseline, state, decoded, completed = state.done.size > sessionBaseline.done.size
                        )
                    }
                    merged to local.copy(serverVersion = remote.version)
                }
                local.dirty -> state to local
                state == null || (!preferLocal && (local.serverVersion == null || remote.version >= local.serverVersion) &&
                    (remote.version != local.serverVersion || localTime != remoteTime)) ->
                    decoded to local.copy(serverVersion = remote.version, updatedAt = remote.updatedAt)
                else -> state to local.copy(serverVersion = remote.version)
            }
        }
    }

    private fun update(
        scope: String,
        allowPendingReset: Boolean = false,
        transform: (PathState?, PathStore.SavedPath) -> Pair<PathState?, PathStore.SavedPath>
    ) {
        do {
            val (state, metadata) = PathStore.readForSync(context, scope)
            if (metadata.resetId != null && !allowPendingReset) return
            val (next, updated) = transform(state, metadata)
            if (state == next && metadata == updated) return
        } while (!PathStore.applySync(context, scope, metadata, next, updated))
    }

    private fun snapshotJson(state: PathState): String {
        // The full history stays on the device and syncs independently through path-results.
        var kept = state.results
        while (true) {
            val json = PathStore.encode(state.copy(results = kept))
            if (json.toByteArray(Charsets.UTF_8).size <= 256 * 1024 || kept.isEmpty()) return json
            kept = kept.drop((kept.size / 4).coerceAtLeast(1))
        }
    }
}
