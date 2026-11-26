package com.example.impresorabt.ticket;

import androidx.annotation.NonNull;

import com.example.impresorabt.config.PrinterConfig;

/**
 * Un elemento imprimible del ticket. Se codifica a bytes según la configuración
 * (ancho de papel, charset, etc.), así el mismo ticket sirve para 58 y 80 mm.
 */
public interface TicketElement {

    @NonNull
    byte[] encode(@NonNull PrinterConfig config);
}
