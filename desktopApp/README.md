# desktopApp

## C++ / JNI 开发环境

Desktop 通过 JNI 加载共享库 `compress_jni`（源码在 `src/native`）。

### 依赖

- JDK（需设置 `JAVA_HOME`，用于 JNI 头文件）
- CMake ≥ 3.20（Windows 优先使用 Visual Studio 自带 cmake）
- C++20 工具链（Windows: MSVC；macOS: Clang；Linux: GCC/Clang）

若自动探测不到 cmake，可指定：

```bash
./gradlew :desktopApp:buildNative -Pcmake.path="F:/path/to/cmake.exe"
```

### 常用命令

```bash
# 只编译 JNI 库 -> desktopApp/build/native/<os-arch>/
./gradlew :desktopApp:buildNative

# 运行 Desktop（会先 buildNative，并设置 java.library.path）
./gradlew :desktopApp:run
```

### 库加载路径

1. 开发：`build/native/<os-arch>/`（Gradle 注入 `-Dcompress.jni.dir` / `-Djava.library.path`）
2. 打包：拷入 Compose `appResources`（`build/app-resources/<os-arch>/`），运行时优先读 `compose.application.resources.dir`

Kotlin 入口见 `NativeBridge`；C++ 入口见 `src/native/compress_jni.cpp`。

### 图片压缩（JNI + libwebp）

应用内可选择 PNG/JPEG 等图片，经 `ImageIO` 解码为 RGBA 后，通过 JNI 调用 libwebp 编码为 WebP：

- 有损：可调质量 0–100
- 无损：勾选 lossless（滑条表示压缩努力程度）

相关代码：`CompressApp` / `ImageCompressor` / `NativeBridge.encodeWebp`。

## 发布

### Windows

#### msi 发布

```bash
# windows 发布
# build/compose/binaries/main/msi/xyz.xxyyzz.compress-1.0.0.msi
./gradlew :desktopApp:packageMsi
```

#### 可执行文件发布

```bash
# build/compose/binaries/main/app
.\gradlew :desktopApp:createDistributable
```
