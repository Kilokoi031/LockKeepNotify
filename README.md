# LockKeepNotify · 锁屏保留通知

HyperOS 4 的 LSPosed 模块：**解锁后锁屏通知依然保留**。

从 [HyperLight](https://github.com/)（LiquidGlass，v1.2.6 API-102）中把「锁屏界面保留通知」这一个功能单独抽取出来做成的独立模块，只保留这一个开关，不含其他任何功能。

## 功能

- **锁屏界面保留通知**：解锁后锁屏通知不被隐藏，依然保留在锁屏界面（对应 HyperLight 的 `lockscreen_keep_notifications_enabled`）。
- 设置页另有「隐藏桌面图标」「重启系统界面」两个通用项。

## 原理

HyperOS 4 SystemUI 在「解锁后已显示过」的通知上打标记 `StatusBarNotification.mHasShownAfterUnlock`，
之后 `KeyguardNotificationVisibilityProviderImpl.shouldHideNotification(entry)` 会让锁屏把它们隐藏。
本模块 hook 该方法，在它判断前把 `NotificationEntry.mSbn.mHasShownAfterUnlock` 清回 `false`，锁屏就会继续保留通知。

- 作用域只有 `com.android.systemui`。
- 开关实时生效，不需要重启。
- 所有字段名、类名对不上时只写 WARN 日志、不改原行为，不会导致 SystemUI 崩溃。

## 安装

1. 安装 APK，在 LSPosed 中启用「锁屏保留通知」模块，作用域只勾选 **系统界面** (`com.android.systemui`)。
2. 点「重启系统界面」（需要 root），或手动重启系统界面。

## 构建

```bash
# 需要 JDK 17、Android SDK platform android-37.2 / build-tools 37.0.0
./gradlew assembleRelease
# 产物：app/build/outputs/apk/release/app-release.apk
```

## 许可

AGPL-3.0-only，见 `LICENSE` 与 `NOTICE`。
