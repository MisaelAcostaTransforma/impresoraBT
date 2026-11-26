package com.example.impresorabt.escpos;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class RasterEncoderTest {

    private static byte[] b(int... v) {
        byte[] out = new byte[v.length];
        for (int i = 0; i < v.length; i++) out[i] = (byte) v[i];
        return out;
    }

    @Test
    public void encodes8x2() {
        MonochromeImage img = MonochromeImage.fromRows(
                "#......#",
                "####....");
        assertArrayEquals(
                b(0x1D, 0x76, 0x30, 0x00, 0x01, 0x00, 0x02, 0x00, 0x81, 0xF0),
                RasterEncoder.encode(img));
    }

    @Test
    public void padsWidthToByteBoundary() {
        // 10 px de ancho -> 2 bytes por fila; el último byte se rellena con blanco.
        MonochromeImage img = MonochromeImage.fromRows("##########");
        assertArrayEquals(
                b(0x1D, 0x76, 0x30, 0x00, 0x02, 0x00, 0x01, 0x00, 0xFF, 0xC0),
                RasterEncoder.encode(img));
    }

    @Test
    public void splitsIntoBands() {
        MonochromeImage img = new MonochromeImage(8, 5);
        byte[] out = RasterEncoder.encode(img, 2);
        // 3 bandas (2 + 2 + 1 filas), cada una con cabecera de 8 bytes + filas.
        assertEquals((8 + 2) + (8 + 2) + (8 + 1), out.length);
        assertEquals(2, out[6]);
        assertEquals(1, out[20 + 6]);
    }

    @Test
    public void largeDimensionsUseLittleEndian() {
        MonochromeImage img = new MonochromeImage(576, 300);
        byte[] out = RasterEncoder.encode(img, 1000);
        assertEquals(72, out[4]);          // xL = 576/8
        assertEquals(0, out[5]);           // xH
        assertEquals(300 & 0xFF, out[6] & 0xFF);
        assertEquals(1, out[7]);           // yH
        assertEquals(8 + 72 * 300, out.length);
    }
}
