package com.example.impresorabt.printer;

import androidx.annotation.NonNull;

/**
 * Transporte hacia la impresora. Las operaciones son <b>bloqueantes</b>:
 * {@link PrinterManager} se encarga de llamarlas en un hilo de fondo.
 * <p>
 * Implementaciones: {@link BluetoothSppConnection}. Se podrían agregar TCP (puerto 9100) o USB
 * sin cambiar el resto de la app.
 */
public interface PrinterConnection {

    /** Nombre legible para la UI/log. */
    @NonNull
    String getName();

    void connect() throws PrinterException;

    void write(@NonNull byte[] data) throws PrinterException;

    /** Cierra la conexión. No lanza excepciones; es seguro llamarlo varias veces. */
    void disconnect();

    boolean isConnected();
}
