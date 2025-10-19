目标：集成 Coil 进行图片显示与预加载（全屏预览/前后预取/占位与错误占位/节流解码），在快速切换时内存占用稳定、无明显掉帧。

实现要点
- 自定义 ImageLoader（内存/磁盘缓存、EXIF 方向由 Coil 解码器自动处理）。
- 全屏预览使用 AsyncImage + ImageRequest，指定 size 为屏幕像素，避免过度解码（节流解码）。
- 基于当前索引预取前后一张，切换时命中内存/磁盘缓存，减少卡顿。
- 统一占位与错误占位（可用纯色占位，也可替换为资源）。

关键代码
- ImageLoader 构建：app/src/main/java/com/cleanphoto/coil/CleanCoil.kt
- 预取器：app/src/main/java/com/cleanphoto/coil/ImagePrefetcher.kt
- 全屏翻页：app/src/main/java/com/cleanphoto/ui/FullscreenImagePager.kt

使用示例（Compose）
- 在某个界面中调用：
  FullscreenImagePager(images = imageUrls, startIndex = 0)

细节说明
- ImageLoader
  - MemoryCache: 使用 25% 内存作为上限，并开启强引用，减少抖动回收导致的重新解码。
  - DiskCache: 使用 app 的 cacheDir 下的 image_cache 目录，限制为 2% 存储空间。
  - Components: 启用 SVG/GIF 解码器；Exif 方向由解码阶段自动应用。
  - respectCacheHeaders: 网络请求遵从响应缓存头，保证网络侧缓存友好。
- ImageRequest
  - memory/disk/network CachePolicy 全部 ENABLED，确保预取后能够被读取。
  - size 使用屏幕像素（Size(widthPx, heightPx)），避免解码超出显示需要的分辨率（节流解码）。
  - precision(Automatic) + scale(FIT)，既保真又避免不必要的放大。
  - allowHardware(true) 以减轻 Java 堆压力。
- 预取策略
  - 在当前索引变化时，仅预取前后一张，并取消不再需要的预取任务，防止无谓的解码与 IO。
  - HorizontalPager 的 beyondBoundsPageCount = 1，复用附近页面，减少重建成本。

可替换项
- 占位图/错误图：默认使用纯色 ColorPainter，可替换成资源 id（见 CleanCoil.request 的参数 placeholderResId/errorResId）。
- 解码质量：如需进一步降低内存占用，可将 bitmapConfig 改为 RGB_565（存在色彩损失）。

验收建议
- 使用 10~50 张大图进行快速左右滑动，观察切换是否平滑；
- 使用 Android Studio Profiler 观察内存使用是否稳定；
- 打开/关闭预取（可临时注释 prefetchAround 调用）对比掉帧与命中率差异。
