package com.example.impresorabt.config;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.nio.charset.Charset;
import java.util.Objects;

/**
 * Configuración inmutable de la impresora. Se crea con {@link Builder}
 * y se modifica con {@link #toBuilder()}.
 */
public final class PrinterConfig {

    /** Valores por defecto razonables para una impresora portátil de 58 mm. */
    public static final PaperWidth DEFAULT_PAPER = PaperWidth.MM_58;
    /** CP437 incluye á é í ó ú ñ ¿ ¡; si el runtime no lo trae, se usa ASCII. */
    public static final String DEFAULT_CHARSET =
            Charset.isSupported("CP437") ? "CP437" : "US-ASCII";
    public static final int DEFAULT_CODE_PAGE = 0;          // ESC t 0 = PC437
    public static final int DEFAULT_CHUNK_SIZE = 512;
    public static final int DEFAULT_CHUNK_DELAY_MS = 20;
    public static final int DEFAULT_FEED_BEFORE_CUT = 3;
    public static final boolean DEFAULT_AUTO_CUT = true;
    public static final int DEFAULT_CONNECT_TIMEOUT_MS = 10_000;

    private final PaperWidth paperWidth;
    private final String charsetName;
    private final int codePage;
    private final int chunkSize;
    private final int chunkDelayMs;
    private final int feedLinesBeforeCut;
    private final boolean autoCut;
    private final int connectTimeoutMs;
    @Nullable
    private final String lastDeviceAddress;

    private PrinterConfig(Builder b) {
        this.paperWidth = b.paperWidth;
        this.charsetName = b.charsetName;
        this.codePage = b.codePage;
        this.chunkSize = b.chunkSize;
        this.chunkDelayMs = b.chunkDelayMs;
        this.feedLinesBeforeCut = b.feedLinesBeforeCut;
        this.autoCut = b.autoCut;
        this.connectTimeoutMs = b.connectTimeoutMs;
        this.lastDeviceAddress = b.lastDeviceAddress;
    }

    public static PrinterConfig defaults() {
        return new Builder().build();
    }

    @NonNull
    public PaperWidth getPaperWidth() { return paperWidth; }

    @NonNull
    public String getCharsetName() { return charsetName; }

    @NonNull
    public Charset getCharset() { return Charset.forName(charsetName); }

    public int getCodePage() { return codePage; }

    public int getChunkSize() { return chunkSize; }

    public int getChunkDelayMs() { return chunkDelayMs; }

    public int getFeedLinesBeforeCut() { return feedLinesBeforeCut; }

    public boolean isAutoCut() { return autoCut; }

    public int getConnectTimeoutMs() { return connectTimeoutMs; }

    @Nullable
    public String getLastDeviceAddress() { return lastDeviceAddress; }

    public int getCharsPerLine() { return paperWidth.charsPerLine; }

    public int getDotsPerLine() { return paperWidth.dotsPerLine; }

    @NonNull
    public Builder toBuilder() {
        return new Builder()
                .paperWidth(paperWidth)
                .charsetName(charsetName)
                .codePage(codePage)
                .chunkSize(chunkSize)
                .chunkDelayMs(chunkDelayMs)
                .feedLinesBeforeCut(feedLinesBeforeCut)
                .autoCut(autoCut)
                .connectTimeoutMs(connectTimeoutMs)
                .lastDeviceAddress(lastDeviceAddress);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PrinterConfig)) return false;
        PrinterConfig that = (PrinterConfig) o;
        return codePage == that.codePage
                && chunkSize == that.chunkSize
                && chunkDelayMs == that.chunkDelayMs
                && feedLinesBeforeCut == that.feedLinesBeforeCut
                && autoCut == that.autoCut
                && connectTimeoutMs == that.connectTimeoutMs
                && paperWidth == that.paperWidth
                && charsetName.equals(that.charsetName)
                && Objects.equals(lastDeviceAddress, that.lastDeviceAddress);
    }

    @Override
    public int hashCode() {
        return Objects.hash(paperWidth, charsetName, codePage, chunkSize, chunkDelayMs,
                feedLinesBeforeCut, autoCut, connectTimeoutMs, lastDeviceAddress);
    }

    public static final class Builder {
        private PaperWidth paperWidth = DEFAULT_PAPER;
        private String charsetName = DEFAULT_CHARSET;
        private int codePage = DEFAULT_CODE_PAGE;
        private int chunkSize = DEFAULT_CHUNK_SIZE;
        private int chunkDelayMs = DEFAULT_CHUNK_DELAY_MS;
        private int feedLinesBeforeCut = DEFAULT_FEED_BEFORE_CUT;
        private boolean autoCut = DEFAULT_AUTO_CUT;
        private int connectTimeoutMs = DEFAULT_CONNECT_TIMEOUT_MS;
        @Nullable
        private String lastDeviceAddress;

        public Builder paperWidth(@NonNull PaperWidth v) { paperWidth = Objects.requireNonNull(v); return this; }

        public Builder charsetName(@NonNull String v) { charsetName = Objects.requireNonNull(v); return this; }

        public Builder codePage(int v) { codePage = v; return this; }

        public Builder chunkSize(int v) { chunkSize = v; return this; }

        public Builder chunkDelayMs(int v) { chunkDelayMs = v; return this; }

        public Builder feedLinesBeforeCut(int v) { feedLinesBeforeCut = v; return this; }

        public Builder autoCut(boolean v) { autoCut = v; return this; }

        public Builder connectTimeoutMs(int v) { connectTimeoutMs = v; return this; }

        public Builder lastDeviceAddress(@Nullable String v) { lastDeviceAddress = v; return this; }

        /** @throws IllegalArgumentException si algún valor está fuera de rango. */
        public PrinterConfig build() {
            requireRange("codePage", codePage, 0, 255);
            requireRange("chunkSize", chunkSize, 16, 65_536);
            requireRange("chunkDelayMs", chunkDelayMs, 0, 5_000);
            requireRange("feedLinesBeforeCut", feedLinesBeforeCut, 0, 255);
            requireRange("connectTimeoutMs", connectTimeoutMs, 1_000, 120_000);
            if (!Charset.isSupported(charsetName)) {
                throw new IllegalArgumentException("Charset no soportado: " + charsetName);
            }
            return new PrinterConfig(this);
        }

        private static void requireRange(String name, int v, int min, int max) {
            if (v < min || v > max) {
                throw new IllegalArgumentException(
                        name + " debe estar entre " + min + " y " + max + " (valor: " + v + ")");
            }
        }
    }
}
