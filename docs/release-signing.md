# Android Release 签名与 GitHub Secrets 配置指引

本指南旨在帮助你从零开始完成 Android 应用的 Release 签名与 CI 配置，最终在 GitHub Actions 中产出可下载的 APK/AAB。

如果你只想快速拿到可安装包（不需要签名），可以先参考 README 的“快速开始（Debug 工作流）”。若需要发布带签名的 Release 包，请完整阅读本页。

---

## 目录
- 前置条件
- 生成签名文件（keystore）
- 将 keystore 转为 Base64（macOS/Linux/Windows）
- 配置 GitHub Secrets
- 在 Gradle 中读取环境变量的签名配置示例（Groovy/Kotlin DSL）
- CI 工作流中的使用方法（解码 keystore、构建与上传产物）
- 如何触发与下载 CI 产物（Debug 与 Release）
- 常见问题

---

## 前置条件
- 已安装 JDK（建议 8+）
- 可以使用 `keytool`（JDK 自带），或通过 Android Studio 安装的 JDK
- GitHub 仓库已开启 Actions（首次进入 Actions 页可能需要“Enable workflows”）

## 生成签名文件（keystore）
使用 `keytool` 生成 keystore（JKS 或 PKCS12 均可）。示例：

```bash
# 方式一：JKS（常见）
keytool -genkeypair -v \
  -keystore cleanphoto-release.keystore \
  -alias cleanphoto \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storetype JKS

# 方式二：PKCS12（AGP 7+ 也常用）
keytool -genkeypair -v \
  -keystore cleanphoto-release.keystore \
  -alias cleanphoto \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storetype PKCS12
```

注意事项：
- 记住 keystore 的“存储口令（storePassword）”“别名（alias）”“密钥口令（keyPassword）”。
- 建议妥善备份 keystore；丢失将无法更新已发布的应用。
- 可用以下命令查看证书信息和指纹：

```bash
keytool -list -v -keystore cleanphoto-release.keystore -alias cleanphoto
```

## 将 keystore 转为 Base64
将二进制 keystore 转为单行 Base64，便于存入 GitHub Secrets。

- macOS（BSD base64，默认单行）：
```bash
base64 cleanphoto-release.keystore > cleanphoto-release.keystore.b64
# 或输出到终端，方便直接复制到 Secrets：
base64 cleanphoto-release.keystore
```

- Linux（GNU base64，需禁用换行）：
```bash
base64 -w 0 cleanphoto-release.keystore > cleanphoto-release.keystore.b64
# 或输出到终端：
base64 -w 0 cleanphoto-release.keystore
```

- Windows PowerShell：
```powershell
# 输出到文件
[Convert]::ToBase64String([IO.File]::ReadAllBytes("cleanphoto-release.keystore")) | \
  Out-File -NoNewline -Encoding ASCII cleanphoto-release.keystore.b64

# 或输出到终端（便于复制）：
[Convert]::ToBase64String([IO.File]::ReadAllBytes("cleanphoto-release.keystore"))
```

复制生成的 Base64 字符串，用于配置 GitHub Secrets。

## 配置 GitHub Secrets
进入 GitHub 仓库：Settings → Secrets and variables → Actions → New repository secret，新增以下条目：

- RELEASE_STORE_FILE_B64：keystore 的 Base64 内容（单行）。
- RELEASE_STORE_PASSWORD：keystore 的存储口令（storePassword）。
- RELEASE_KEY_ALIAS：密钥别名（alias）。
- RELEASE_KEY_PASSWORD：密钥口令（keyPassword）。

可选（如果你想在 CI 里自定义 keystore 解码路径）：
- RELEASE_STORE_FILE：CI 中解码后写入的 keystore 文件路径（例如 `${{ github.workspace }}/release.keystore`）。

## 在 Gradle 中读取环境变量的签名配置示例
你可以在 `app/build.gradle`（Groovy）或 `app/build.gradle.kts`（Kotlin DSL）中从环境变量读取签名信息：

Groovy（build.gradle）：
```groovy
android {
    signingConfigs {
        release {
            def keystorePath = System.getenv("RELEASE_STORE_FILE") ?: new File(rootDir, "release.keystore").absolutePath
            storeFile file(keystorePath)
            storePassword System.getenv("RELEASE_STORE_PASSWORD")
            keyAlias System.getenv("RELEASE_KEY_ALIAS")
            keyPassword System.getenv("RELEASE_KEY_PASSWORD")
        }
    }
    buildTypes {
        release {
            signingConfig signingConfigs.release
            minifyEnabled true
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
        }
        debug {
            // debug 默认使用 Android Debug keystore，无需配置
        }
    }
}
```

