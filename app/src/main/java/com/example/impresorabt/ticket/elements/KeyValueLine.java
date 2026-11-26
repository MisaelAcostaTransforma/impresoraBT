package com.example.impresorabt.ticket.elements;

import androidx.annotation.NonNull;

import com.example.impresorabt.config.PrinterConfig;
import com.example.impresorabt.escpos.Alignment;
import com.example.impresorabt.escpos.EscPosCommands;
import com.example.impresorabt.ticket.TextStyle;
import com.example.impresorabt.ticket.TicketElement;

import java.util.Objects;

/**
 * Línea "clave ..... valor": la clave a la izquierda y el valor a la derecha,
 * rellenando con espacios hasta el ancho de columnas del papel (considerando
 * el multiplicador de ancho del tamaño de letra). Si no cabe, se trunca la clave.
 */
public final class KeyValueLine implements TicketElement {

    private final String key;
    private final String value;
    private final TextStyle style;

    public KeyValueLine(@NonNull String key, @NonNull String value, @NonNull TextStyle style) {
        this.key = Objects.requireNonNull(key);
        this.value = Objects.requireNonNull(value);
        this.style = Objects.requireNonNull(style).withAlignment(Alignment.LEFT);
    }

    /** Texto justificado sin comandos; público para pruebas. */
    @NonNull
    public String format(int columns) {
        if (value.length() >= columns) {
            return value.substring(0, columns);
        }
        int keySpace = columns - value.length() - 1; // al menos un espacio entre ambos
        String k = key.length() > keySpace ? key.substring(0, Math.max(0, keySpace)) : key;
        StringBuilder sb = new StringBuilder(columns);
        sb.append(k);
        while (sb.length() < columns - value.length()) sb.append(' ');
        sb.append(value);
        return sb.toString();
    }

    @NonNull
    @Override
    public byte[] encode(@NonNull PrinterConfig config) {
        int columns = config.getCharsPerLine() / style.size.widthMultiplier;
        return EscPosCommands.concat(
                style.encode(),
                format(columns).getBytes(config.getCharset()),
                EscPosCommands.lineFeed());
    }
}
