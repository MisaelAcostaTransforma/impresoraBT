package com.example.impresorabt.escpos;

import androidx.annotation.NonNull;

import java.io.ByteArrayOutputStream;

/**
 * Codifica una {@link MonochromeImage} como {@code GS v 0 m xL xH yL yH d1...dk}.
 * <p>
 * Cada fila ocupa ceil(ancho / 8) bytes, bit más significativo = píxel izquierdo,
 * 1 = negro. Las imágenes altas se parten en bandas para no desbordar el buffer
 * de impresoras portátiles.
 */
public final class RasterEncoder {

    /** Filas máximas por comando GS v 0. */
    public static final int DEFAULT_BAND_HEIGHT = 256;

    private RasterEncoder() {
    }

    @NonNull
    public static byte[] encode(@NonNull MonochromeImage image) {
        return encode(image, DEFAULT_BAND_HEIGHT);
    }

    @NonNull
    public static byte[] encode(@NonNull MonochromeImage image, int bandHeight) {
        if (bandHeight <= 0) throw new IllegalArgumentException("bandHeight <= 0");
        int bytesPerRow = (image.getWidth() + 7) / 8;
        if (bytesPerRow > 0xFFFF) throw new IllegalArgumentException("Imagen demasiado ancha");

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (int top = 0; top < image.getHeight(); top += bandHeight) {
            int rows = Math.min(bandHeight, image.getHeight() - top);
            out.write(EscPosCommands.GS);
            out.write('v');
            out.write('0');
            out.write(0); // m = 0: densidad normal
            out.write(bytesPerRow & 0xFF);
            out.write((bytesPerRow >> 8) & 0xFF);
            out.write(rows & 0xFF);
            out.write((rows >> 8) & 0xFF);
            for (int y = top; y < top + rows; y++) {
                for (int byteX = 0; byteX < bytesPerRow; byteX++) {
                    int b = 0;
                    for (int bit = 0; bit < 8; bit++) {
                        int x = byteX * 8 + bit;
                        if (x < image.getWidth() && image.get(x, y)) {
                            b |= 0x80 >> bit;
                        }
                    }
                    out.write(b);
                }
            }
        }
        return out.toByteArray();
    }
}