Kotlin DSL（build.gradle.kts）：
```kotlin
android {
    signingConfigs {
        create("release") {
            val keystorePath = System.getenv("RELEASE_STORE_FILE") ?: File(rootDir, "release.keystore").absolutePath
            storeFile = file(keystorePath)
            storePassword = System.getenv("RELEASE_STORE_PASSWORD")
            keyAlias = System.getenv("RELEASE_KEY_ALIAS")
            keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
        }
    }
    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        getByName("debug") {
            // debug 默认使用 Android Debug keystore，无需配置
        }
    }
}
```

说明：
- 上述示例假设 CI 会把 Base64 的 keystore 解码到 `RELEASE_STORE_FILE` 指定的位置（默认为项目根目录下 `release.keystore`）。
- 如果你在本地验证，可以手动把 keystore 放到项目根目录并设置环境变量：
  ```bash
  export RELEASE_STORE_FILE=./release.keystore
  export RELEASE_STORE_PASSWORD=你的Store密码
  export RELEASE_KEY_ALIAS=你的别名
  export RELEASE_KEY_PASSWORD=你的Key密码
  ./gradlew assembleRelease
  ```

## CI 工作流中的使用方法
以下为常见的 GitHub Actions 片段，展示如何解码 keystore 并构建产物。按需合并到你的工作流中。

Debug（示例）
```yaml
name: Android CI (Debug)
on:
  workflow_dispatch:
  push:
    branches: [ main ]

jobs:
  build-debug:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: 17
      - name: Grant Gradle permission
        run: chmod +x ./gradlew
      - name: Build Debug APK
        run: ./gradlew :app:assembleDebug
      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: app-debug.apk
          path: app/build/outputs/apk/debug/*.apk
```

Release（示例）
```yaml
name: Android Release
on:
  workflow_dispatch:
  push:
    tags:
      - 'v*'

jobs:
  build-release:
    runs-on: ubuntu-latest
    env:
      RELEASE_STORE_FILE_B64: ${{ secrets.RELEASE_STORE_FILE_B64 }}
      RELEASE_STORE_PASSWORD: ${{ secrets.RELEASE_STORE_PASSWORD }}
      RELEASE_KEY_ALIAS: ${{ secrets.RELEASE_KEY_ALIAS }}
      RELEASE_KEY_PASSWORD: ${{ secrets.RELEASE_KEY_PASSWORD }}
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: 17
      - name: Decode keystore
        run: |
          echo "$RELEASE_STORE_FILE_B64" | base64 --decode > ./release.keystore
          echo "RELEASE_STORE_FILE=$PWD/release.keystore" >> $GITHUB_ENV
      - name: Grant Gradle permission
        run: chmod +x ./gradlew
      - name: Build Release APK/AAB
        run: |
          ./gradlew :app:assembleRelease :app:bundleRelease
      - name: Upload artifacts
        uses: actions/upload-artifact@v4
        with:
          name: release-artifacts
          path: |
            app/build/outputs/apk/release/*.apk
            app/build/outputs/bundle/release/*.aab
      # 如需自动创建 GitHub Release 并上传，可使用 softprops/action-gh-release 等 Action
```

> 注意：上面的 YAML 仅为示例，实际项目路径（模块名、输出目录）请按你的项目结构调整。

## 如何触发与下载 CI 产物
- Debug 工作流：
  1) 打开仓库的 Actions → 选择 Debug 工作流（上例为“Android CI (Debug)”）。
  2) 点击“Run workflow”或推送到 main 分支。
  3) 运行完成后，在该 workflow run 页面底部的 Artifacts 区域下载 APK。

- Release 工作流：
  1) 按本文档配置好 keystore 与 Secrets。
  2) 推送一个符合规则的 tag（例如 `v1.0.0`）。
     ```bash
     git tag v1.0.0
     git push origin v1.0.0
     ```
  3) 工作流会解码 keystore 并构建 `app-release.apk` 与 `app-release.aab`，从 Actions 的 Artifacts 下载，或在后续 Release 步骤自动上传到 GitHub Release。

## 常见问题
- gradlew 权限：CI 报 `Permission denied`，请在构建前执行 `chmod +x ./gradlew`。
- Secrets 缺失/错误：
  - `Keystore was tampered with, or password incorrect` → 检查 storePassword/keyPassword 是否正确。
  - `Failed to read key ... from store` 或 `No such file or directory` → 检查 keystore 是否已正确解码到指定路径，`RELEASE_STORE_FILE` 是否设置。
- 输出路径：默认输出路径如下（按模块名调整）：
  - Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
  - Release APK: `app/build/outputs/apk/release/app-release.apk`
  - Release AAB: `app/build/outputs/bundle/release/app-release.aab`
- 首次使用 Actions：如果 Actions 页面显示“Workflows aren’t being run on this fork”，请点击启用或从主仓库执行。

---

到这里，你应该可以完成从零到获取 APK/AAB 的全流程。如果遇到问题，欢迎查看 README 中的“常见错误排查”或回到本文档逐项自检。
