package com.example.impresorabt.config;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

/**
 * Persiste {@link PrinterConfig} en SharedPreferences.
 * Si un valor guardado es inválido se regresa a los valores por defecto.
 */
public class PrinterConfigRepository {

    private static final String PREFS = "printer_config";
    private static final String K_PAPER = "paper_width";
    private static final String K_CHARSET = "charset";
    private static final String K_CODE_PAGE = "code_page";
    private static final String K_CHUNK_SIZE = "chunk_size";
    private static final String K_CHUNK_DELAY = "chunk_delay_ms";
    private static final String K_FEED = "feed_before_cut";
    private static final String K_AUTO_CUT = "auto_cut";
    private static final String K_TIMEOUT = "connect_timeout_ms";
    private static final String K_LAST_DEVICE = "last_device";

    private final SharedPreferences prefs;

    public PrinterConfigRepository(@NonNull Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    @NonNull
    public PrinterConfig load() {
        try {
            return new PrinterConfig.Builder()
                    .paperWidth(PaperWidth.valueOf(
                            prefs.getString(K_PAPER, PrinterConfig.DEFAULT_PAPER.name())))
                    .charsetName(prefs.getString(K_CHARSET, PrinterConfig.DEFAULT_CHARSET))
                    .codePage(prefs.getInt(K_CODE_PAGE, PrinterConfig.DEFAULT_CODE_PAGE))
                    .chunkSize(prefs.getInt(K_CHUNK_SIZE, PrinterConfig.DEFAULT_CHUNK_SIZE))
                    .chunkDelayMs(prefs.getInt(K_CHUNK_DELAY, PrinterConfig.DEFAULT_CHUNK_DELAY_MS))
                    .feedLinesBeforeCut(prefs.getInt(K_FEED, PrinterConfig.DEFAULT_FEED_BEFORE_CUT))
                    .autoCut(prefs.getBoolean(K_AUTO_CUT, PrinterConfig.DEFAULT_AUTO_CUT))
                    .connectTimeoutMs(prefs.getInt(K_TIMEOUT, PrinterConfig.DEFAULT_CONNECT_TIMEOUT_MS))
                    .lastDeviceAddress(prefs.getString(K_LAST_DEVICE, null))
                    .build();
        } catch (IllegalArgumentException e) {
            return PrinterConfig.defaults();
        }
    }

    public void save(@NonNull PrinterConfig c) {
        prefs.edit()
                .putString(K_PAPER, c.getPaperWidth().name())
                .putString(K_CHARSET, c.getCharsetName())
                .putInt(K_CODE_PAGE, c.getCodePage())
                .putInt(K_CHUNK_SIZE, c.getChunkSize())
                .putInt(K_CHUNK_DELAY, c.getChunkDelayMs())
                .putInt(K_FEED, c.getFeedLinesBeforeCut())
                .putBoolean(K_AUTO_CUT, c.isAutoCut())
                .putInt(K_TIMEOUT, c.getConnectTimeoutMs())
                .putString(K_LAST_DEVICE, c.getLastDeviceAddress())
                .apply();
    }
}
