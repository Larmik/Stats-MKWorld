package fr.harmoniamk.statsmkworld.extension

import com.google.android.gms.tasks.Task
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Pont `Task` → coroutine (`kotlinx-coroutines-play-services` non déclaré). */
suspend fun <T> Task<T>.awaitResult(): Result<T> = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        continuation.resume(
            if (task.isSuccessful) Result.success(task.result)
            else Result.failure(task.exception ?: CancellationException())
        )
    }
}
