package com.cleanphoto.mediastore

import android.app.Activity
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest

/**
 * 负责在 API 30+ 上发起 MediaStore 批量删除请求，并在回调中汇总结果。
 */
class DeleteRequestManager(
    private val context: Context,
    private val callbacks: Callbacks
) {
    private var lastRequestedUris: List<Uri> = emptyList()

    /**
     * 发起系统删除确认弹窗（API 30+）。
     * 对于更低版本，交由外部回调处理（例如 LegacyDeleteManager）。
     */
    fun launchDeleteRequest(
        deleteQueue: List<Uri>,
        launcher: ActivityResultLauncher<IntentSenderRequest>
    ) {
        if (deleteQueue.isEmpty()) return
        lastRequestedUris = deleteQueue.toList()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            callbacks.onNotSupported(deleteQueue)
            return
        }
        val request = buildDeleteIntentSenderRequest(context.contentResolver, deleteQueue)
            ?: run {
                callbacks.onError(IllegalStateException("Create delete request failed"))
                return
            }
        launcher.launch(request)
    }

    /**
     * 处理系统弹窗回调结果：
     * - 成功：对比数据源，区分 deleted/failed；回调 UI 刷新与计数更新
     * - 取消：不做任何数据变更
     */
    fun handleActivityResult(result: ActivityResult, existsChecker: ExistsChecker) {
        val requested = lastRequestedUris
        lastRequestedUris = emptyList()
        when (result.resultCode) {
            Activity.RESULT_OK -> {
                // 用户确认删除；系统已尝试删除这些 uri。
                val deleted = mutableListOf<Uri>()
                val failed = mutableListOf<Uri>()
                requested.forEach { uri ->
                    if (!existsChecker.exists(uri)) {
                        deleted += uri
                    } else {
                        failed += uri
                    }
                }
                if (failed.isEmpty()) {
                    callbacks.onDeleteSuccess(deleted)
                } else if (deleted.isEmpty()) {
                    // 全部失败（但用户已确认，可能是权限或其他原因）
                    callbacks.onDeletePartial(emptyList(), failed)
                } else {
                    callbacks.onDeletePartial(deleted, failed)
                }
            }
            Activity.RESULT_CANCELED -> {
                // 用户取消；不改变数据
                callbacks.onDeleteCancelled(requested)
            }
            else -> {
                // 其它情况视为失败
                callbacks.onError(IllegalStateException("Unexpected resultCode: ${result.resultCode}"))
            }
        }
    }

    /**
     * 构建 IntentSenderRequest（API 30+）。
     */
    private fun buildDeleteIntentSenderRequest(
        resolver: ContentResolver,
        uris: List<Uri>
    ): IntentSenderRequest? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val pi: PendingIntent = MediaStore.createDeleteRequest(resolver, uris)
        return IntentSenderRequest.Builder(pi.intentSender).build()
    }

    interface ExistsChecker {
        /** 返回该 Uri 对应的媒体项当前是否仍存在（删除成功后应返回 false） */
        fun exists(uri: Uri): Boolean
    }

    interface Callbacks {
        /** API < 30 场景交由其它逻辑处理（例如直接删除或走旧流程） */
        fun onNotSupported(requested: List<Uri>)
        /** 删除全部成功（调用方应刷新数据源并更新统计） */
        fun onDeleteSuccess(deleted: List<Uri>)
        /** 删除部分成功：刷新数据源，并将 failed 作为可重试项保留在 deleteQueue 中 */
        fun onDeletePartial(deleted: List<Uri>, failed: List<Uri>)
        /** 用户取消：不改变数据与计数 */
        fun onDeleteCancelled(cancelled: List<Uri>)
        /** 其它错误（如 PendingIntent 构建失败/未知 resultCode） */
        fun onError(error: Throwable)
    }
}
