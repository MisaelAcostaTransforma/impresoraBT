package com.example.impresorabt.printer;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public class PrinterManagerTest {

    /** Conexión falsa que registra cada write(). */
    static class FakePrinterConnection implements PrinterConnection {
        final List<byte[]> writes = new ArrayList<>();
        boolean connected;
        PrinterException failOnConnect;
        int failOnWriteNumber = -1;

        @NonNull
        @Override
        public String getName() { return "fake"; }

        @Override
        public void connect() throws PrinterException {
            if (failOnConnect != null) throw failOnConnect;
            connected = true;
        }

        @Override
        public void write(@NonNull byte[] data) throws PrinterException {
            if (writes.size() == failOnWriteNumber) throw new PrinterException("boom");
            writes.add(data);
        }

        @Override
        public void disconnect() { connected = false; }

        @Override
        public boolean isConnected() { return connected; }

        byte[] allWritten() {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            for (byte[] w : writes) o.write(w, 0, w.length);
            return o.toByteArray();
        }
    }

    /** Callback que permite esperar el resultado. */
    static class Result<T> implements PrinterManager.Callback<T> {
        final CountDownLatch latch = new CountDownLatch(1);
        final AtomicReference<T> value = new AtomicReference<>();
        final AtomicReference<PrinterException> error = new AtomicReference<>();

        @Override
        public void onSuccess(T result) { value.set(result); latch.countDown(); }

        @Override
        public void onError(@NonNull PrinterException e) { error.set(e); latch.countDown(); }

        Result<T> await() throws InterruptedException {
            assertTrue("timeout esperando callback", latch.await(2, TimeUnit.SECONDS));
            return this;
        }
    }

    private ExecutorService worker;
    private List<Long> sleeps;
    private PrinterManager manager;

    @Before
    public void setUp() {
        worker = Executors.newSingleThreadExecutor();
        sleeps = new ArrayList<>();
        manager = new PrinterManager(worker, Runnable::run, ms -> sleeps.add(ms));
    }

    @After
    public void tearDown() {
        manager.shutdown();
    }

    private static byte[] data(int n) {
        byte[] d = new byte[n];
        for (int i = 0; i < n; i++) d[i] = (byte) i;
        return d;
    }

    @Test
    public void printsInChunksInOrder() throws Exception {
        FakePrinterConnection c = new FakePrinterConnection();
        Result<String> connected = new Result<>();
        manager.connect(c, connected);
        assertEquals("fake", connected.await().value.get());

        byte[] payload = data(1000);
        Result<Integer> printed = new Result<>();
        manager.print(payload, 300, 15, null, printed);
        assertEquals(Integer.valueOf(1000), printed.await().value.get());

        assertEquals(4, c.writes.size());
        assertEquals(300, c.writes.get(0).length);
        assertEquals(100, c.writes.get(3).length);
        assertArrayEquals(payload, c.allWritten());
        // Pausa entre bloques, no después del último.
        assertEquals(3, sleeps.size());
        assertEquals(Long.valueOf(15), sleeps.get(0));
    }

    @Test
    public void printWithoutConnectionFails() throws Exception {
        Result<Integer> r = new Result<>();
        manager.print(data(10), 512, 0, null, r);
        assertNotNull(r.await().error.get());
        assertNull(r.value.get());
    }

    @Test
    public void connectErrorIsPropagated() throws Exception {
        FakePrinterConnection c = new FakePrinterConnection();
        c.failOnConnect = new PrinterException("sin respuesta");
        Result<String> r = new Result<>();
        manager.connect(c, r);
        assertEquals("sin respuesta", r.await().error.get().getMessage());
    }

    @Test
    public void writeErrorDisconnects() throws Exception {
        FakePrinterConnection c = new FakePrinterConnection();
        Result<String> connected = new Result<>();
        manager.connect(c, connected);
        connected.await();

        c.failOnWriteNumber = 1;
        Result<Integer> r = new Result<>();
        manager.print(data(100), 50, 0, null, r);
        assertNotNull(r.await().error.get());
        assertFalse(c.isConnected());

        // Tras el error ya no hay conexión.
        Result<Integer> again = new Result<>();
        manager.print(data(1), 50, 0, null, again);
        assertNotNull(again.await().error.get());
    }

    @Test
    public void reportsProgress() throws Exception {
        FakePrinterConnection c = new FakePrinterConnection();
        Result<String> connected = new Result<>();
        manager.connect(c, connected);
        connected.await();

        List<Integer> progress = new ArrayList<>();
        Result<Integer> r = new Result<>();
        manager.print(data(25), 10, 0, (sent, total) -> progress.add(sent), r);
        r.await();
        assertEquals(List.of(10, 20, 25), progress);
    }
}
