package com.cleanphoto.mediastore

import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts

/**
 * 提供便捷的 launcher 注册方法，统一把回调交给 DeleteRequestManager 处理。
 */
fun ComponentActivity.createDeleteRequestLauncher(
    manager: DeleteRequestManager,
    existsChecker: DeleteRequestManager.ExistsChecker
): ActivityResultLauncher<IntentSenderRequest> {
    return registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        manager.handleActivityResult(result, existsChecker)
    }
}
