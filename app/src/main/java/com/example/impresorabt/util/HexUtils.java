package com.example.impresorabt.util;

import androidx.annotation.NonNull;

/** Conversión entre texto hexadecimal y bytes. */
public final class HexUtils {

    private static final char[] DIGITS = "0123456789ABCDEF".toCharArray();

    private HexUtils() {
    }

    /**
     * Interpreta texto como "1B 40 0x0A,1d56" → bytes.
     * Acepta espacios, comas, saltos de línea y prefijos {@code 0x}.
     *
     * @throws IllegalArgumentException si hay caracteres no hex o un número impar de dígitos.
     */
    @NonNull
    public static byte[] parse(@NonNull String text) {
        String cleaned = text.replaceAll("(?i)0x", "").replaceAll("[\\s,;:-]", "");
        if (cleaned.length() % 2 != 0) {
            throw new IllegalArgumentException("Número impar de dígitos hex");
        }
        byte[] out = new byte[cleaned.length() / 2];
        for (int i = 0; i < out.length; i++) {
            int hi = Character.digit(cleaned.charAt(i * 2), 16);
            int lo = Character.digit(cleaned.charAt(i * 2 + 1), 16);
            if (hi < 0 || lo < 0) {
                throw new IllegalArgumentException(
                        "Carácter no hex cerca de: " + cleaned.substring(i * 2, i * 2 + 2));
            }
            out[i] = (byte) ((hi << 4) | lo);
        }
        return out;
    }

    /** Bytes → "1B 40 0A". */
    @NonNull
    public static String toHex(@NonNull byte[] data) {
        return toHex(data, Integer.MAX_VALUE);
    }

    /** Igual que {@link #toHex(byte[])} pero trunca tras {@code maxBytes} y añade "… (+N bytes)". */
    @NonNull
    public static String toHex(@NonNull byte[] data, int maxBytes) {
        int n = Math.min(data.length, maxBytes);
        StringBuilder sb = new StringBuilder(n * 3 + 16);
        for (int i = 0; i < n; i++) {
            if (i > 0) sb.append(' ');
            int v = data[i] & 0xFF;
            sb.append(DIGITS[v >> 4]).append(DIGITS[v & 0xF]);
        }
        if (data.length > n) {
            sb.append(" … (+").append(data.length - n).append(" bytes)");
        }
        return sb.toString();
    }
}
