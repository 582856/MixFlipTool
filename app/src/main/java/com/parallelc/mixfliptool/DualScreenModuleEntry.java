package com.parallelc.mixfliptool;

import android.app.Application;
import android.content.Context;
import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;

public final class DualScreenModuleEntry extends XposedModule {
    private boolean systemUi;
    private boolean wallpaper;

    @Override public void onSystemServerStarting(XposedModuleInterface.SystemServerStartingParam param) {
        try {
            OuterDisplayPowerHooks.install(param.getClassLoader(), (method, after, callback) ->
                hook(method).setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE).intercept(chain -> {
                    Object[] args = new Object[method.getParameterCount()];
                    for (int i = 0; i < args.length; i++) args[i] = chain.getArg(i);
                    if (!after) {
                        try { callback.run(chain.getThisObject(), args); }
                        catch (Throwable error) { android.util.Log.e("MixFlipPower", "System hook failed", error); }
                    }
                    Object result = chain.proceed(args);
                    if (after) {
                        try { callback.run(chain.getThisObject(), args); }
                        catch (Throwable error) { android.util.Log.e("MixFlipPower", "System hook failed", error); }
                    }
                    return result;
                }));
            java.lang.reflect.Method inputPolicy = OuterDisplayPowerHooks.inputPolicyMethod(param.getClassLoader());
            if (inputPolicy != null) hook(inputPolicy)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept(chain -> OuterDisplayPowerHooks.allowOuterInput((int) chain.getArg(0))
                    ? true : chain.proceed());
            java.lang.reflect.Method wakeKey = OuterDisplayPowerHooks.wakeKeyMethod(param.getClassLoader());
            if (wakeKey != null) hook(wakeKey)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept(chain -> OuterDisplayPowerHooks.handleOuterWakeKey(
                    (android.view.KeyEvent) chain.getArg(0), (int) chain.getArg(1)) ? 0 : chain.proceed());
        } catch (Throwable error) { android.util.Log.e("MixFlipPower", "System hook installation failed", error); }
    }

    @Override public void onModuleLoaded(XposedModuleInterface.ModuleLoadedParam param) {
        systemUi = "com.android.systemui".equals(param.getProcessName());
        wallpaper = WallpaperHooks.PROCESS.equals(param.getProcessName());
    }

    @Override public void onPackageLoaded(XposedModuleInterface.PackageLoadedParam param) {
        if (!param.isFirstPackage()) return;
        if (wallpaper && WallpaperHooks.PACKAGE.equals(param.getPackageName())) {
            try {
                hook(Application.class.getDeclaredMethod("attach", Context.class))
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Object result = chain.proceed();
                        installWallpaper((Context) chain.getArg(0));
                        return result;
                    });
            } catch (Throwable error) { android.util.Log.e("MixFlipWallpaper", "Unable to attach editor", error); }
            return;
        }
        if (!systemUi || !"com.android.systemui".equals(param.getPackageName())) return;
        try {
            hook(Application.class.getDeclaredMethod("attach", Context.class))
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept(chain -> {
                    Object result = chain.proceed();
                    DualScreenModule.install((Context) chain.getArg(0));
                    return result;
                });
        } catch (Throwable error) {
            android.util.Log.e("MixFlipModule", "Unable to attach", error);
        }
    }

    private void installWallpaper(Context context) {
        try {
            if (!WallpaperHooks.initialize(context)) return;
            java.lang.reflect.Method[] methods = WallpaperHooks.targets(context.getClassLoader());
            for (int i = 0; i < methods.length; i++) {
                int action = i;
                java.lang.reflect.Method method = methods[i];
                hook(method).setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE).intercept(chain -> {
                    Object[] args = new Object[method.getParameterCount()];
                    for (int j = 0; j < args.length; j++) args[j] = chain.getArg(j);
                    try {
                        Object result = WallpaperHooks.invoke(action, chain.getThisObject(), args);
                        if (result != WallpaperHooks.ORIGINAL) return result;
                    } catch (Throwable error) { android.util.Log.e("MixFlipWallpaper", "Editor hook failed", error); }
                    return chain.proceed();
                });
            }
            android.util.Log.i("MixFlipWallpaper", "hooks installed=" + methods.length);
        } catch (Throwable error) {
            android.util.Log.e("MixFlipWallpaper", "Editor adaptation failed", error);
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() ->
                android.widget.Toast.makeText(context, "MixFlipTool：外屏壁纸编辑器适配失败", android.widget.Toast.LENGTH_LONG).show());
        }
    }
}
