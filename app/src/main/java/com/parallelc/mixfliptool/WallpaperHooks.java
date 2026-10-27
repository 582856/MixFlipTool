package com.parallelc.mixfliptool;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.MotionEvent;
import android.view.GestureDetector;
import android.view.ScaleGestureDetector;
import android.os.Bundle;
import android.net.Uri;
import android.util.Log;
import android.widget.ImageView;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import de.robv.android.xposed.XSharedPreferences;

final class WallpaperHooks {
    static final String PACKAGE = "com.miui.aod";
    static final String PROCESS = "com.miui.aod:tinykeyguardeditor";
    static final Object ORIGINAL = new Object();
    static Consumer<String> report = message -> Log.i("MixFlipWallpaper", message);
    private static final AtomicBoolean initialized = new AtomicBoolean();
    private static volatile boolean freePosition;
    private static volatile boolean freeRotation;
    private static volatile boolean freeScale;
    private static final WeakHashMap<Object, RotationGesture> gestures = new WeakHashMap<>();
    private static final String PREFIX = "com.miui.tinykeyguard.editor.";
    private static Field matrixField;
    private static Field viewField;
    private static Method publish;
    private static Constructor<?> position;

    static boolean initialize(Context context) {
        if (!initialized.compareAndSet(false, true)) return false;
        try {
            XSharedPreferences prefs = new XSharedPreferences(DualScreenService.MODULE_PACKAGE, WallpaperSettings.FILE);
            prefs.reload();
            if (!prefs.contains(WallpaperSettings.POSITION)) throw new IllegalStateException("Settings not shared yet");
            freePosition = prefs.getBoolean(WallpaperSettings.POSITION, false);
            freeRotation = prefs.getBoolean(WallpaperSettings.ROTATION, false);
            freeScale = prefs.getBoolean(WallpaperSettings.SCALE, false);
        } catch (Throwable error) {
            try {
                Bundle saved = context.getContentResolver().call(Uri.parse("content://" +
                    DualScreenService.MODULE_PACKAGE + ".privileged"), "wallpaperConfig", null, null);
                if (saved != null) {
                    freePosition = saved.getBoolean(WallpaperSettings.POSITION);
                    freeRotation = saved.getBoolean(WallpaperSettings.ROTATION);
                    freeScale = saved.getBoolean(WallpaperSettings.SCALE);
                }
            } catch (Throwable unavailable) { Log.w("MixFlipWallpaper", "Unable to read settings", unavailable); }
        }
        context.registerReceiver(new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                freePosition = intent.getBooleanExtra(WallpaperSettings.POSITION, false);
                freeRotation = intent.getBooleanExtra(WallpaperSettings.ROTATION, false);
                freeScale = intent.getBooleanExtra(WallpaperSettings.SCALE, false);
                report.accept("settings position=" + freePosition + " rotation=" + freeRotation + " scale=" + freeScale);
            }
        }, new IntentFilter(WallpaperSettings.CONFIG_ACTION), android.Manifest.permission.DUMP,
            null, Context.RECEIVER_EXPORTED);
        report.accept("editor attached; position=" + freePosition + " rotation=" + freeRotation + " scale=" + freeScale);
        return true;
    }

    static Method[] targets(ClassLoader loader) throws ReflectiveOperationException {
        Class<?> gesture = loader.loadClass(PREFIX + "edit.j");
        Class<?> pos = loader.loadClass(PREFIX + "data.template.PositionInfo");
        matrixField = gesture.getDeclaredField("j");
        viewField = gesture.getDeclaredField("a");
        matrixField.setAccessible(true);
        viewField.setAccessible(true);
        publish = gesture.getDeclaredMethod("a", Matrix.class);
        publish.setAccessible(true);
        position = pos.getConstructor(float.class, float.class, float.class, float.class, float[].class);
        Method[] methods = {
            gesture.getDeclaredMethod("a", float.class, float.class),
            gesture.getDeclaredMethod("a"),
            gesture.getDeclaredMethod("a", Bitmap.class),
            gesture.getDeclaredMethod("a", Bitmap.class, Matrix.class),
            pos.getDeclaredMethod("convertPositionByBitmap", Bitmap.class, Bitmap.class, int.class, int.class),
            loader.loadClass(PREFIX + "data.template.TemplateApiImpl")
                .getDeclaredMethod("getCroppedBitmap", Bitmap.class, pos),
            loader.loadClass(PREFIX + "view.EditorImagePreview")
                .getDeclaredMethod("computeWallpaperMatrix", Matrix.class),
            gesture.getDeclaredMethod("onTouch", View.class, MotionEvent.class)
        };
        for (Method method : methods) method.setAccessible(true);
        return methods;
    }

    static Object invoke(int hook, Object receiver, Object[] args) throws ReflectiveOperationException {
        if (hook == 7) return touch(receiver, (MotionEvent) args[1]);
        if (!freePosition && !freeRotation && !freeScale) return ORIGINAL;
        if (hook <= 1) {
            if (!freePosition) return ORIGINAL;
            Matrix matrix = (Matrix) matrixField.get(receiver);
            if (hook == 0) matrix.postTranslate((float) args[0], (float) args[1]);
            // Publish through Xiaomi's own callback so both the cutout and preview stay in sync.
            publish.invoke(receiver, matrix);
            return null;
        }
        if (hook <= 3) {
            if (args[0] == null) return ORIGINAL;
            View view = (View) viewField.get(receiver);
            if (view.getWidth() == 0 || view.getHeight() == 0) return ORIGINAL;
            Matrix matrix = hook == 2 ? (Matrix) matrixField.get(receiver) : (Matrix) args[1];
            if (hook == 2) {
                float[] values = new float[9];
                matrix.getValues(values);
                report.accept("portrait position committed: " + Arrays.toString(values));
            }
            return position(matrix, view.getWidth(), view.getHeight());
        }
        if (hook == 4) {
            Bitmap from = (Bitmap) args[0];
            if (from == null) return ORIGINAL;
            Bitmap to = (Bitmap) args[1];
            Matrix matrix = new Matrix();
            matrix.setValues((float[]) receiver.getClass().getMethod("getMatrixArr").invoke(receiver));
            matrix.preScale((float) from.getWidth() / to.getWidth(),
                    (float) from.getHeight() / to.getHeight());
            return position(matrix, (int) args[2], (int) args[3]);
        }
        if (hook == 6) {
            Matrix saved = (Matrix) args[0];
            if (saved.isIdentity()) return ORIGINAL;
            ImageView preview = (ImageView) receiver;
            Object manager = receiver.getClass().getMethod("getGestureManager").invoke(receiver);
            Drawable drawable = preview.getDrawable();
            if (manager == null || drawable == null) return ORIGINAL;
            // Reload has a second coverage check which otherwise overwrites the position in both rotations.
            Field minimumScale = manager.getClass().getDeclaredField("e");
            minimumScale.setAccessible(true);
            minimumScale.setFloat(manager, Math.max((float) preview.getWidth() / drawable.getIntrinsicWidth(),
                    (float) preview.getHeight() / drawable.getIntrinsicHeight()));
            float[] values = new float[9];
            saved.getValues(values);
            report.accept("restored saved portrait transform: " + Arrays.toString(values));
            return saved;
        }
        Bitmap source = (Bitmap) args[0];
        Object pos = args[1];
        Matrix transform = new Matrix();
        transform.setValues((float[]) pos.getClass().getMethod("getMatrixArr").invoke(pos));
        if (freeScale || rotated(transform)) {
            float[] values = new float[9];
            transform.getValues(values);
            float scaleX = (float) Math.hypot(values[0], values[3]);
            float scaleY = (float) Math.hypot(values[1], values[4]);
            float cropWidth = ((Number) pos.getClass().getMethod("getRight").invoke(pos)).floatValue()
                - ((Number) pos.getClass().getMethod("getLeft").invoke(pos)).floatValue();
            float cropHeight = ((Number) pos.getClass().getMethod("getBottom").invoke(pos)).floatValue()
                - ((Number) pos.getClass().getMethod("getTop").invoke(pos)).floatValue();
            // Removing the minimum zoom must not allocate a bitmap of viewport / near-zero scale.
            int width = Math.round(freeScale ? cropWidth * scaleX : cropWidth);
            int height = Math.round(freeScale ? cropHeight * scaleY : cropHeight);
            if (width <= 0 || height <= 0 || scaleX <= 0 || scaleY <= 0) return ORIGINAL;
            // A rectangular source crop discards rotation; render the saved transform into the viewport instead.
            if (!freeScale) transform.postScale(1f / scaleX, 1f / scaleY);
            Bitmap output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            output.setDensity(source.getDensity());
            new Canvas(output).drawBitmap(source, transform, new Paint(Paint.FILTER_BITMAP_FLAG));
            report.accept("saved transformed portrait crop: " + width + "x" + height);
            return output;
        }
        int left = coordinate(pos, "getLeft");
        int top = coordinate(pos, "getTop");
        int right = coordinate(pos, "getRight");
        int bottom = coordinate(pos, "getBottom");
        if (left >= 0 && top >= 0 && right <= source.getWidth() && bottom <= source.getHeight()) {
            return ORIGINAL;
        }
        int width = right - left;
        int height = bottom - top;
        if (width <= 0 || height <= 0) return ORIGINAL;
        // Bitmap.createBitmap(source, ...) rejects negative crops; transparent padding preserves placement.
        Bitmap output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        output.setDensity(source.getDensity());
        new Canvas(output).drawBitmap(source, -left, -top, new Paint(Paint.FILTER_BITMAP_FLAG));
        report.accept("saved padded portrait crop: " + left + "," + top + "," + right + "," + bottom);
        return output;
    }

    private static Object position(Matrix matrix, int width, int height) throws ReflectiveOperationException {
        float[] values = new float[9];
        matrix.getValues(values);
        float scaleX = rotated(matrix) ? (float) Math.hypot(values[0], values[3]) : values[0];
        float scaleY = rotated(matrix) ? (float) Math.hypot(values[1], values[4]) : values[4];
        if (!Float.isFinite(scaleX) || !Float.isFinite(scaleY) || scaleX <= 0 || scaleY <= 0) return ORIGINAL;
        float left = (int) (-values[2] / scaleX);
        float top = (int) (-values[5] / scaleY);
        return position.newInstance(left, top, left + width / scaleX, top + height / scaleY, values);
    }

    private static boolean rotated(Matrix matrix) {
        float[] values = new float[9];
        matrix.getValues(values);
        return Math.abs(values[1]) > .00001f || Math.abs(values[3]) > .00001f || values[0] < 0 || values[4] < 0;
    }

    private static Object touch(Object manager, MotionEvent event) throws ReflectiveOperationException {
        RotationGesture gesture = gestures.get(manager);
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            gestures.remove(manager);
            return ORIGINAL;
        }
        if ((freeRotation || freeScale) && action == MotionEvent.ACTION_POINTER_DOWN && event.getPointerCount() == 2) {
            MotionEvent cancel = MotionEvent.obtain(event);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            ((GestureDetector) get(manager, "m")).onTouchEvent(cancel);
            ((ScaleGestureDetector) get(manager, "l")).onTouchEvent(cancel);
            cancel.recycle();
            gesture = new RotationGesture(manager, event);
            gestures.put(manager, gesture);
        }
        if (gesture == null) return ORIGINAL;
        if (action == MotionEvent.ACTION_MOVE && (freeRotation || freeScale)) gesture.update(manager, event);
        if (action == MotionEvent.ACTION_POINTER_UP) gesture.tracking = false;
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            gestures.remove(manager);
            set(manager, "q", false);
            Object activity = get(manager, "n");
            if (activity != null && gesture.changed) set(activity, "S", true);
            Object listener = get(manager, "p");
            if (listener != null && gesture.changed) listener.getClass().getMethod("onScaleOrScrollEnd").invoke(listener);
            activity = get(manager, "o");
            if (activity != null) set(activity, "R", false);
            if (gesture.changed) report.accept("rotation gesture committed");
        }
        return true;
    }

    private static Object get(Object receiver, String name) throws ReflectiveOperationException {
        Field field = receiver.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(receiver);
    }

    private static void set(Object receiver, String name, Object value) throws ReflectiveOperationException {
        Field field = receiver.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(receiver, value);
    }

    private static final class RotationGesture {
        final int first;
        final int second;
        final float[] start;
        final Matrix base;
        boolean tracking = true;
        boolean changed;

        RotationGesture(Object manager, MotionEvent event) throws ReflectiveOperationException {
            first = event.getPointerId(0);
            second = event.getPointerId(1);
            start = new float[] {event.getX(0), event.getY(0), event.getX(1), event.getY(1)};
            base = new Matrix((Matrix) matrixField.get(manager));
            Object animation = get(manager, "k");
            if (animation instanceof android.animation.ValueAnimator) ((android.animation.ValueAnimator) animation).cancel();
            set(manager, "q", true);
            Object activity = get(manager, "o");
            if (activity != null) set(activity, "R", true);
        }

        void update(Object manager, MotionEvent event) throws ReflectiveOperationException {
            if (!tracking) return;
            int a = event.findPointerIndex(first);
            int b = event.findPointerIndex(second);
            if (a < 0 || b < 0) return;
            float[] current = {event.getX(a), event.getY(a), event.getX(b), event.getY(b)};
            Matrix delta = new Matrix();
            if (freeRotation) {
                if (!delta.setPolyToPoly(start, 0, current, 0, 2)) return;
            } else {
                float span = (float) Math.hypot(start[2] - start[0], start[3] - start[1]);
                if (span < .0001f) return;
                float ratio = (float) Math.hypot(current[2] - current[0], current[3] - current[1]) / span;
                delta.setScale(ratio, ratio, (start[0] + start[2]) / 2f, (start[1] + start[3]) / 2f);
                delta.postTranslate((current[0] + current[2] - start[0] - start[2]) / 2f,
                    (current[1] + current[3] - start[1] - start[3]) / 2f);
            }
            Matrix result = new Matrix();
            result.setConcat(delta, base);
            float[] values = new float[9];
            result.getValues(values);
            float scale = (float) Math.hypot(values[0], values[3]);
            if (!Float.isFinite(scale) || scale < .0001f) return;
            if (!freeScale) {
                float minimum = ((Number) get(manager, "e")).floatValue();
                float maximum = ((Number) get(manager, "f")).floatValue();
                float limited = Math.max(minimum, Math.min(scale, maximum));
                result.postScale(limited / scale, limited / scale, (current[0] + current[2]) / 2f,
                    (current[1] + current[3]) / 2f);
            }
            publish.invoke(manager, result);
            if (!freePosition) manager.getClass().getDeclaredMethod("a").invoke(manager);
            changed = true;
        }
    }

    private static int coordinate(Object pos, String getter) throws ReflectiveOperationException {
        return ((Number) pos.getClass().getMethod(getter).invoke(pos)).intValue();
    }
}
