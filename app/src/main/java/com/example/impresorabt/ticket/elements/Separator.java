package com.example.impresorabt.ticket.elements;

import androidx.annotation.NonNull;

import com.example.impresorabt.config.PrinterConfig;
import com.example.impresorabt.escpos.EscPosCommands;
import com.example.impresorabt.ticket.TextStyle;
import com.example.impresorabt.ticket.TicketElement;

import java.util.Arrays;

/** Línea completa de un carácter (por defecto '-') al ancho del papel. */
public final class Separator implements TicketElement {

    private final char character;

    public Separator(char character) {
        this.character = character;
    }

    @NonNull
    @Override
    public byte[] encode(@NonNull PrinterConfig config) {
        char[] line = new char[config.getCharsPerLine()];
        Arrays.fill(line, character);
        return EscPosCommands.concat(
                TextStyle.DEFAULT.encode(),
                new String(line).getBytes(config.getCharset()),
                EscPosCommands.lineFeed());
    }
}
