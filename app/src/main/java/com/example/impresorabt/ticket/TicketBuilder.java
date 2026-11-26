package com.example.impresorabt.ticket;

import androidx.annotation.NonNull;

import com.example.impresorabt.escpos.Alignment;
import com.example.impresorabt.escpos.MonochromeImage;
import com.example.impresorabt.escpos.TextSize;
import com.example.impresorabt.ticket.elements.Cut;
import com.example.impresorabt.ticket.elements.Feed;
import com.example.impresorabt.ticket.elements.Image;
import com.example.impresorabt.ticket.elements.KeyValueLine;
import com.example.impresorabt.ticket.elements.RawBytes;
import com.example.impresorabt.ticket.elements.Separator;
import com.example.impresorabt.ticket.elements.TextLine;

import java.util.ArrayList;
import java.util.List;

/**
 * API fluida para armar tickets. Los métodos de estilo (align, bold, ...)
 * afectan a las líneas que se agreguen después.
 *
 * <pre>
 * Ticket t = new TicketBuilder()
 *         .align(Alignment.CENTER).bold(true).size(TextSize.DOUBLE).text("MI TIENDA")
 *         .resetStyle()
 *         .separator()
 *         .keyValue("Total", "$120.00")
 *         .cut()
 *         .build();
 * </pre>
 */
public class TicketBuilder {

    private final List<TicketElement> elements = new ArrayList<>();
    private TextStyle style = TextStyle.DEFAULT;

    public TicketBuilder align(@NonNull Alignment alignment) {
        style = style.withAlignment(alignment);
        return this;
    }

    public TicketBuilder bold(boolean on) {
        style = style.withBold(on);
        return this;
    }

    public TicketBuilder underline(boolean on) {
        style = style.withUnderline(on);
        return this;
    }

    public TicketBuilder size(@NonNull TextSize size) {
        style = style.withSize(size);
        return this;
    }

    public TicketBuilder style(@NonNull TextStyle newStyle) {
        style = newStyle;
        return this;
    }

    public TicketBuilder resetStyle() {
        style = TextStyle.DEFAULT;
        return this;
    }

    /** Agrega texto; cada salto de línea genera una línea independiente. */
    public TicketBuilder text(@NonNull String text) {
        for (String line : text.split("\\r?\\n", -1)) {
            elements.add(new TextLine(line, style));
        }
        return this;
    }

    public TicketBuilder emptyLine() {
        elements.add(new TextLine("", style));
        return this;
    }

    public TicketBuilder keyValue(@NonNull String key, @NonNull String value) {
        elements.add(new KeyValueLine(key, value, style));
        return this;
    }

    public TicketBuilder separator() {
        return separator('-');
    }

    public TicketBuilder separator(char c) {
        elements.add(new Separator(c));
        return this;
    }

    public TicketBuilder image(@NonNull MonochromeImage image) {
        elements.add(new Image(image, style.alignment));
        return this;
    }

    public TicketBuilder feed(int lines) {
        elements.add(new Feed(lines));
        return this;
    }

    public TicketBuilder cut() {
        elements.add(new Cut());
        return this;
    }

    public TicketBuilder raw(@NonNull byte[] data) {
        elements.add(new RawBytes(data));
        return this;
    }

    public TicketBuilder add(@NonNull TicketElement element) {
        elements.add(element);
        return this;
    }

    @NonNull
    public Ticket build() {
        return new Ticket(elements);
    }
}
