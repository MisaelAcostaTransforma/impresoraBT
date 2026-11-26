package com.example.impresorabt.ticket.elements;

import androidx.annotation.NonNull;

import com.example.impresorabt.config.PrinterConfig;
import com.example.impresorabt.escpos.Alignment;
import com.example.impresorabt.escpos.EscPosCommands;
import com.example.impresorabt.escpos.MonochromeImage;
import com.example.impresorabt.escpos.RasterEncoder;
import com.example.impresorabt.ticket.TicketElement;

import java.util.Objects;

/** Imagen raster ({@code GS v 0}) con alineación. */
public final class Image implements TicketElement {

    private final MonochromeImage image;
    private final Alignment alignment;

    public Image(@NonNull MonochromeImage image, @NonNull Alignment alignment) {
        this.image = Objects.requireNonNull(image);
        this.alignment = Objects.requireNonNull(alignment);
    }

    /**
     * @throws IllegalArgumentException si la imagen es más ancha que el papel configurado.
     */
    @NonNull
    @Override
    public byte[] encode(@NonNull PrinterConfig config) {
        if (image.getWidth() > config.getDotsPerLine()) {
            throw new IllegalArgumentException("La imagen mide " + image.getWidth()
                    + " px y el papel admite " + config.getDotsPerLine() + " px");
        }
        return EscPosCommands.concat(
                EscPosCommands.align(alignment),
                RasterEncoder.encode(image),
                EscPosCommands.align(Alignment.LEFT));
    }
}
