package com.example.impresorabt.escpos;

/** Alineación de texto e imágenes ({@code ESC a n}). */
public enum Alignment {
    LEFT(0),
    CENTER(1),
    RIGHT(2);

    public final int value;

    Alignment(int value) {
        this.value = value;
    }
}
