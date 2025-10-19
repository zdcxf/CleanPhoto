# CleanPhoto

M4: 图片加载与预取（Coil）

- 集成 Coil 进行图片显示与预加载：
  - 全屏预览使用 ImageRequest 配置内存/磁盘缓存，自动处理 EXIF 方向
  - 预加载前后一张，切换无明显卡顿
  - 占位与错误占位图，按视口尺寸解码（节流解码）

主要代码位置
- app/src/main/java/com/cleanphoto/coil/CleanCoil.kt
- app/src/main/java/com/cleanphoto/coil/ImagePrefetcher.kt
- app/src/main/java/com/cleanphoto/ui/FullscreenImagePager.kt

开发说明
- 组件基于 Jetpack Compose 与 Coil：
  - CleanCoil: 统一构建 ImageLoader 与 ImageRequest（开启内存/磁盘缓存，允许硬件位图，遵从缓存头）。
  - ImagePrefetcher: 在分页浏览时预取前后一张，并取消不需要的任务，降低解码与 IO 压力。
  - FullscreenImagePager: 全屏浏览器，按屏幕像素 size 进行解码，避免过度解码；提供占位/错误占位；beyondBoundsPageCount=1 保证邻页可复用。

快速使用（示例）
- FullscreenImagePager(images = imageUrls, startIndex = 0)

更多细节见 docs/coil_integration.md。
