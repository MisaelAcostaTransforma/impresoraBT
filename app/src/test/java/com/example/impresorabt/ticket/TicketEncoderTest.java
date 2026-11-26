package com.example.impresorabt.ticket;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import com.example.impresorabt.config.PaperWidth;
import com.example.impresorabt.config.PrinterConfig;
import com.example.impresorabt.escpos.Alignment;
import com.example.impresorabt.escpos.MonochromeImage;
import com.example.impresorabt.escpos.TextSize;
import com.example.impresorabt.ticket.elements.KeyValueLine;

import org.junit.Test;

import java.io.ByteArrayOutputStream;

public class TicketEncoderTest {

    private static byte[] b(int... v) {
        byte[] out = new byte[v.length];
        for (int i = 0; i < v.length; i++) out[i] = (byte) v[i];
        return out;
    }

    private static byte[] cat(byte[]... parts) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (byte[] p : parts) o.write(p, 0, p.length);
        return o.toByteArray();
    }

    @Test
    public void encodesStyledLineWithoutAutoCut() {
        PrinterConfig cfg = new PrinterConfig.Builder().autoCut(false).build();
        Ticket t = new TicketBuilder().align(Alignment.CENTER).bold(true).text("Hi").build();

        byte[] expected = cat(
                b(0x1B, 0x40),             // init
                b(0x1B, 0x74, 0x00),       // code page
                b(0x1B, 0x61, 0x01),       // center
                b(0x1B, 0x45, 0x01),       // bold
                b(0x1B, 0x2D, 0x00),       // underline off
                b(0x1D, 0x21, 0x00),       // normal size
                b('H', 'i', 0x0A));
        assertArrayEquals(expected, TicketEncoder.encode(t, cfg));
    }

    @Test
    public void autoCutAppendedOnlyOnce() {
        PrinterConfig cfg = new PrinterConfig.Builder().autoCut(true).feedLinesBeforeCut(4).build();
        byte[] cut = b(0x1B, 0x64, 0x04, 0x1D, 0x56, 0x42, 0x00);

        byte[] withoutExplicit = TicketEncoder.encode(new TicketBuilder().build(), cfg);
        assertArrayEquals(cat(b(0x1B, 0x40, 0x1B, 0x74, 0x00), cut), withoutExplicit);

        byte[] withExplicit = TicketEncoder.encode(new TicketBuilder().cut().build(), cfg);
        assertArrayEquals(withoutExplicit, withExplicit);
    }

    @Test
    public void multilineTextCreatesOneLinePerBreak() {
        Ticket t = new TicketBuilder().text("a\nb\r\nc").build();
        assertEquals(3, t.getElements().size());
    }

    @Test
    public void keyValueJustifiesToPaperWidth() {
        KeyValueLine kv = new KeyValueLine("Total", "$120.00", TextStyle.DEFAULT);
        String line32 = kv.format(32);
        assertEquals(32, line32.length());
        assertEquals("Total                    $120.00", line32);
        assertEquals(48, kv.format(48).length());

        // Clave larga se trunca dejando al menos un espacio.
        String truncated = new KeyValueLine("Producto con nombre larguisimo", "$1.00", TextStyle.DEFAULT).format(20);
        assertEquals("Producto con n $1.00", truncated);
    }

    @Test
    public void keyValueHonorsDoubleWidth() {
        PrinterConfig cfg = new PrinterConfig.Builder().paperWidth(PaperWidth.MM_58).autoCut(false).build();
        Ticket t = new TicketBuilder().size(TextSize.DOUBLE).keyValue("A", "B").build();
        byte[] out = TicketEncoder.encode(t, cfg);
        // init(2) + codepage(3) + estilo(12) + 16 columnas + LF
        assertEquals(2 + 3 + 12 + 16 + 1, out.length);
    }

    @Test
    public void imageWiderThanPaperFails() {
        PrinterConfig cfg = PrinterConfig.defaults(); // 384 px
        Ticket t = new TicketBuilder().image(new MonochromeImage(400, 1)).build();
        assertThrows(IllegalArgumentException.class, () -> TicketEncoder.encode(t, cfg));
    }

    @Test
    public void sampleTicketEncodesForBothWidths() {
        TicketEncoder.encode(SampleTickets.demo(), PrinterConfig.defaults());
        TicketEncoder.encode(SampleTickets.demo(),
                new PrinterConfig.Builder().paperWidth(PaperWidth.MM_80).build());
    }
}
