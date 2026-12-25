# NoLeica 2.4.0

面向相机版本 6.3.006820.4 的 LSPosed modern API 102 模块。仅作用于 `com.android.camera`，不修改原厂 APK、native libraries 或 LUT 资源。相机内所有调校默认关闭；功能已做静态构建核验，尚未在设备上验证。

## 诊断说明

打开“记录处理节点”，再强行停止并重开相机，在 LSPosed 日志中搜索 `NoLeica`：

- `Internal CvType`：相机 Java 层读取的当前值；不代表像素处理结果。
- `Request ... a -> b`：被跟踪的请求参数原值及模块实际交给原方法的值。
- `Built edge/noise`：相机请求构建前后 Camera2 锐化/降噪值。
- `CaptureResult`：相机返回的帧号及锐化/降噪元数据。动态照片可能多次回调。

日志不会记录照片内容或文件路径。跳过徕卡会话参数不保证消除最终成片调色，需用原厂对照照片验证。

## Windows 构建

需要 PowerShell 7.4+、JDK 17、Gradle 8.2、Android SDK Platform 34 和 Build Tools 34.0.0；设置 `JAVA_HOME`、`ANDROID_HOME`，并使 Gradle 在 PATH 中可用。`release.ps1` 额外编译 LSPosed service/interface DEX：普通 `assembleRelease` 生成的包不含这两个 DEX。脚本使用 R8 8.8.34，并在下载或本地使用前校验 SHA-256；也可通过 `R8_JAR` 指向相同版本。

```powershell
./release.ps1 --no-daemon -x lintVitalRelease
```

构建产物为 `app/build/outputs/apk/release/NoLeica-unsigned.apk`。请用自己的发布密钥签名。密钥和口令不要加入 GitHub 仓库；签名变更后，已安装旧签名版需先卸载再安装。

## 发布内容

源码包中的 AndroidManifest 和 Xposed 元数据声明包名 `dev.local.noleica.modern`，LSPosed scope 为系统相机。安装后在 LSPosed 勾选该模块和相机作用域；修改设置后强行停止相机并重开。
