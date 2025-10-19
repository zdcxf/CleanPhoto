# CleanPhoto

本仓库已配置 Android 持续集成（GitHub Actions），自动构建 APK/AAB 并在 CI 中产出可下载的构建产物。

CI 工作流：.github/workflows/android-ci.yml

- 运行环境：JDK 17、Android SDK、Gradle 缓存
- 触发条件：
  - push 到 main 分支
  - Pull Request
  - 打 tag：形如 v*
  - 手动触发（workflow_dispatch）
- 构建任务：
  - ./gradlew assembleDebug assembleRelease bundleRelease
- 产物上传：
  - app/build/outputs/apk/**/*.apk
  - app/build/outputs/bundle/**/*.aab
  - app/build/outputs/mapping/release/mapping.txt


如何下载 CI 产物
- 打开 GitHub 仓库 → Actions → 选择一次工作流运行（Android CI）
- 在页面底部 Artifacts 区域下载 apk-outputs、bundle-outputs、mapping-release
- 对应 PR/分支/tag 的构建产物都会保存在该运行记录下


可选：配置签名（生成已签名的 Release APK/AAB）
不在仓库提交 keystore。通过 GitHub Secrets 注入签名信息：
- RELEASE_KEYSTORE_BASE64：将你的 release keystore 文件以 base64 方式编码后的字符串
- RELEASE_STORE_PASSWORD：keystore 的 storePassword
- RELEASE_KEY_ALIAS：keyAlias
- RELEASE_KEY_PASSWORD：keyPassword

工作流会在 Secrets 完整可用时自动解码 keystore，并通过环境变量提供给 Gradle。若项目的 Gradle 配置支持从环境变量读取签名信息，即可生成已签名的 release APK/AAB。

将 keystore 转为 base64（示例）
- macOS/Linux:
  - base64 -w0 my-release-key.jks > keystore.b64  或  base64 my-release-key.jks | pbcopy
- Windows (PowerShell):
  - [Convert]::ToBase64String([IO.File]::ReadAllBytes("my-release-key.jks")) > keystore.b64

在仓库 Settings → Secrets and variables → Actions 中新增上面四个 Secrets。

Gradle 签名配置示例（在 app 模块的 build.gradle 或 build.gradle.kts 中）
Groovy（build.gradle）：
```
android {
    signingConfigs {
        release {
            def storeFilePath = System.getenv("RELEASE_STORE_FILE")
            def storePassword = System.getenv("RELEASE_STORE_PASSWORD")
            def keyAlias      = System.getenv("RELEASE_KEY_ALIAS")
            def keyPassword   = System.getenv("RELEASE_KEY_PASSWORD")
            if (storeFilePath && new File(storeFilePath).exists()) {
                storeFile file(storeFilePath)
                storePassword storePassword
                keyAlias keyAlias
                keyPassword keyPassword
            }
        }
    }
    buildTypes {
        release {
            signingConfig signingConfigs.release
            // 根据需要开启混淆/压缩
            // minifyEnabled true
            // proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
        }
    }
}
```

Kotlin DSL（build.gradle.kts）：
```
android {
    signingConfigs {
        create("release") {
            val storeFilePath = System.getenv("RELEASE_STORE_FILE")
            val storePassword = System.getenv("RELEASE_STORE_PASSWORD")
            val keyAlias      = System.getenv("RELEASE_KEY_ALIAS")
            val keyPassword   = System.getenv("RELEASE_KEY_PASSWORD")
            if (!storeFilePath.isNullOrBlank() && File(storeFilePath).exists()) {
                storeFile = file(storeFilePath)
                this.storePassword = storePassword
                this.keyAlias = keyAlias
                this.keyPassword = keyPassword
            }
        }
    }
    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
            // isMinifyEnabled = true
            // proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}
```

注意事项
- 请勿将 keystore、密码或 keystore.b64 文件提交到仓库。已在 .gitignore 中忽略常见密钥文件。
- 如果遇到 gradlew 权限问题，可在本地执行：chmod +x gradlew
