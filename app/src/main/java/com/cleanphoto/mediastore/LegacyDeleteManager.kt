package com.cleanphoto.mediastore

import android.content.Context
import android.net.Uri
import android.os.Build

/**
 * 基于 ContentResolver.delete 的旧设备（API 26~29）批量删除实现。
 * - 删除前需由调用方展示自有确认对话框
 * - 删除完成后提供结果汇总；若存在失败项，调用方可据此触发重试
 */
class LegacyDeleteManager(
    private val context: Context,
    private val callbacks: Callbacks
) {
    /**
     * 展示确认（由调用方实现）并在用户确认后执行批量删除。
     * 对于 API 30+，将交由新流程（DeleteRequestManager）处理。
     *
     * @param deleteQueue 待删除的 Uri 列表
     * @param confirm 确认回调，返回 true 表示用户确认删除
     */
    fun confirmAndDelete(
        deleteQueue: List<Uri>,
        confirm: (count: Int) -> Boolean
    ) {
        if (deleteQueue.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            callbacks.onNotSupported(deleteQueue)
            return
        }
        val proceed = try {
            confirm(deleteQueue.size)
        } catch (t: Throwable) {
            callbacks.onError(t)
            return
        }
        if (!proceed) {
            callbacks.onDeleteCancelled(deleteQueue)
            return
        }
        performDelete(deleteQueue)
    }

    /**
     * 对上次失败的子集执行重试。
     */
    fun retryFailed(failed: List<Uri>) {
        if (failed.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            callbacks.onNotSupported(failed)
            return
        }
        performDelete(failed)
    }

    private fun performDelete(uris: List<Uri>) {
        val resolver = context.contentResolver
        val deleted = mutableListOf<Uri>()
        val failed = mutableListOf<Uri>()
        uris.forEach { uri ->
            val rows = try {
                resolver.delete(uri, null, null)
            } catch (t: Throwable) {
                -1
            }
            // rows>0 视为成功；否则再通过查询校验是否仍存在，避免误判
            val ok = rows > 0 || !resolver.itemExists(uri)
            if (ok) deleted += uri else failed += uri
        }
        if (failed.isEmpty()) {
            callbacks.onDeleteSuccess(deleted)
        } else if (deleted.isEmpty()) {
            callbacks.onDeletePartial(emptyList(), failed)
        } else {
            callbacks.onDeletePartial(deleted, failed)
        }
    }

    interface Callbacks {
        /** API >= 30：该管理器不处理 */
        fun onNotSupported(requested: List<Uri>)
        /** 删除全部成功（调用方应刷新数据源并更新统计） */
        fun onDeleteSuccess(deleted: List<Uri>)
        /** 删除部分成功：刷新数据源，并将 failed 作为可重试项保留在 deleteQueue 中 */
        fun onDeletePartial(deleted: List<Uri>, failed: List<Uri>)
        /** 用户取消：不改变数据与计数 */
        fun onDeleteCancelled(cancelled: List<Uri>)
        /** 其它错误（如确认过程/删除过程异常） */
        fun onError(error: Throwable)
    }
}
