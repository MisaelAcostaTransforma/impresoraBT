package com.example.impresorabt.ui;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Application;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.impresorabt.config.PrinterConfig;
import com.example.impresorabt.config.PrinterConfigRepository;
import com.example.impresorabt.escpos.Alignment;
import com.example.impresorabt.escpos.BitmapConverter;
import com.example.impresorabt.escpos.MonochromeImage;
import com.example.impresorabt.printer.BluetoothSppConnection;
import com.example.impresorabt.printer.PrinterException;
import com.example.impresorabt.printer.PrinterManager;
import com.example.impresorabt.ticket.SampleTickets;
import com.example.impresorabt.ticket.TextStyle;
import com.example.impresorabt.ticket.Ticket;
import com.example.impresorabt.ticket.TicketBuilder;
import com.example.impresorabt.ticket.TicketEncoder;
import com.example.impresorabt.util.HexUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Estado de la pantalla principal. Sobrevive a rotaciones, así la conexión
 * Bluetooth no se pierde al girar el teléfono. Toda la E/S va en hilos de fondo.
 */
public class MainViewModel extends AndroidViewModel {

    private static final int MAX_LOG_LINES = 300;
    private static final int LOG_HEX_PREVIEW_BYTES = 64;

    private final PrinterConfigRepository configRepository;
    private final PrinterManager printerManager;
    /** Hilo para decodificar/convertir imágenes sin bloquear la UI. */
    private final ExecutorService imageExecutor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<ConnectionState> state = new MutableLiveData<>(ConnectionState.DISCONNECTED);
    private final MutableLiveData<PrinterConfig> config = new MutableLiveData<>();
    private final MutableLiveData<List<String>> log = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<MonochromeImage> image = new MutableLiveData<>();
    private final MutableLiveData<String> connectedName = new MutableLiveData<>();

    private final List<String> logLines = new ArrayList<>();
    @Nullable
    private Bitmap originalImage;

    public MainViewModel(@NonNull Application app) {
        super(app);
        configRepository = new PrinterConfigRepository(app);
        printerManager = new PrinterManager(ContextCompat.getMainExecutor(app));
        config.setValue(configRepository.load());
    }

    // ---- LiveData expuestos ----

    public LiveData<ConnectionState> getState() { return state; }

    public LiveData<PrinterConfig> getConfig() { return config; }

    public LiveData<List<String>> getLog() { return log; }

    public LiveData<MonochromeImage> getImage() { return image; }

    public LiveData<String> getConnectedName() { return connectedName; }

    @NonNull
    private PrinterConfig currentConfig() {
        PrinterConfig c = config.getValue();
        return c != null ? c : PrinterConfig.defaults();
    }

    /** Recarga la configuración (p. ej. al volver de SettingsActivity). */
    public void reloadConfig() {
        PrinterConfig old = currentConfig();
        PrinterConfig fresh = configRepository.load();
        if (!fresh.equals(old)) {
            config.setValue(fresh);
            if (fresh.getPaperWidth() != old.getPaperWidth()) {
                addLog("Ancho de papel: " + fresh.getPaperWidth() + " (" + fresh.getDotsPerLine() + " px)");
                reconvertImage();
            }
        }
    }

    // ---- Bluetooth ----

    public boolean hasBluetoothPermission() {
        return ContextCompat.checkSelfPermission(getApplication(), Manifest.permission.BLUETOOTH_CONNECT)
                == PackageManager.PERMISSION_GRANTED;
    }

    @Nullable
    private BluetoothAdapter adapter() {
        BluetoothManager bm = ContextCompat.getSystemService(getApplication(), BluetoothManager.class);
        return bm != null ? bm.getAdapter() : null;
    }

    public boolean isBluetoothEnabled() {
        BluetoothAdapter a = adapter();
        return a != null && a.isEnabled();
    }

    @SuppressLint("MissingPermission") // comprobado con hasBluetoothPermission()
    @NonNull
    public List<DeviceItem> getPairedDevices() {
        List<DeviceItem> items = new ArrayList<>();
        BluetoothAdapter a = adapter();
        if (a == null || !a.isEnabled() || !hasBluetoothPermission()) return items;
        Set<BluetoothDevice> bonded = a.getBondedDevices();
        if (bonded == null) return items;
        for (BluetoothDevice d : bonded) {
            String n = d.getName();
            items.add(new DeviceItem(n != null ? n : "Sin nombre", d.getAddress()));
        }
        return items;
    }

    @SuppressLint("MissingPermission")
    public void connect(@NonNull DeviceItem item) {
        if (!hasBluetoothPermission()) {
            addLog("✗ Falta el permiso BLUETOOTH_CONNECT");
            return;
        }
        BluetoothAdapter a = adapter();
        if (a == null || !a.isEnabled()) {
            addLog("✗ Bluetooth apagado");
            return;
        }
        BluetoothDevice device;
        try {
            device = a.getRemoteDevice(item.address);
        } catch (IllegalArgumentException e) {
            addLog("✗ Dirección inválida: " + item.address);
            return;
        }
        PrinterConfig cfg = currentConfig();
        state.setValue(ConnectionState.CONNECTING);
        addLog("Conectando a " + item + "…");

        printerManager.connect(new BluetoothSppConnection(device, cfg.getConnectTimeoutMs()),
                new PrinterManager.Callback<String>() {
                    @Override
                    public void onSuccess(String name) {
                        state.setValue(ConnectionState.CONNECTED);
                        connectedName.setValue(name);
                        addLog("✓ Conectado a " + name);
                        PrinterConfig updated = currentConfig().toBuilder()
                                .lastDeviceAddress(item.address).build();
                        configRepository.save(updated);
                        config.setValue(updated);
                    }

                    @Override
                    public void onError(@NonNull PrinterException error) {
                        state.setValue(ConnectionState.DISCONNECTED);
                        connectedName.setValue(null);
                        addLog("✗ " + error.getMessage());
                    }
                });
    }

