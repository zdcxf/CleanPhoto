M13: 打包与发布准备说明

本文档说明首次上架发布前需要配置的内容与建议策略，便于在 Android 项目中落地实施。

1) 应用图标与启动图（Splash）

- Adaptive Icon：在 app/src/main/res/mipmap-*/ 下提供 ic_launcher 前景（foreground）与背景（background）资源，并在 mipmap-anydpi-v26/ic_launcher.xml 中引用。例如：

  <adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
      <background android:drawable="@color/ic_launcher_background"/>
      <foreground android:drawable="@drawable/ic_launcher_foreground"/>
  </adaptive-icon>

- 圆角图标：提供 ic_launcher_round 并在 AndroidManifest.xml 中声明。
- 启动图：建议使用 Android 12+ SplashScreen API（androidx.core:core-splashscreen）。
  - 主题：在 theme.xml 中配置 windowSplashScreenAnimatedIcon、windowSplashScreenBackground 等。
  - 兼容：对 < API 31，可使用主题背景或单 Activity 的预览主题方式实现一致效果。

2) 版本号 / 版本名策略

- 推荐：语义化版本名（versionName）与日期/流水号版本号（versionCode）。
  - versionName 示例：1.0.0、1.1.0、1.1.1
  - versionCode 示例：YYYYMMDD 或 10000 * major + 100 * minor + patch
- 在 app/build.gradle(.kts) 中声明：
  android {
      defaultConfig {
          versionCode = 20251019 // 示例：基于日期
          versionName = "1.0.0"
      }
  }
- 亦可将版本信息提取到 gradle.properties 或使用 Git tag 自动生成（CI 中处理）。

3) ProGuard / R8 混淆与资源收缩

- 在 release 构建类型中开启：
  android {
      buildTypes {
          release {
              minifyEnabled true
              shrinkResources true
              proguardFiles getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro"
          }
      }
  }
- proguard-rules.pro 基础建议（视使用的库调整）：
  # Kotlin/Coroutines
  -keep class kotlinx.coroutines.** { *; }
  -dontwarn kotlinx.coroutines.**

  # Jetpack Compose（如使用）
  -keep class androidx.compose.** { *; }
  -dontwarn androidx.compose.**

  # Coil（如使用）
  -keep class coil.** { *; }
  -dontwarn coil.**

  # Keep model classes used by serialization/reflection（按需）
  #-keep class your.package.model.** { *; }

4) 签名与 keystore 配置（留空敏感信息）

- 建议使用 keystore.properties 文件存放签名信息，并加入 .gitignore：
  storeFile=/absolute/path/to/keystore.jks
  storePassword=
  keyAlias=
  keyPassword=

- app/build.gradle(.kts) 示例：
  def keystorePropsFile = rootProject.file("keystore.properties")
  def keystoreProps = new Properties()
  if (keystorePropsFile.exists()) {
      keystoreProps.load(new FileInputStream(keystorePropsFile))
  }

  android {
      signingConfigs {
          release {
              if (keystoreProps["storeFile"]) {
                  storeFile file(keystoreProps["storeFile"])
                  storePassword keystoreProps["storePassword"]
                  keyAlias keystoreProps["keyAlias"]
                  keyPassword keystoreProps["keyPassword"]
              }
          }
      }
      buildTypes {
          release {
              signingConfig signingConfigs.release
          }
      }
  }

- 提交 keystore.properties.sample（留空），真实 keystore.properties 与 .jks 文件请勿入库。

5) 隐私声明

- 本应用仅在本地处理媒体数据，不上传、不收集个人信息。
- 在应用内“设置-隐私”中展示静态页面（例如加载 assets/privacy.html 或内置文本）。
- 本仓库已提供 PRIVACY.md，可用于应用商店提交时的隐私材料。

6) 生成 release APK / AAB

- Gradle 命令：
  ./gradlew assembleRelease   # 生成 APK
  ./gradlew bundleRelease     # 生成 AAB

- 确保：
  - release 构建开启混淆与资源收缩
  - 已正确配置签名（或使用 debug 签名进行本地验证）
  - 图标与启动图资源已就绪

说明

当前仓库未包含完整的 Android 工程目录结构与构建脚本，上述内容为落地指引与模板。请将本说明与样例整合到实际的 Android 项目（如 app/build.gradle、AndroidManifest.xml、res/ 等），然后按第 6 步使用 Gradle 生成 release 产物。
