package com.example.impresorabt.printer;

/** Error de comunicación con la impresora (conexión, escritura, timeout). */
public class PrinterException extends Exception {

    public PrinterException(String message) {
        super(message);
    }

    public PrinterException(String message, Throwable cause) {
        super(message, cause);
    }
}
