package com.example.impresorabt.escpos;

/**
 * Multiplicadores de tamaño de carácter ({@code GS ! n}).
 * Bits 4-6 = ancho - 1, bits 0-2 = alto - 1.
 */
public enum TextSize {
    NORMAL(1, 1),
    DOUBLE_HEIGHT(1, 2),
    DOUBLE_WIDTH(2, 1),
    DOUBLE(2, 2);

    public final int widthMultiplier;
    public final int heightMultiplier;

    TextSize(int widthMultiplier, int heightMultiplier) {
        this.widthMultiplier = widthMultiplier;
        this.heightMultiplier = heightMultiplier;
    }

    /** Valor del byte {@code n} para {@code GS ! n}. */
    public int toByte() {
        return ((widthMultiplier - 1) << 4) | (heightMultiplier - 1);
    }
}
