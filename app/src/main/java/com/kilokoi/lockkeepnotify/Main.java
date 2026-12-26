// SPDX-License-Identifier: AGPL-3.0-only
//
// LockKeepNotify — standalone extraction of HyperLight's "锁屏界面保留通知" feature
// (lockscreen_keep_notifications_enabled).
//
// HyperOS 4's SystemUI marks a notification that was already shown after unlocking with
// StatusBarNotification.mHasShownAfterUnlock; KeyguardNotificationVisibilityProviderImpl
// then reports it as hidden (shouldHideNotification) so the lock screen drops it. HyperLight
// clears that flag before every decision, which keeps lock screen notifications around after
// unlocking. This module does exactly the same, gated by its own on/off switch.
package com.kilokoi.lockkeepnotify;

import android.content.SharedPreferences;
import android.util.Log;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface.PackageLoadedParam;

public class Main extends XposedModule {

    private static final String TAG = "[LockKeepNotify] ";
    private static final String SCOPE_PACKAGE = "com.android.systemui";
    private static final String PREFS_GROUP = "module";
    private static final String PREF_ENABLED = "lockscreen_keep_notifications_enabled";

    /** Decides which notifications the lock screen hides. */
    private static final String CLS_VISIBILITY_PROVIDER =
            "com.android.systemui.statusbar.notification.interruption"
                    + ".KeyguardNotificationVisibilityProviderImpl";

    /** The feature's on/off switch, backed by the module's remote preferences. */
    private static volatile boolean sEnabled = true;
    /** Held so the preference listener is not collected. */
    private static SharedPreferences sPrefs;
    /** Log the field-missing case once per process instead of on every notification. */
    private static final AtomicBoolean sFieldWarned = new AtomicBoolean(false);

    @Override
    public void onPackageLoaded(PackageLoadedParam param) {
        Xp.attach(this);
        if (!SCOPE_PACKAGE.equals(param.getPackageName())) return;

        readPrefs();
        installHooks(param.getDefaultClassLoader());
        Xp.log(TAG + "loaded into SystemUI, enabled=" + sEnabled);
    }

    private void readPrefs() {
        try {
            SharedPreferences prefs = getRemotePreferences(PREFS_GROUP);
            sPrefs = prefs;
            sEnabled = prefs.getBoolean(PREF_ENABLED, true);
            prefs.registerOnSharedPreferenceChangeListener((shared, key) -> {
                if (key == null || PREF_ENABLED.equals(key)) {
                    sEnabled = shared.getBoolean(PREF_ENABLED, true);
                    Xp.log(TAG + "enabled=" + sEnabled);
                }
            });
        } catch (Throwable t) {
            Xp.w(TAG + "preferences unavailable, defaulting to on: " + t);
        }
    }

    private static void installHooks(ClassLoader cl) {
        Class<?> cls = Xp.findClassOrNull(CLS_VISIBILITY_PROVIDER, cl);
        if (cls == null) {
            Xp.w(TAG + "class not found: " + CLS_VISIBILITY_PROVIDER);
            return;
        }

        int hooked = 0;
        for (Method m : cls.getDeclaredMethods()) {
            if (!"shouldHideNotification".equals(m.getName())) continue;
            if (m.getParameterCount() < 1) continue;
            if (m.getReturnType() != boolean.class && m.getReturnType() != Boolean.class) continue;
            try {
                Xp.hook(m, chain -> {
                    if (sEnabled) clearShownAfterUnlock(chain.getArg(0));
                    return chain.proceed();
                });
                hooked++;
            } catch (Throwable t) {
                Xp.w(TAG + "hook failed: " + m + ": " + t);
            }
        }
        if (hooked == 0) {
            Xp.w(TAG + "no shouldHideNotification overload hooked");
        } else {
            Xp.log(TAG + "KeyguardNotificationVisibilityProviderImpl.shouldHideNotification hooked ("
                    + hooked + " overloads)");
        }
    }

    /**
     * Mirrors HyperLight: before shouldHideNotification decides, reset
     * NotificationEntry.mSbn.mHasShownAfterUnlock to false so the notification is not treated
     * as "already shown after unlock" and stays on the lock screen.
     */
    private static void clearShownAfterUnlock(Object entry) {
        if (entry == null) return;
        try {
            Object sbn = Xp.getObjectField(entry, "mSbn");
            if (sbn != null) Xp.setBooleanField(sbn, "mHasShownAfterUnlock", false);
        } catch (Throwable t) {
            if (sFieldWarned.compareAndSet(false, true)) {
                Xp.w(TAG + "cannot reset mHasShownAfterUnlock: " + t);
            }
        }
    }
}
