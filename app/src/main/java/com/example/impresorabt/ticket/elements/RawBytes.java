package com.example.impresorabt.ticket.elements;

import androidx.annotation.NonNull;

import com.example.impresorabt.config.PrinterConfig;
import com.example.impresorabt.ticket.TicketElement;

/** Bytes arbitrarios enviados tal cual (comandos no soportados por el builder). */
public final class RawBytes implements TicketElement {

    private final byte[] data;

    public RawBytes(@NonNull byte[] data) {
        this.data = data.clone();
    }

    @NonNull
    @Override
    public byte[] encode(@NonNull PrinterConfig config) {
        return data.clone();
    }
}
