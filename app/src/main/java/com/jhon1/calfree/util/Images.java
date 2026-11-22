package com.jhon1.calfree.util;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Utilidades de imagen: miniaturas, foto → base64 para la IA y copia de la foto
 * de la comida al almacenamiento privado de la app.
 * Corrige la rotación EXIF para que la foto llegue derecha al modelo y se vea derecha.
 */
public final class Images {

    private Images() {
    }

    /** Miniatura chica para la hoja de fotos. */
    public static Bitmap thumb(ContentResolver resolver, Uri uri) {
        try {
            return decode(resolver, uri, 260);
        } catch (Exception e) {
            return null;
        }
    }

    /** Foto comprimida en base64, con la orientación EXIF ya aplicada. */
    public static String encode(ContentResolver resolver, Uri uri) throws IOException {
        Bitmap bitmap = decode(resolver, uri, 1200);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out);
        bitmap.recycle();
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
    }

    /**
     * Copia la foto de una comida al almacenamiento privado y devuelve su ruta.
     * Devuelve "" si no se pudo guardar (la comida queda sin miniatura).
     */
    public static String saveMealPhoto(Context context, ContentResolver resolver, Uri uri) {
        if (uri == null) {
            return "";
        }
        Bitmap bitmap = null;
        try {
            bitmap = decode(resolver, uri, 1200);
            File dir = new File(context.getFilesDir(), "meals");
            if (!dir.exists() && !dir.mkdirs()) {
                return "";
            }
            File file = new File(dir, "meal_" + System.currentTimeMillis() + ".jpg");
            try (FileOutputStream out = new FileOutputStream(file)) {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out);
            }
            return file.getAbsolutePath();
        } catch (Exception e) {
            return "";
        } finally {
            if (bitmap != null) {
                bitmap.recycle();
            }
        }
    }

    /** Miniatura desde un archivo ya guardado (ruta local). */
    public static Bitmap loadThumbnail(String path, int maxSize) {
        if (path == null || path.isEmpty()) {
            return null;
        }
        File file = new File(path);
        if (!file.exists()) {
            return null;
        }
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, bounds);
            int maxSide = Math.max(bounds.outWidth, bounds.outHeight);
            int sample = 1;
            while (maxSide / sample > maxSize) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            return BitmapFactory.decodeFile(path, opts);
        } catch (Exception e) {
            return null;
        }
    }

    /** Borra una foto guardada; no falla si ya no existe. */
    public static void deleteFile(String path) {
        if (path == null || path.isEmpty()) {
            return;
        }
        try {
            File file = new File(path);
            if (file.exists()) {
                file.delete();
            }
        } catch (Exception ignored) {
        }
    }

    private static Bitmap decode(ContentResolver resolver, Uri uri, int maxSide)
            throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = resolver.openInputStream(uri)) {
            if (in == null) {
                throw new IOException("no se pudo abrir la imagen");
            }
            BitmapFactory.decodeStream(in, null, bounds);
        }

        int largest = Math.max(bounds.outWidth, bounds.outHeight);
        int sample = 1;
        while (largest / sample > maxSide) {
            sample *= 2;
        }

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap bitmap;
        try (InputStream in = resolver.openInputStream(uri)) {
            if (in == null) {
                throw new IOException("no se pudo abrir la imagen");
            }
            bitmap = BitmapFactory.decodeStream(in, null, opts);
        }
        if (bitmap == null) {
            throw new IOException("formato de imagen no soportado");
        }

        int rotation = rotation(resolver, uri);
        if (rotation != 0) {
            Matrix matrix = new Matrix();
            matrix.postRotate(rotation);
            Bitmap rotated = Bitmap.createBitmap(bitmap, 0, 0,
                    bitmap.getWidth(), bitmap.getHeight(), matrix, true);
            if (rotated != bitmap) {
                bitmap.recycle();
                bitmap = rotated;
            }
        }
        return bitmap;
    }

    private static int rotation(ContentResolver resolver, Uri uri) {
        try (InputStream in = resolver.openInputStream(uri)) {
            if (in == null) {
                return 0;
            }
            ExifInterface exif = new ExifInterface(in);
            int orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    return 90;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    return 180;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    return 270;
                default:
                    return 0;
            }
        } catch (Exception e) {
            return 0;
        }
    }
}
