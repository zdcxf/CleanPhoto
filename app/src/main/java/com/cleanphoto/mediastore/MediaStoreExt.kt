package com.cleanphoto.mediastore

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.provider.BaseColumns

/** 判断给定的内容 Uri 是否仍存在（返回至少一行） */
fun ContentResolver.itemExists(uri: Uri): Boolean {
    return try {
        query(uri, arrayOf(BaseColumns._ID), null, null, null).use { c: Cursor? ->
            c != null && c.moveToFirst()
        }
    } catch (t: Throwable) {
        // 若查询抛异常，视为不存在（可能已删除或无权限）
        false
    }
}
