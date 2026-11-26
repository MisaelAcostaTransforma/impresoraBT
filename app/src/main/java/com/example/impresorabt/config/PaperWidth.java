package com.example.impresorabt.config;

/**
 * Anchos de papel típicos de impresoras térmicas.
 * <p>
 * dotsPerLine: puntos imprimibles por línea a 203 dpi (8 puntos/mm).
 * charsPerLine: columnas con la fuente A (12x24) por defecto.
 */
public enum PaperWidth {
    MM_58(384, 32),
    MM_80(576, 48);

    public final int dotsPerLine;
    public final int charsPerLine;

    PaperWidth(int dotsPerLine, int charsPerLine) {
        this.dotsPerLine = dotsPerLine;
        this.charsPerLine = charsPerLine;
    }
}