    public void disconnect() {
        printerManager.disconnect(new PrinterManager.Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                state.setValue(ConnectionState.DISCONNECTED);
                connectedName.setValue(null);
                addLog("Desconectado");
            }

            @Override
            public void onError(@NonNull PrinterException error) {
                state.setValue(ConnectionState.DISCONNECTED);
            }
        });
    }

    // ---- Acciones de impresión ----

    public void printText(@NonNull String text, @NonNull TextStyle style) {
        if (text.isEmpty()) {
            addLog("✗ Escribe un texto");
            return;
        }
        printTicket("Texto", SampleTickets.text(text, style));
    }

    public void printSample() {
        printTicket("Ticket de prueba", SampleTickets.demo());
    }

    public void feedAndCut() {
        printTicket("Avanzar + cortar", new TicketBuilder().cut().build());
    }

    public void printImage() {
        MonochromeImage img = image.getValue();
        if (img == null) {
            addLog("✗ Primero elige una imagen");
            return;
        }
        printTicket("Imagen " + img.getWidth() + "x" + img.getHeight(),
                new TicketBuilder().align(Alignment.CENTER).image(img).build());
    }

    /** Envía bytes tal cual, sin ESC @ ni corte automático. */
    public void sendHex(@NonNull String hex) {
        byte[] data;
        try {
            data = HexUtils.parse(hex);
        } catch (IllegalArgumentException e) {
            addLog("✗ Hex inválido: " + e.getMessage());
            return;
        }
        if (data.length == 0) {
            addLog("✗ No hay bytes para enviar");
            return;
        }
        send("Hex libre", data);
    }

    private void printTicket(@NonNull String label, @NonNull Ticket ticket) {
        byte[] data;
        try {
            data = TicketEncoder.encode(ticket, currentConfig());
        } catch (IllegalArgumentException e) {
            addLog("✗ " + e.getMessage());
            return;
        }
        send(label, data);
    }

    private void send(@NonNull String label, @NonNull byte[] data) {
        ConnectionState s = state.getValue();
        if (s == null || !s.canSend()) {
            addLog("✗ No conectado");
            return;
        }
        PrinterConfig cfg = currentConfig();
        state.setValue(ConnectionState.PRINTING);
        addLog("→ " + label + ": " + data.length + " bytes\n  " + HexUtils.toHex(data, LOG_HEX_PREVIEW_BYTES));

        printerManager.print(data, cfg.getChunkSize(), cfg.getChunkDelayMs(), null,
                new PrinterManager.Callback<Integer>() {
                    @Override
                    public void onSuccess(Integer bytes) {
                        state.setValue(ConnectionState.CONNECTED);
                        addLog("✓ Enviados " + bytes + " bytes");
                    }

                    @Override
                    public void onError(@NonNull PrinterException error) {
                        state.setValue(ConnectionState.DISCONNECTED);
                        connectedName.setValue(null);
                        addLog("✗ " + error.getMessage());
                    }
                });
    }

    // ---- Imagen ----

    public void loadImage(@NonNull Uri uri) {
        final int width = currentConfig().getDotsPerLine();
        imageExecutor.execute(() -> {
            try {
                ImageDecoder.Source src = ImageDecoder.createSource(getApplication().getContentResolver(), uri);
                Bitmap bmp = ImageDecoder.decodeBitmap(src, (decoder, info, source) -> {
                    // Software para poder leer píxeles; reducir imágenes enormes para ahorrar memoria.
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    int w = info.getSize().getWidth();
                    int h = info.getSize().getHeight();
                    int maxW = width * 2;
                    if (w > maxW) decoder.setTargetSize(maxW, Math.max(1, h * maxW / w));
                });
                MonochromeImage mono = BitmapConverter.toMonochrome(bmp, width, BitmapConverter.DEFAULT_THRESHOLD);
                synchronized (this) {
                    originalImage = bmp;
                }
                image.postValue(mono);
                postLog("Imagen cargada: " + mono.getWidth() + "x" + mono.getHeight() + " px");
            } catch (Exception e) {
                postLog("✗ No se pudo leer la imagen: " + e.getMessage());
            }
        });
    }

    private void reconvertImage() {
        final int width = currentConfig().getDotsPerLine();
        imageExecutor.execute(() -> {
            Bitmap src;
            synchronized (this) {
                src = originalImage;
            }
            if (src == null) return;
            image.postValue(BitmapConverter.toMonochrome(src, width, BitmapConverter.DEFAULT_THRESHOLD));
        });
    }

    // ---- Log ----

    public void clearLog() {
        logLines.clear();
        log.setValue(Collections.emptyList());
    }

    private void addLog(@NonNull String msg) {
        String time = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
        logLines.add(time + "  " + msg);
        while (logLines.size() > MAX_LOG_LINES) logLines.remove(0);
        log.setValue(new ArrayList<>(logLines));
    }

    private void postLog(@NonNull String msg) {
        ContextCompat.getMainExecutor(getApplication()).execute(() -> addLog(msg));
    }

    @Override
    protected void onCleared() {
        printerManager.shutdown();
        imageExecutor.shutdownNow();
    }
}
