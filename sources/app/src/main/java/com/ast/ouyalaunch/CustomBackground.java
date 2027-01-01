package com.ast.ouyalaunch;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.media.ExifInterface;
import android.net.Uri;
import android.util.Log;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * The user's own backdrop. The chosen JPG/PNG is copied once, in screen size, into the private
 * app folder: the original (or its USB drive) may disappear and every start stays fast.
 * A copy only becomes active when design.json refers to it, so cancelling never loses anything.
 */
final class CustomBackground {
    private static final String PREFIX = "background_";
    private static final String SUFFIX = ".jpg";
    private static final long MAX_SOURCE_BYTES = 64L * 1024 * 1024;

    /** Thrown for files that are neither a readable JPG nor PNG image. */
    static final class UnsupportedImageException extends IOException {
        UnsupportedImageException() { super("Not a readable JPG or PNG image"); }
    }

    private CustomBackground() { }

    static boolean isImageName(String name) {
        String lower = name.toLowerCase(java.util.Locale.ROOT);
        return lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png");
    }

    /** Only names created here are valid; a damaged settings file can never point elsewhere. */
    static boolean isStoredName(String name) { return name != null && name.matches(PREFIX + "[0-9]{1,19}\\" + SUFFIX); }

    static File file(Context context, String storedName) { return new File(context.getFilesDir(), storedName); }

    /** Null if there is no usable picture; the caller then keeps the built-in backdrop. */
    static Bitmap load(Context context, String storedName) {
        if (!isStoredName(storedName)) return null;
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inPreferredConfig = Bitmap.Config.ARGB_8888;
            options.inScaled = false;
            return BitmapFactory.decodeFile(file(context, storedName).getPath(), options);
        } catch (RuntimeException | OutOfMemoryError error) {
            Log.w("OUYAlaunch", "Own background unavailable", error);
            return null;
        }
    }

    /** Copy a picked document first: EXIF and repeated decoding need a real file. */
    static String importUri(Context context, Uri source) throws IOException {
        File copy = new File(context.getCacheDir(), "picked_background");
        try {
            try (InputStream in = context.getContentResolver().openInputStream(source);
                    FileOutputStream out = new FileOutputStream(copy)) {
                if (in == null) throw new IOException("No data for the picked image");
                byte[] buffer = new byte[65536];
                long total = 0;
                for (int read; (read = in.read(buffer)) >= 0; ) {
                    total += read;
                    if (total > MAX_SOURCE_BYTES) throw new UnsupportedImageException();
                    out.write(buffer, 0, read);
                }
            } catch (SecurityException error) { throw new IOException("No access to the picked image", error); }
            return importFile(context, copy);
        } finally {
            if (copy.exists() && !copy.delete()) Log.w("OUYAlaunch", "Temporary image copy not deleted");
        }
    }

    /** Runs on a worker thread. Returns the stored name for {@link DesignSettings}. */
    static String importFile(Context context, File source) throws IOException {
        android.util.DisplayMetrics screen = context.getResources().getDisplayMetrics();
        int width = Math.max(1280, Math.max(screen.widthPixels, screen.heightPixels));
        int height = Math.max(720, Math.min(screen.widthPixels, screen.heightPixels));
        Bitmap image = decodeForScreen(source, width, height);
        File target = file(context, PREFIX + System.currentTimeMillis() + SUFFIX);
        boolean complete = false;
        try (FileOutputStream stream = new FileOutputStream(target)) {
            if (!image.compress(Bitmap.CompressFormat.JPEG, 95, stream)) throw new IOException("Cannot write image");
            stream.getFD().sync();
            complete = true;
        } finally {
            image.recycle();
            if (!complete && target.exists() && !target.delete()) Log.w("OUYAlaunch", "Incomplete image not deleted");
        }
        return target.getName();
    }

    /** Opaque picture that covers the screen like ImageView's centerCrop; small images are not enlarged. */
    static Bitmap decodeForScreen(File source, int width, int height) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(source.getPath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0
                || !("image/jpeg".equals(bounds.outMimeType) || "image/png".equals(bounds.outMimeType))) {
            throw new UnsupportedImageException();
        }
        int rotation = rotation(source);
        boolean sideways = rotation == 90 || rotation == 270;
        int sourceWidth = sideways ? bounds.outHeight : bounds.outWidth;
        int sourceHeight = sideways ? bounds.outWidth : bounds.outHeight;
        int sample = 1;
        while (sourceWidth / (sample * 2) >= width && sourceHeight / (sample * 2) >= height) sample *= 2;
        for (int attempt = 0; ; attempt++) {
            Bitmap decoded = null, result = null;
            try {
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inPreferredConfig = Bitmap.Config.ARGB_8888;
                options.inSampleSize = sample;
                decoded = BitmapFactory.decodeFile(source.getPath(), options);
                if (decoded == null) throw new UnsupportedImageException();
                float w = sideways ? decoded.getHeight() : decoded.getWidth();
                float h = sideways ? decoded.getWidth() : decoded.getHeight();
                float scale = Math.min(1f, Math.max(width / w, height / h));
                int outWidth = Math.max(1, Math.min(width, Math.round(w * scale)));
                int outHeight = Math.max(1, Math.min(height, Math.round(h * scale)));
                result = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888);
                result.eraseColor(Color.BLACK); // Transparent PNG parts show the launcher's black.
                Matrix matrix = new Matrix();
                matrix.postTranslate(-decoded.getWidth() / 2f, -decoded.getHeight() / 2f);
                matrix.postRotate(rotation);
                matrix.postScale(scale, scale);
                matrix.postTranslate(outWidth / 2f, outHeight / 2f);
                new Canvas(result).drawBitmap(decoded, matrix, new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG));
                return result;
            } catch (OutOfMemoryError error) {
                // The OUYA has little memory for a huge photo: a softer picture beats none.
                if (result != null) result.recycle();
                if (attempt >= 2) throw new IOException("Not enough memory for this image", error);
                sample *= 2;
            } finally {
                if (decoded != null) decoded.recycle();
            }
        }
    }

    /** Small preview for the image browser, or null. */
    static Bitmap preview(File source, int width, int height) {
        try { return decodeForScreen(source, width, height); }
        catch (IOException | RuntimeException error) { return null; }
    }

    private static int rotation(File source) {
        try {
            switch (new ExifInterface(source.getPath()).getAttributeInt(ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL)) {
                case ExifInterface.ORIENTATION_ROTATE_90: return 90;
                case ExifInterface.ORIENTATION_ROTATE_180: return 180;
                case ExifInterface.ORIENTATION_ROTATE_270: return 270;
                default: return 0;
            }
        } catch (IOException | RuntimeException error) { return 0; } // PNG files have no EXIF data.
    }

    /** Remove copies that no saved setting refers to (replaced, or picked and then cancelled). */
    static void deleteUnused(Context context, String usedName) {
        String[] names = context.getFilesDir().list();
        if (names == null) return;
        for (String name : names) {
            if (isStoredName(name) && !name.equals(usedName) && !file(context, name).delete()) {
                Log.w("OUYAlaunch", "Unused background not deleted");
            }
        }
    }
}
