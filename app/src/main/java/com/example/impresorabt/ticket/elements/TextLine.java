package com.example.impresorabt.ticket.elements;

import androidx.annotation.NonNull;

import com.example.impresorabt.config.PrinterConfig;
import com.example.impresorabt.escpos.EscPosCommands;
import com.example.impresorabt.ticket.TextStyle;
import com.example.impresorabt.ticket.TicketElement;

import java.util.Objects;

/** Una línea de texto con estilo, terminada en LF. */
public final class TextLine implements TicketElement {

    private final String text;
    private final TextStyle style;

    public TextLine(@NonNull String text, @NonNull TextStyle style) {
        this.text = Objects.requireNonNull(text);
        this.style = Objects.requireNonNull(style);
    }

    @NonNull
    @Override
    public byte[] encode(@NonNull PrinterConfig config) {
        return EscPosCommands.concat(
                style.encode(),
                text.getBytes(config.getCharset()),
                EscPosCommands.lineFeed());
    }
}
