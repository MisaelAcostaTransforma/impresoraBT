package com.example.impresorabt.escpos;

import androidx.annotation.NonNull;

/**
 * Imagen de 1 bit independiente de Android ({@code true} = punto negro).
 * Permite probar la codificación raster en pruebas JVM sin Bitmap.
 */
public final class MonochromeImage {

    private final int width;
    private final int height;
    private final boolean[] pixels;

    public MonochromeImage(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Dimensiones inválidas: " + width + "x" + height);
        }
        this.width = width;
        this.height = height;
        this.pixels = new boolean[width * height];
    }

    /** Crea una imagen desde filas tipo "#..#" ('#' = negro). Útil en pruebas. */
    @NonNull
    public static MonochromeImage fromRows(@NonNull String... rows) {
        MonochromeImage img = new MonochromeImage(rows[0].length(), rows.length);
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                img.set(x, y, rows[y].charAt(x) == '#');
            }
        }
        return img;
    }

    public int getWidth() { return width; }

    public int getHeight() { return height; }

    public boolean get(int x, int y) {
        return pixels[y * width + x];
    }

    public void set(int x, int y, boolean black) {
        pixels[y * width + x] = black;
    }
}
