# CleanPhoto

M7: 批量删除流程（API 30+ 使用 MediaStore.createDeleteRequest）

本仓库增加了 DeleteRequestManager，统一封装了通过 MediaStore 批量删除媒体并处理系统确认弹窗的流程。

使用方法（示例）：

1) 在 Activity 中注册 launcher 并准备 Manager：

```
val manager = DeleteRequestManager(this, object : DeleteRequestManager.Callbacks {
    override fun onNotSupported(requested: List<Uri>) { /* 走旧流程 */ }
    override fun onDeleteSuccess(deleted: List<Uri>) { /* 刷新数据源与计数 */ }
    override fun onDeletePartial(deleted: List<Uri>, failed: List<Uri>) { /* 刷新数据源，并将 failed 留作可重试 */ }
    override fun onDeleteCancelled(cancelled: List<Uri>) { /* 不做改变 */ }
    override fun onError(error: Throwable) { /* 展示错误 */ }
})

val existsChecker = DefaultExistsChecker(this)
val launcher = createDeleteRequestLauncher(manager, existsChecker)
```

2) 发起系统删除确认：

```
manager.launchDeleteRequest(deleteQueue, launcher)
```

3) 回调由 DeleteRequestManager 统一处理：
- 成功：回调 onDeleteSuccess（全部成功）或 onDeletePartial（部分失败），调用方刷新数据源与计数
- 取消：回调 onDeleteCancelled，不改变数据

说明：
- 仅在 API 30+（Android 11）才会使用 MediaStore.createDeleteRequest 发起系统级删除确认。
- 删除后通过再次查询判断哪些 Uri 已不存在，从而区分成功与失败项。
