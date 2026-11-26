package com.example.impresorabt.ticket;

import androidx.annotation.NonNull;

import com.example.impresorabt.escpos.Alignment;
import com.example.impresorabt.escpos.TextSize;

/** Tickets de ejemplo para probar todos los formatos. */
public final class SampleTickets {

    private SampleTickets() {
    }

    @NonNull
    public static Ticket demo() {
        return new TicketBuilder()
                .align(Alignment.CENTER).bold(true).size(TextSize.DOUBLE).text("TIENDA DEMO")
                .resetStyle().align(Alignment.CENTER).text("Av. Siempre Viva 742\nTel. 555-123-4567")
                .resetStyle()
                .separator('=')
                .text("Ticket: 000123")
                .text("Fecha:  25/11/2026 10:30")
                .separator()
                .keyValue("2 x Cafe americano", "$70.00")
                .keyValue("1 x Pan dulce", "$25.00")
                .keyValue("1 x Jugo de naranja", "$35.00")
                .separator()
                .bold(true).keyValue("TOTAL", "$130.00")
                .resetStyle()
                .keyValue("Efectivo", "$200.00")
                .keyValue("Cambio", "$70.00")
                .separator()
                .text("Izquierda")
                .align(Alignment.CENTER).text("Centro")
                .align(Alignment.RIGHT).text("Derecha")
                .resetStyle()
                .underline(true).text("Subrayado")
                .resetStyle()
                .size(TextSize.DOUBLE_HEIGHT).text("Doble alto")
                .size(TextSize.DOUBLE_WIDTH).text("Doble ancho")
                .resetStyle()
                .emptyLine()
                .align(Alignment.CENTER).text("Gracias por su compra")
                .cut()
                .build();
    }

    /** Ticket de una sola línea con el estilo indicado (para la sección "Texto y formato"). */
    @NonNull
    public static Ticket text(@NonNull String text, @NonNull TextStyle style) {
        return new TicketBuilder().style(style).text(text).build();
    }
}
