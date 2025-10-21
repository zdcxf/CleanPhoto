# CleanPhoto

一个用于演示的 Android 项目（文档示例）。本仓库已补充签名与 CI 配置指引，帮助你从零到获取 APK/AAB。

- 签名与 Secrets 配置、Gradle 示例、CI 触发与下载产物等详见：docs/release-signing.md

## 快速开始：获取 Debug APK（无需签名）
1. 打开仓库的 GitHub Actions 页（首次需要点击 Enable workflows）。
2. 选择 Debug 工作流（示例名称：Android CI (Debug)），点击“Run workflow”。
3. 等待构建完成后，进入该次运行页面底部的 Artifacts 区域，下载 `app-debug.apk`。

如果你在本地构建 Debug 包：
```bash
chmod +x ./gradlew
./gradlew :app:assembleDebug
# 输出：app/build/outputs/apk/debug/app-debug.apk
```

## 发布流程：获取带签名的 Release APK/AAB
如果你需要上传应用市场或生成可分发的安装包，请先完成签名和 CI 配置。

1) 生成 keystore → 转 Base64 → 配置 GitHub Secrets（仓库 Settings → Secrets and variables → Actions）：
   - RELEASE_STORE_FILE_B64
   - RELEASE_STORE_PASSWORD
   - RELEASE_KEY_ALIAS
   - RELEASE_KEY_PASSWORD

2) 在 `app/build.gradle(.kts)` 按文档示例从环境变量读取签名配置（release 签名）。

3) 触发 Release 工作流：为仓库打 tag（如 `v1.0.0`）并推送。
```bash
git tag v1.0.0
git push origin v1.0.0
```

4) 工作流会自动构建并上传产物：
   - 在 Actions 的 Artifacts 下载 `app-release.apk` 和 `app-release.aab`；
   - 或在后续步骤自动创建 GitHub Release 并上传安装包（视你的工作流而定）。

完整细节与示例（包含 Gradle 配置与 CI 片段）请阅读：
- docs/release-signing.md

## 常见错误排查（Troubleshooting）
- gradlew 权限：CI 报 `Permission denied` → 在构建前执行 `chmod +x ./gradlew`。
- Secrets 缺失/错误：
  - `Keystore was tampered with, or password incorrect` → 检查 storePassword/keyPassword。
  - `Failed to read key ...` 或 keystore 路径不存在 → 确保在 CI 中正确解码 Base64 并设置 `RELEASE_STORE_FILE`。
- 输出路径：
  - Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
  - Release APK: `app/build/outputs/apk/release/app-release.apk`
  - Release AAB: `app/build/outputs/bundle/release/app-release.aab`
- Actions 未启用：Fork 仓库后需要在 Actions 页面点击“Enable workflows”。
- Tag 不触发：确认工作流的 `on.push.tags` 规则与 tag 命名一致（如 `v*`）。

## 相关文档
- 签名与 CI 配置指南：docs/release-signing.md
