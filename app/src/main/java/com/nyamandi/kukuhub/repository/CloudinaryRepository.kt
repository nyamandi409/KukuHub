
package com.nyamandi.kukuhub.repository

import android.content.Context
import android.net.Uri
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

class CloudinaryRepository(private val context: Context) {

    companion object {
        private var isInitialized = false

        fun init(context: Context) {
            if (!isInitialized) {
                val config = mapOf(
                    "cloud_name" to "ds0bd3ny3",
                    "api_key"    to "571398817551261",
                    "api_secret" to "-LyesJHQEYNXq0nFiqVf6cze_b4"
                )
                MediaManager.init(context, config)
                isInitialized = true
            }
        }
    }

    init {
        init(context)
    }

    suspend fun uploadImage(imageUri: Uri): Result<String> {
        return suspendCancellableCoroutine { continuation ->
            MediaManager.get()
                .upload(imageUri)
                .callback(object : UploadCallback {
                    override fun onStart(requestId: String) {}

                    override fun onProgress(requestId: String, bytes: Long, totalBytes: Long) {}

                    override fun onSuccess(requestId: String, resultData: Map<*, *>) {
                        val url = resultData["secure_url"] as? String
                        if (url != null) {
                            continuation.resume(Result.success(url))
                        } else {
                            continuation.resume(Result.failure(Exception("URL not found in response")))
                        }
                    }

                    override fun onError(requestId: String, error: ErrorInfo) {
                        continuation.resume(Result.failure(Exception(error.description)))
                    }

                    override fun onReschedule(requestId: String, error: ErrorInfo) {
                        continuation.resume(Result.failure(Exception("Upload rescheduled: ${error.description}")))
                    }
                })
                .dispatch(context)
        }
    }
}
