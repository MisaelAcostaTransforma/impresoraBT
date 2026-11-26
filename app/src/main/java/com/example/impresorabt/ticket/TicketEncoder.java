package com.example.impresorabt.ticket;

import androidx.annotation.NonNull;

import com.example.impresorabt.config.PrinterConfig;
import com.example.impresorabt.escpos.EscPosCommands;
import com.example.impresorabt.ticket.elements.Cut;

import java.io.ByteArrayOutputStream;
import java.util.List;

/**
 * Convierte un {@link Ticket} en el flujo de bytes final:
 * {@code ESC @} + {@code ESC t página} + elementos + (corte automático si aplica).
 */
public final class TicketEncoder {

    private TicketEncoder() {
    }

    @NonNull
    public static byte[] encode(@NonNull Ticket ticket, @NonNull PrinterConfig config) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        write(out, EscPosCommands.init());
        write(out, EscPosCommands.codePage(config.getCodePage()));

        List<TicketElement> elements = ticket.getElements();
        for (TicketElement e : elements) {
            write(out, e.encode(config));
        }

        boolean endsWithCut = !elements.isEmpty() && elements.get(elements.size() - 1) instanceof Cut;
        if (config.isAutoCut() && !endsWithCut) {
            write(out, new Cut().encode(config));
        }
        return out.toByteArray();
    }

    private static void write(ByteArrayOutputStream out, byte[] data) {
        out.write(data, 0, data.length);
    }
}
