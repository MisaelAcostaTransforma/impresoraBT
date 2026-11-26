package com.example.impresorabt.escpos;

/**
 * Comandos ESC/POS crudos. Cada método regresa un arreglo nuevo para que
 * nadie pueda modificar una constante compartida.
 * <p>
 * Referencia: Epson ESC/POS Command Reference (subset común en impresoras
 * térmicas portátiles de 58/80 mm).
 */
public final class EscPosCommands {

    public static final byte ESC = 0x1B;
    public static final byte GS = 0x1D;
    public static final byte LF = 0x0A;

    private EscPosCommands() {
    }

    /** {@code ESC @} — Inicializa la impresora (borra buffer y formatos). */
    public static byte[] init() {
        return new byte[]{ESC, '@'};
    }

    /** {@code LF} — Imprime el buffer y avanza una línea. */
    public static byte[] lineFeed() {
        return new byte[]{LF};
    }

    /** {@code ESC a n} — Alineación. */
    public static byte[] align(Alignment alignment) {
        return new byte[]{ESC, 'a', (byte) alignment.value};
    }

    /** {@code ESC E n} — Negrita on/off. */
    public static byte[] bold(boolean on) {
        return new byte[]{ESC, 'E', (byte) (on ? 1 : 0)};
    }

    /** {@code ESC - n} — Subrayado: 0 = off, 1 = 1 punto, 2 = 2 puntos. */
    public static byte[] underline(int thickness) {
        requireRange("thickness", thickness, 0, 2);
        return new byte[]{ESC, '-', (byte) thickness};
    }

    /** {@code GS ! n} — Tamaño del carácter. */
    public static byte[] size(TextSize size) {
        return new byte[]{GS, '!', (byte) size.toByte()};
    }

    /** {@code ESC d n} — Imprime y avanza n líneas. */
    public static byte[] feedLines(int lines) {
        requireRange("lines", lines, 0, 255);
        return new byte[]{ESC, 'd', (byte) lines};
    }

    /** {@code ESC t n} — Selecciona la página de códigos. */
    public static byte[] codePage(int page) {
        requireRange("page", page, 0, 255);
        return new byte[]{ESC, 't', (byte) page};
    }

    /** {@code GS V 66 n} — Avanza n puntos y hace corte parcial. */
    public static byte[] cut(int feedDots) {
        requireRange("feedDots", feedDots, 0, 255);
        return new byte[]{GS, 'V', 66, (byte) feedDots};
    }

    /** Restablece formato: alineación izquierda, sin negrita/subrayado, tamaño normal. */
    public static byte[] resetFormat() {
        return concat(align(Alignment.LEFT), bold(false), underline(0), size(TextSize.NORMAL));
    }

    public static byte[] concat(byte[]... parts) {
        int total = 0;
        for (byte[] p : parts) total += p.length;
        byte[] out = new byte[total];
        int pos = 0;
        for (byte[] p : parts) {
            System.arraycopy(p, 0, out, pos, p.length);
            pos += p.length;
        }
        return out;
    }

    static void requireRange(String name, int v, int min, int max) {
        if (v < min || v > max) {
            throw new IllegalArgumentException(name + " fuera de rango [" + min + ", " + max + "]: " + v);
        }
    }
}
