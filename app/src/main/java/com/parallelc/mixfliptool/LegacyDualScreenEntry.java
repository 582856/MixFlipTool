package com.parallelc.mixfliptool;

import android.app.Application;
import android.content.Context;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class LegacyDualScreenEntry implements IXposedHookLoadPackage {
    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam param) {
        if (WallpaperHooks.PACKAGE.equals(param.packageName) && WallpaperHooks.PROCESS.equals(param.processName)) {
            XposedHelpers.findAndHookMethod(Application.class, "attach", Context.class, new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam call) {
                    Context context = (Context) call.args[0];
                    try {
                        if (!WallpaperHooks.initialize(context)) return;
                        java.lang.reflect.Method[] methods = WallpaperHooks.targets(context.getClassLoader());
                        for (int i = 0; i < methods.length; i++) {
                            int action = i;
                            XposedBridge.hookMethod(methods[i], new XC_MethodHook() {
                                @Override protected void beforeHookedMethod(MethodHookParam p) {
                                    try {
                                        Object result = WallpaperHooks.invoke(action, p.thisObject, p.args);
                                        if (result != WallpaperHooks.ORIGINAL) p.setResult(result);
                                    } catch (Throwable error) { android.util.Log.e("MixFlipWallpaper", "Editor hook failed", error); }
                                }
                            });
                        }
                        android.util.Log.i("MixFlipWallpaper", "legacy hooks installed=" + methods.length);
                    } catch (Throwable error) {
                        android.util.Log.e("MixFlipWallpaper", "Editor adaptation failed", error);
                        new android.os.Handler(android.os.Looper.getMainLooper()).post(() ->
                            android.widget.Toast.makeText(context, "MixFlipTool：外屏壁纸编辑器适配失败", android.widget.Toast.LENGTH_LONG).show());
                    }
                }
            });
            return;
        }
        if (("android".equals(param.packageName) || "system".equals(param.packageName))
                && ("android".equals(param.processName) || "system".equals(param.processName))) {
            try {
                OuterDisplayPowerHooks.install(param.classLoader, (method, after, callback) ->
                    XposedBridge.hookMethod(method, new XC_MethodHook() {
                        @Override protected void beforeHookedMethod(MethodHookParam p) {
                            if (!after) invoke(p);
                        }
                        @Override protected void afterHookedMethod(MethodHookParam p) {
                            if (after && !p.hasThrowable()) invoke(p);
                        }
                        private void invoke(MethodHookParam p) {
                            try { callback.run(p.thisObject, p.args); }
                            catch (Throwable error) { android.util.Log.e("MixFlipPower", "System hook failed", error); }
                        }
                    }));
                java.lang.reflect.Method inputPolicy = OuterDisplayPowerHooks.inputPolicyMethod(param.classLoader);
                if (inputPolicy != null) XposedBridge.hookMethod(inputPolicy, new XC_MethodHook() {
                    @Override protected void beforeHookedMethod(MethodHookParam p) {
                        if (OuterDisplayPowerHooks.allowOuterInput((int) p.args[0])) p.setResult(true);
                    }
                });
                java.lang.reflect.Method wakeKey = OuterDisplayPowerHooks.wakeKeyMethod(param.classLoader);
                if (wakeKey != null) XposedBridge.hookMethod(wakeKey, new XC_MethodHook() {
                    @Override protected void beforeHookedMethod(MethodHookParam p) {
                        if (OuterDisplayPowerHooks.handleOuterWakeKey((android.view.KeyEvent) p.args[0], (int) p.args[1])) p.setResult(0);
                    }
                });
            } catch (Throwable error) { android.util.Log.e("MixFlipPower", "System hook installation failed", error); }
            return;
        }
        if (!"com.android.systemui".equals(param.packageName) || !"com.android.systemui".equals(param.processName)) return;
        XposedHelpers.findAndHookMethod(Application.class, "attach", Context.class, new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam param) {
                DualScreenModule.install((Context) param.args[0]);
            }
        });
    }
}
