package com.example.impresorabt.config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

public class PrinterConfigTest {

    @Test
    public void defaultsAreValid() {
        PrinterConfig c = PrinterConfig.defaults();
        assertEquals(PaperWidth.MM_58, c.getPaperWidth());
        assertEquals(32, c.getCharsPerLine());
        assertEquals(384, c.getDotsPerLine());
    }

    @Test
    public void toBuilderRoundTrip() {
        PrinterConfig c = new PrinterConfig.Builder()
                .paperWidth(PaperWidth.MM_80).chunkSize(256).lastDeviceAddress("AA:BB").build();
        assertEquals(c, c.toBuilder().build());
        assertEquals(48, c.getCharsPerLine());
    }

    @Test
    public void rejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> new PrinterConfig.Builder().chunkSize(0).build());
        assertThrows(IllegalArgumentException.class, () -> new PrinterConfig.Builder().codePage(300).build());
        assertThrows(IllegalArgumentException.class, () -> new PrinterConfig.Builder().charsetName("NOPE-123").build());
    }
}
