package com.example.impresorabt.escpos;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

public class EscPosCommandsTest {

    private static byte[] b(int... v) {
        byte[] out = new byte[v.length];
        for (int i = 0; i < v.length; i++) out[i] = (byte) v[i];
        return out;
    }

    @Test
    public void basicCommands() {
        assertArrayEquals(b(0x1B, 0x40), EscPosCommands.init());
        assertArrayEquals(b(0x0A), EscPosCommands.lineFeed());
        assertArrayEquals(b(0x1B, 0x61, 0x01), EscPosCommands.align(Alignment.CENTER));
        assertArrayEquals(b(0x1B, 0x61, 0x02), EscPosCommands.align(Alignment.RIGHT));
        assertArrayEquals(b(0x1B, 0x45, 0x01), EscPosCommands.bold(true));
        assertArrayEquals(b(0x1B, 0x45, 0x00), EscPosCommands.bold(false));
        assertArrayEquals(b(0x1B, 0x2D, 0x02), EscPosCommands.underline(2));
        assertArrayEquals(b(0x1B, 0x64, 0x03), EscPosCommands.feedLines(3));
        assertArrayEquals(b(0x1B, 0x74, 0x10), EscPosCommands.codePage(16));
        assertArrayEquals(b(0x1D, 0x56, 0x42, 0x00), EscPosCommands.cut(0));
    }

    @Test
    public void sizes() {
        assertArrayEquals(b(0x1D, 0x21, 0x00), EscPosCommands.size(TextSize.NORMAL));
        assertArrayEquals(b(0x1D, 0x21, 0x01), EscPosCommands.size(TextSize.DOUBLE_HEIGHT));
        assertArrayEquals(b(0x1D, 0x21, 0x10), EscPosCommands.size(TextSize.DOUBLE_WIDTH));
        assertArrayEquals(b(0x1D, 0x21, 0x11), EscPosCommands.size(TextSize.DOUBLE));
    }

    @Test
    public void rangeValidation() {
        assertThrows(IllegalArgumentException.class, () -> EscPosCommands.underline(3));
        assertThrows(IllegalArgumentException.class, () -> EscPosCommands.feedLines(256));
        assertThrows(IllegalArgumentException.class, () -> EscPosCommands.codePage(-1));
    }

    @Test
    public void concat() {
        assertArrayEquals(b(1, 2, 3), EscPosCommands.concat(b(1), b(), b(2, 3)));
    }
}
