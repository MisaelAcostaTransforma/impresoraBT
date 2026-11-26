package com.example.impresorabt.printer;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Orquesta la comunicación con la impresora en <b>un solo hilo de fondo</b>.
 * <p>
 * Por qué un único hilo: conexión, escrituras y desconexión quedan serializadas,
 * así nunca se intercalan dos trabajos en el socket ni hay condiciones de carrera
 * sobre {@link #connection}. Los resultados se entregan en {@code callbackExecutor}
 * (el hilo principal en la app; directo en pruebas).
 */
public class PrinterManager {

    public interface Callback<T> {
        void onSuccess(T result);

        void onError(@NonNull PrinterException error);
    }

    /** Avance de impresión: bytes enviados de un total. */
    public interface ProgressListener {
        void onProgress(int sent, int total);
    }

    /** Abstracción de Thread.sleep para pruebas. */
    public interface Sleeper {
        void sleep(long ms) throws InterruptedException;
    }

    private final ExecutorService worker;
    private final Executor callbackExecutor;
    private final Sleeper sleeper;

    /** Solo se lee/escribe desde {@link #worker}. */
    @Nullable
    private PrinterConnection connection;

    public PrinterManager(@NonNull Executor callbackExecutor) {
        this(Executors.newSingleThreadExecutor(r -> new Thread(r, "printer-worker")),
                callbackExecutor, Thread::sleep);
    }

    public PrinterManager(@NonNull ExecutorService worker, @NonNull Executor callbackExecutor,
                          @NonNull Sleeper sleeper) {
        this.worker = worker;
        this.callbackExecutor = callbackExecutor;
        this.sleeper = sleeper;
    }

    /** Cierra cualquier conexión previa y conecta la nueva. */
    public void connect(@NonNull PrinterConnection newConnection, @NonNull Callback<String> cb) {
        worker.execute(() -> {
            if (connection != null) {
                connection.disconnect();
                connection = null;
            }
            try {
                newConnection.connect();
                connection = newConnection;
                deliverSuccess(cb, newConnection.getName());
            } catch (PrinterException e) {
                newConnection.disconnect();
                deliverError(cb, e);
            }
        });
    }

    /**
     * Envía los bytes partidos en bloques de {@code chunkSize} con una pausa de
     * {@code chunkDelayMs} entre ellos. Las impresoras portátiles tienen buffers
     * pequeños; mandar todo de golpe suele perder datos en imágenes grandes.
     */
    public void print(@NonNull byte[] data, int chunkSize, int chunkDelayMs,
                      @Nullable ProgressListener progress, @NonNull Callback<Integer> cb) {
        final byte[] copy = data.clone();
        worker.execute(() -> {
            PrinterConnection c = connection;
            if (c == null || !c.isConnected()) {
                deliverError(cb, new PrinterException("No hay conexión con la impresora"));
                return;
            }
            try {
                writeChunked(c, copy, chunkSize, chunkDelayMs, progress);
                deliverSuccess(cb, copy.length);
            } catch (PrinterException e) {
                c.disconnect();
                connection = null;
                deliverError(cb, e);
            }
        });
    }

    public void disconnect(@Nullable Callback<Void> cb) {
        worker.execute(() -> {
            if (connection != null) {
                connection.disconnect();
                connection = null;
            }
            if (cb != null) deliverSuccess(cb, null);
        });
    }

    /** Desconecta y detiene el hilo. Llamar desde ViewModel.onCleared(). */
    public void shutdown() {
        worker.execute(() -> {
            if (connection != null) {
                connection.disconnect();
                connection = null;
            }
        });
        worker.shutdown();
    }

    void writeChunked(@NonNull PrinterConnection c, @NonNull byte[] data, int chunkSize,
                      int chunkDelayMs, @Nullable ProgressListener progress) throws PrinterException {
        if (chunkSize <= 0) throw new IllegalArgumentException("chunkSize <= 0");
        for (int offset = 0; offset < data.length; offset += chunkSize) {
            int len = Math.min(chunkSize, data.length - offset);
            byte[] chunk = new byte[len];
            System.arraycopy(data, offset, chunk, 0, len);
            c.write(chunk);
            if (progress != null) {
                final int sent = offset + len;
                callbackExecutor.execute(() -> progress.onProgress(sent, data.length));
            }
            boolean last = offset + len >= data.length;
            if (!last && chunkDelayMs > 0) {
                try {
                    sleeper.sleep(chunkDelayMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new PrinterException("Impresión interrumpida", e);
                }
            }
        }
    }

    private <T> void deliverSuccess(Callback<T> cb, T result) {
        callbackExecutor.execute(() -> cb.onSuccess(result));
    }

    private <T> void deliverError(Callback<T> cb, PrinterException e) {
        callbackExecutor.execute(() -> cb.onError(e));
    }
}
