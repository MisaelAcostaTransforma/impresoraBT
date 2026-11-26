package com.example.impresorabt.ticket;

import androidx.annotation.NonNull;

import com.example.impresorabt.escpos.Alignment;
import com.example.impresorabt.escpos.EscPosCommands;
import com.example.impresorabt.escpos.TextSize;

import java.util.Objects;

/**
 * Estilo inmutable de una línea. Cada línea emite su estilo completo, así el
 * resultado no depende del estado previo de la impresora.
 */
public final class TextStyle {

    public static final TextStyle DEFAULT =
            new TextStyle(Alignment.LEFT, false, false, TextSize.NORMAL);

    public final Alignment alignment;
    public final boolean bold;
    public final boolean underline;
    public final TextSize size;

    public TextStyle(@NonNull Alignment alignment, boolean bold, boolean underline, @NonNull TextSize size) {
        this.alignment = Objects.requireNonNull(alignment);
        this.bold = bold;
        this.underline = underline;
        this.size = Objects.requireNonNull(size);
    }

    public TextStyle withAlignment(@NonNull Alignment a) { return new TextStyle(a, bold, underline, size); }

    public TextStyle withBold(boolean b) { return new TextStyle(alignment, b, underline, size); }

    public TextStyle withUnderline(boolean u) { return new TextStyle(alignment, bold, u, size); }

    public TextStyle withSize(@NonNull TextSize s) { return new TextStyle(alignment, bold, underline, s); }

    /** Comandos ESC/POS que aplican este estilo. */
    @NonNull
    public byte[] encode() {
        return EscPosCommands.concat(
                EscPosCommands.align(alignment),
                EscPosCommands.bold(bold),
                EscPosCommands.underline(underline ? 1 : 0),
                EscPosCommands.size(size));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TextStyle)) return false;
        TextStyle t = (TextStyle) o;
        return bold == t.bold && underline == t.underline && alignment == t.alignment && size == t.size;
    }

    @Override
    public int hashCode() {
        return Objects.hash(alignment, bold, underline, size);
    }
}
