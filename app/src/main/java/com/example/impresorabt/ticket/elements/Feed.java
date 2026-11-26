package com.example.impresorabt.ticket.elements;

import androidx.annotation.NonNull;

import com.example.impresorabt.config.PrinterConfig;
import com.example.impresorabt.escpos.EscPosCommands;
import com.example.impresorabt.ticket.TicketElement;

/** Avanza n líneas de papel ({@code ESC d n}). */
public final class Feed implements TicketElement {

    private final int lines;

    public Feed(int lines) {
        if (lines < 0 || lines > 255) throw new IllegalArgumentException("lines fuera de rango: " + lines);
        this.lines = lines;
    }

    @NonNull
    @Override
    public byte[] encode(@NonNull PrinterConfig config) {
        return EscPosCommands.feedLines(lines);
    }
}
