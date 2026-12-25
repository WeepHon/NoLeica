# NoLeica

**面向小米相机的 LSPosed 调校模块**，提供徕卡风格参数、CV 滤镜、暗角、美颜和 Camera2 细节参数的实验性运行时控制，并附带相机处理链诊断日志。

> 目标相机版本：`6.3.006820.4` · 模块版本：`2.4.0` · LSPosed modern API：`102`
>
> 本项目通过运行时 Hook 工作，不修改或重新打包系统相机 APK、原厂 native library 或 LUT 资源。具体效果取决于设备、相机版本和厂商算法；安装包已完成构建与签名校验，但尚未在设备上完成运行验证。

## 功能

所有调校选项默认关闭，启用模块本身不会自动改变相机处理效果。

* **CV 色彩**：按百分比减弱 CV LUT；可单独跳过部分场景 LUT。
* **暗角**：尝试移除 CV shading shader 中的暗角处理。
* **徕卡风格**：可分别跳过经典、生动风格的会话参数写入。
* **AI 与人像**：尝试将指定 AI 画质增强、肤色及磨皮请求参数归零。
* **锐化与降噪**：可对 Camera2 请求中的标准锐化、降噪模式进行调整。
* **处理链诊断**：记录 Java 层 `CvType`、请求参数、Camera2 构建值、CaptureResult 元数据和并行成片回调，辅助对照实验。

这些项目是针对特定相机版本的实验性 Hook，并不保证厂商相机或 ISP 一定采用指定值。特别是跳过徕卡会话参数不等于彻底移除最终照片中的徕卡色彩处理；请与同场景原厂照片比较。

## 安装与使用

1. 安装 `NoLeica-2.4.0.apk`，在 LSPosed 中启用 NoLeica，并将作用域勾选为系统相机 `com.android.camera`。
2. 打开 NoLeica 设置页。按需开启单项功能；建议一次只调整一项。
3. 每次修改后强行停止系统相机，再重新打开，使 Hook 按新设置生效。
4. 需要诊断时开启“记录处理节点”，在 LSPosed 日志中搜索 `NoLeica`。动态照片可能触发多次并行处理回调。

诊断日志不记录照片内容或照片路径。`CaptureResult` 仅表示相机返回的元数据，不代表对最终像素处理的完整观测。

## 从源码构建

构建环境：PowerShell 7.4+、JDK 17、Gradle 8.2、Android SDK Platform 34 和 Android Build Tools 34.0.0。设置 `JAVA\_HOME`、`ANDROID\_HOME`，并确保 Gradle 可从 PATH 调用。LSPosed API 102 及 service/interface 编译依赖已纳入项目。

```powershell
./release.ps1 --no-daemon -x lintVitalRelease
```

脚本构建应用并额外生成 LSPosed service/interface DEX；仅运行普通 `assembleRelease` 不会包含这些 DEX。R8 8.8.34 会在脚本中按 SHA-256 校验；也可设置 `R8\_JAR` 使用相同版本的本地文件。未签名构建产物位于：

```text
app/build/outputs/apk/release/NoLeica-unsigned.apk
```

## 兼容信息

* Android `minSdk 34`；
* LSPosed modern API `102`；
* 目标包：`com.android.camera`；
* 当前适配与静态分析目标：小米相机 `6.3.006820.4`。

其他相机版本的类名、方法签名和处理管线可能不同，Hook 可能不命中。出现相机异常时，先关闭最近启用的实验功能并重启相机。

