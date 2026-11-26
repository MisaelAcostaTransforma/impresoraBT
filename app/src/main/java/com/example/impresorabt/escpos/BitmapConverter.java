package com.example.impresorabt.escpos;

import android.graphics.Bitmap;
import android.graphics.Color;

import androidx.annotation.NonNull;

/**
 * Convierte un {@link Bitmap} de Android a {@link MonochromeImage}:
 * escala al ancho de la impresora y aplica un umbral de luminancia.
 * Los píxeles transparentes se consideran blancos.
 */
public final class BitmapConverter {

    public static final int DEFAULT_THRESHOLD = 128;

    private BitmapConverter() {
    }

    @NonNull
    public static MonochromeImage toMonochrome(@NonNull Bitmap source, int targetWidth, int threshold) {
        Bitmap scaled = scaleToWidth(source, targetWidth);
        int w = scaled.getWidth();
        int h = scaled.getHeight();
        int[] argb = new int[w * h];
        scaled.getPixels(argb, 0, w, 0, 0, w, h);

        MonochromeImage img = new MonochromeImage(w, h);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = argb[y * w + x];
                int alpha = Color.alpha(c);
                // Mezcla con fondo blanco según alpha.
                int lum = (299 * Color.red(c) + 587 * Color.green(c) + 114 * Color.blue(c)) / 1000;
                int blended = (lum * alpha + 255 * (255 - alpha)) / 255;
                img.set(x, y, blended < threshold);
            }
        }
        if (scaled != source) scaled.recycle();
        return img;
    }

    /** Bitmap en blanco y negro para la vista previa en la UI. */
    @NonNull
    public static Bitmap toPreviewBitmap(@NonNull MonochromeImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                px[y * w + x] = img.get(x, y) ? Color.BLACK : Color.WHITE;
            }
        }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888);
    }

    @NonNull
    private static Bitmap scaleToWidth(@NonNull Bitmap src, int targetWidth) {
        if (src.getWidth() == targetWidth) return src;
        int targetHeight = Math.max(1, Math.round(src.getHeight() * (targetWidth / (float) src.getWidth())));
        return Bitmap.createScaledBitmap(src, targetWidth, targetHeight, true);
    }
}
