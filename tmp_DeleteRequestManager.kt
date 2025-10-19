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
 * M7: 批量删除流程管理器（API 30+ 使用 MediaStore.createDeleteRequest）。
 *
 * 负责：
 * - 接收 deleteQueue（要删除的媒体 Uri 列表）
 * - 构建 PendingIntent（MediaStore.createDeleteRequest）并发起系统删除确认弹窗
 * - 处理系统回调（成功/部分失败/取消）
 * - 成功后通知刷新数据源与计数；失败项作为可重试项返回
 */
class DeleteRequestManager(
    private val context: Context,
    private val callbacks: Callbacks
) {

    /** 最近一次发起删除请求时的候选项 */
    private var lastRequestedUris: List<Uri> = emptyList()

    /**
     * 发起系统删除确认弹窗（仅 API 30+ 有效）。
     * - 使用 ActivityResultLauncher<IntentSenderRequest>，以便在 Activity/Fragment 中统一处理回调。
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
     * 处理系统弹窗回调结果。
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

        /**
         * 删除全部成功：
         * - 调用方应刷新数据源（例如重新 query 或 invalidate PagingSource）
         * - 同时更新删除计数等统计
         */
        fun onDeleteSuccess(deleted: List<Uri>)

        /**
         * 删除部分成功：
         * - 调用方应刷新数据源
         * - 将 failed 作为可重试项保留在 deleteQueue 中
         */
        fun onDeletePartial(deleted: List<Uri>, failed: List<Uri>)

        /** 用户取消：不改变数据与计数 */
        fun onDeleteCancelled(cancelled: List<Uri>)

        /** 其它错误（如 PendingIntent 构建失败/未知 resultCode） */
        fun onError(error: Throwable)
    }
}
