package com.example.impresorabt.util;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

public class HexUtilsTest {

    @Test
    public void parsesVariousFormats() {
        byte[] expected = {0x1B, 0x40, 0x0A, (byte) 0xFF};
        assertArrayEquals(expected, HexUtils.parse("1B 40 0A FF"));
        assertArrayEquals(expected, HexUtils.parse("1b400aff"));
        assertArrayEquals(expected, HexUtils.parse("0x1B, 0x40,\n0x0a 0XfF"));
        assertArrayEquals(new byte[0], HexUtils.parse("   "));
    }

    @Test
    public void rejectsInvalid() {
        assertThrows(IllegalArgumentException.class, () -> HexUtils.parse("1B 4"));
        assertThrows(IllegalArgumentException.class, () -> HexUtils.parse("ZZ"));
    }

    @Test
    public void formatsAndTruncates() {
        byte[] data = {0x1B, 0x40, 0x0A};
        assertEquals("1B 40 0A", HexUtils.toHex(data));
        assertEquals("1B 40 … (+1 bytes)", HexUtils.toHex(data, 2));
        assertArrayEquals(data, HexUtils.parse(HexUtils.toHex(data)));
    }
}
