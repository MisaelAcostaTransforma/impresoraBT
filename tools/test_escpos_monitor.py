import os
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from escpos_monitor import EscPosDecoder  # noqa: E402

# Raster 8x2 px: 1 byte por fila, 2 filas.
RASTER = bytes([0x1D, 0x76, 0x30, 0x00, 0x01, 0x00, 0x02, 0x00, 0xF0, 0x0F])

TICKET = (
    b"\x1b\x40"            # ESC @
    b"\x1b\x61\x01"        # ESC a 1
    b"\x1b\x45\x01"        # ESC E 1
    b"Hola Mundo"
    b"\x0a"                # LF
    b"\x1d\x21\x11"        # GS ! 0x11
    + RASTER +
    b"\x1b\x64\x03"        # ESC d 3
    b"\x1d\x56\x42\x00"    # GS V 66 0
)

EXPECTED = [
    ("INIT", "1B 40", "Inicializar"),
    ("ALIGN", "1B 61 01", "Alinear: centro"),
    ("BOLD", "1B 45 01", "Negrita: activada"),
    ("TEXT", None, 'TEXT "Hola Mundo"'),
    ("LF", "0A", "LF (salto de línea)"),
    ("SIZE", "1D 21 11", "Tamaño: ancho x2, alto x2"),
    ("RASTER", None, None),
    ("FEED", "1B 64 03", "Avanzar 3 líneas"),
    ("CUT", "1D 56 42 00", "Corte parcial con avance (0 pasos)"),
]


def summarize(events):
    return [(e.kind, e.hex, e.desc, e.raw) for e in events]


class DecoderTest(unittest.TestCase):
    def check(self, events):
        self.assertEqual([e.kind for e in events], [k for k, _, _ in EXPECTED])
        for ev, (kind, hx, desc) in zip(events, EXPECTED):
            if hx is not None:
                self.assertEqual(ev.hex, hx)
            if desc is not None:
                self.assertEqual(ev.desc, desc)
        raster = events[6]
        self.assertEqual((raster.width_px, raster.height_px), (8, 2))

    def test_whole(self):
        d = EscPosDecoder()
        events = d.feed(TICKET) + d.flush()
        self.check(events)
        self.assertEqual(d.pending, 0)

    def test_byte_by_byte_same_events(self):
        whole = EscPosDecoder()
        a = whole.feed(TICKET) + whole.flush()
        split = EscPosDecoder()
        b = []
        for i in range(len(TICKET)):
            b += split.feed(TICKET[i:i + 1])
        b += split.flush()
        self.check(b)
        self.assertEqual(summarize(a), summarize(b))

    def test_unknown_does_not_break_stream(self):
        d = EscPosDecoder()
        events = d.feed(b"\x1b\x99AB\x1d\x99\x0a") + d.flush()
        self.assertEqual([e.desc for e in events],
                         ["?? 1B 99", 'TEXT "AB"', "?? 1D 99", "LF (salto de línea)"])

    def test_cp437_text(self):
        d = EscPosDecoder()
        events = d.feed(b"Ma\xa4ana\x0a")
        self.assertEqual(events[0].desc, 'TEXT "Mañana"')

    def test_raster_png(self):
        try:
            from PIL import Image
        except ImportError:
            self.skipTest("Pillow no instalado")
        with tempfile.TemporaryDirectory() as tmp:
            d = EscPosDecoder(raster_dir=tmp)
            events = d.feed(TICKET) + d.flush()
            raster = [e for e in events if e.kind == "RASTER"][0]
            self.assertEqual(raster.png_path, os.path.join(tmp, "raster_1.png"))
            with Image.open(raster.png_path) as img:
                self.assertEqual(img.size, (8, 2))
                img = img.convert("L")
                # Fila 0 = 0xF0: 4 negros + 4 blancos; fila 1 = 0x0F al revés.
                self.assertEqual([img.getpixel((x, 0)) for x in range(8)],
                                 [0] * 4 + [255] * 4)
                self.assertEqual([img.getpixel((x, 1)) for x in range(8)],
                                 [255] * 4 + [0] * 4)


if __name__ == "__main__":
    unittest.main()
