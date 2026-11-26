package com.example.impresorabt.printer;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresPermission;

import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Conexión Bluetooth clásica por perfil serie (SPP/RFCOMM), la que usan casi
 * todas las impresoras térmicas portátiles y el puerto COM entrante de Windows.
 * <p>
 * Requiere el permiso {@link Manifest.permission#BLUETOOTH_CONNECT} concedido.
 */
public class BluetoothSppConnection implements PrinterConnection {

    private static final String TAG = "BtSpp";

    /** UUID estándar del Serial Port Profile. */
    public static final UUID SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");

    /** Hilo daemon compartido para los temporizadores de timeout. */
    private static final ScheduledExecutorService TIMEOUTS = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "bt-connect-timeout");
        t.setDaemon(true);
        return t;
    });

    private final BluetoothDevice device;
    private final int connectTimeoutMs;
    private final String name;

    @Nullable
    private volatile BluetoothSocket socket;
    @Nullable
    private volatile OutputStream out;

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    public BluetoothSppConnection(@NonNull BluetoothDevice device, int connectTimeoutMs) {
        this.device = device;
        this.connectTimeoutMs = connectTimeoutMs;
        String n = device.getName();
        this.name = (n != null ? n : "?") + " (" + device.getAddress() + ")";
    }

    @NonNull
    @Override
    public String getName() {
        return name;
    }

    @SuppressLint("MissingPermission") // Verificado por el llamador (@RequiresPermission en el constructor).
    @Override
    public void connect() throws PrinterException {
        disconnect();
        BluetoothSocket s;
        try {
            s = device.createRfcommSocketToServiceRecord(SPP_UUID);
            connectWithTimeout(s);
        } catch (IOException first) {
            // Respaldo: algunos dispositivos (y el COM entrante de Windows) no
            // responden bien al SDP; conectar directo al canal RFCOMM 1.
            Log.w(TAG, "Fallo con SDP, probando canal 1", first);
            try {
                s = createChannelSocket(1);
                connectWithTimeout(s);
            } catch (Exception second) {
                throw new PrinterException("No se pudo conectar a " + name + ": " + first.getMessage(), first);
            }
        } catch (SecurityException e) {
            throw new PrinterException("Falta el permiso BLUETOOTH_CONNECT", e);
        }
        try {
            out = s.getOutputStream();
            socket = s;
        } catch (IOException e) {
            closeQuietly(s);
            throw new PrinterException("No se pudo abrir el flujo de salida", e);
        }
    }

    /**
     * {@link BluetoothSocket#connect()} no tiene timeout propio; si tarda demasiado
     * cerramos el socket desde otro hilo, lo que hace que connect() lance IOException.
     */
    @SuppressLint("MissingPermission")
    private void connectWithTimeout(BluetoothSocket s) throws IOException {
        AtomicBoolean timedOut = new AtomicBoolean(false);
        ScheduledFuture<?> watchdog = TIMEOUTS.schedule(() -> {
            timedOut.set(true);
            closeQuietly(s);
        }, connectTimeoutMs, TimeUnit.MILLISECONDS);
        try {
            s.connect();
        } catch (IOException e) {
            closeQuietly(s);
            if (timedOut.get()) {
                throw new IOException("Tiempo de conexión agotado (" + connectTimeoutMs + " ms)", e);
            }
            throw e;
        } finally {
            watchdog.cancel(false);
        }
    }

    /** API oculta {@code createRfcommSocket(int)}; accesible por reflexión (lista gris). */
    private BluetoothSocket createChannelSocket(int channel) throws Exception {
        Method m = device.getClass().getMethod("createRfcommSocket", int.class);
        return (BluetoothSocket) m.invoke(device, channel);
    }

    @Override
    public void write(@NonNull byte[] data) throws PrinterException {
        OutputStream o = out;
        if (o == null) throw new PrinterException("No hay conexión");
        try {
            o.write(data);
            o.flush();
        } catch (IOException e) {
            disconnect();
            throw new PrinterException("Se perdió la conexión: " + e.getMessage(), e);
        }
    }

    @Override
    public void disconnect() {
        OutputStream o = out;
        out = null;
        if (o != null) {
            try {
                o.close();
            } catch (IOException ignored) {
            }
        }
        BluetoothSocket s = socket;
        socket = null;
        closeQuietly(s);
    }

    @Override
    public boolean isConnected() {
        BluetoothSocket s = socket;
        return s != null && s.isConnected();
    }

    private static void closeQuietly(@Nullable BluetoothSocket s) {
        if (s == null) return;
        try {
            s.close();
        } catch (IOException ignored) {
        }
    }
}
