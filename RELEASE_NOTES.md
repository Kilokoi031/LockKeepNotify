# LockKeepNotify v1.0.0

首个版本：从 HyperLight（LiquidGlass v1.2.6 API-102）抽取的「锁屏界面保留通知」独立 LSPosed 模块。

## 功能
- 锁屏界面保留通知：解锁后锁屏通知依然保留（`lockscreen_keep_notifications_enabled`）
- miuix 设置页：功能开关、隐藏桌面图标、重启系统界面
- 作用域仅 `com.android.systemui`，开关实时生效

## 实现
- Hook `KeyguardNotificationVisibilityProviderImpl.shouldHideNotification(NotificationEntry)`，
  在判断前把 `NotificationEntry.mSbn.mHasShownAfterUnlock` 清回 `false`
- 字段或类找不到时只写 WARN 日志，不改原行为

## 说明
- 需要 HyperOS 4 + LSPosed (API 102)
- 尚未真机实测；如日志出现 `class not found` 或 `cannot reset mHasShownAfterUnlock`，请把 SystemUI 版本告知以适配
