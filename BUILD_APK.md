# 打包 APK（可直接安装测试）

当前仓库已是标准 Android 项目，可以产出 `debug` APK。

## 我在此环境的结果

在当前执行环境里，访问 Android Google Maven 仓库被网络策略拦截（`403`），因此无法在这里完成依赖下载和构建。

## 你本地一键打包（推荐）

> 需要：Android Studio 或本机可访问 Google Maven 的 Gradle 环境。

### 方式 1：Android Studio
1. 打开项目根目录。
2. 等待 Gradle Sync 完成。
3. 菜单：`Build > Build Bundle(s) / APK(s) > Build APK(s)`。
4. 产物路径：
   - `app/build/outputs/apk/debug/app-debug.apk`

### 方式 2：命令行
在项目根目录执行：

```bash
gradle :app:assembleDebug
```

成功后 APK 路径：

```text
app/build/outputs/apk/debug/app-debug.apk
```

## 安装到手机

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 常见问题
- 若提示权限不足，请在手机上允许“安装未知应用”或使用 `adb` 安装。
- 首次运行需手动授予蓝牙、定位权限，否则无法扫描 BLE。
