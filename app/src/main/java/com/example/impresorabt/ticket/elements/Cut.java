package com.example.impresorabt.ticket.elements;

import androidx.annotation.NonNull;

import com.example.impresorabt.config.PrinterConfig;
import com.example.impresorabt.escpos.EscPosCommands;
import com.example.impresorabt.ticket.TicketElement;

/**
 * Avanza las líneas configuradas (para que el texto pase la cuchilla) y corta.
 * Muchas portátiles no tienen cortador e ignoran {@code GS V}; el avance sí aplica.
 */
public final class Cut implements TicketElement {

    @NonNull
    @Override
    public byte[] encode(@NonNull PrinterConfig config) {
        return EscPosCommands.concat(
                EscPosCommands.feedLines(config.getFeedLinesBeforeCut()),
                EscPosCommands.cut(0));
    }
}
