package com.cleanphoto.mediastore

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

/**
 * 自有删除确认对话框。
 * 调用方式：在需要删除前设置 visible=true，用户确认后回调 onConfirm 并关闭对话框。
 */
@Composable
fun ConfirmDeleteDialog(
    visible: Boolean,
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "删除确认") },
        text = { Text(text = "确定删除选中的 ${count} 项？此操作不可撤销。") },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("删除")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
