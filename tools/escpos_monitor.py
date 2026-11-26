#!/usr/bin/env python3
"""Monitor ESC/POS para PC: hace de "impresora falsa" en un puerto COM Bluetooth.

Uso:
    python tools/escpos_monitor.py --port COM5 [--baud 9600] [--out capturas/]

Lee el puerto serie en bucle, guarda todo lo crudo en <out>/sesion_<fecha>.bin,
decodifica los comandos ESC/POS y los muestra en consola (una línea por evento).
Las imágenes raster (GS v 0) se guardan como <out>/raster_<n>.png.

El decodificador (EscPosDecoder) es puro: no hace I/O serie y tolera comandos
partidos entre llamadas a feed(), porque la app envía en chunks (~512 bytes).
"""

from __future__ import annotations

import argparse
import os
import sys
import time
from dataclasses import dataclass, field
from datetime import datetime
from typing import Callable, List, Optional

ESC = 0x1B
GS = 0x1D
LF = 0x0A
CR = 0x0D

# Para no imprimir megas de hex en la consola con imágenes grandes.
_MAX_HEX_BYTES = 16


def _hex(data: bytes) -> str:
    return " ".join(f"{b:02X}" for b in data)


@dataclass
class Event:
    """Un comando (o bloque de texto) decodificado."""

    kind: str          # p. ej. "INIT", "ALIGN", "TEXT", "RASTER", "UNKNOWN"
    hex: str           # bytes del comando en hex (truncado para raster)
    desc: str          # descripción legible en español
    raw: bytes = field(default=b"", repr=False)
    # Solo para RASTER:
    width_px: Optional[int] = None
    height_px: Optional[int] = None
    png_path: Optional[str] = None

    def __str__(self) -> str:
        return f"{self.hex:<26} {self.desc}"


def save_raster_png(width_bytes: int, height: int, data: bytes, path: str) -> str:
    """Guarda un raster 1bpp (bit 1 = negro, MSB primero) como PNG."""
    from PIL import Image  # import perezoso: el decoder no exige Pillow

    width = width_bytes * 8
    img = Image.new("1", (width, height), 1)  # 1 = blanco en modo "1"
    px = img.load()
    for y in range(height):
        row = data[y * width_bytes:(y + 1) * width_bytes]
        for xb, byte in enumerate(row):
            if not byte:
                continue
            for bit in range(8):
                if byte & (0x80 >> bit):
                    px[xb * 8 + bit, y] = 0
    os.makedirs(os.path.dirname(os.path.abspath(path)), exist_ok=True)
    img.save(path)
    return path


_ALIGN = {0: "izquierda", 1: "centro", 2: "derecha",
          48: "izquierda", 49: "centro", 50: "derecha"}
_UNDERLINE = {0: "desactivado", 1: "1 punto", 2: "2 puntos",
              48: "desactivado", 49: "1 punto", 50: "2 puntos"}
_CUT = {0: "Corte total", 1: "Corte parcial", 48: "Corte total", 49: "Corte parcial",
        65: "Corte total con avance", 66: "Corte parcial con avance"}
_CODEPAGES = {0: "PC437 (USA)", 2: "PC850 (Multilingüe)", 3: "PC860 (Portugués)",
              16: "WPC1252", 19: "PC858 (Euro)"}


class EscPosDecoder:
    """Máquina de estados incremental para ESC/POS.

    feed(bytes) -> list[Event]. Los bytes que forman un comando incompleto se
    retienen hasta la siguiente llamada. El texto plano se agrupa y se emite al
    llegar un byte de control (LF, ESC, GS...) o al llamar a flush().
    """

    def __init__(self, raster_dir: Optional[str] = None,
                 on_raster: Optional[Callable[[Event, bytes], None]] = None,
                 encoding: str = "cp437"):
        self.raster_dir = raster_dir
        self.on_raster = on_raster
        self.encoding = encoding
        self._buf = bytearray()
        self._text = bytearray()
        self.raster_count = 0

    # ---------------------------------------------------------------- API
    def feed(self, data: bytes) -> List[Event]:
        self._buf.extend(data)
        events: List[Event] = []
        while self._buf:
            b = self._buf[0]
            if b >= 0x20 or b == 0x09:
                self._text.append(b)
                del self._buf[0]
                continue
            # Byte de control: cierra el texto pendiente.
            self._flush_text(events)
            consumed = self._parse_control(events)
            if consumed == 0:  # comando incompleto: esperar más bytes
                break
            del self._buf[:consumed]
        return events

    def flush(self) -> List[Event]:
        """Emite el texto pendiente (fin de flujo o pausa larga)."""
        events: List[Event] = []
        self._flush_text(events)
        return events

    @property
    def pending(self) -> int:
        """Bytes retenidos esperando completar un comando."""
        return len(self._buf)

    # ----------------------------------------------------------- internos
    def _flush_text(self, events: List[Event]) -> None:
        if self._text:
            raw = bytes(self._text)
            self._text.clear()
            text = raw.decode(self.encoding, errors="replace")
            events.append(Event("TEXT", _short_hex(raw), f'TEXT "{text}"', raw))

    def _ev(self, events, kind, n, desc) -> int:
        raw = bytes(self._buf[:n])
        events.append(Event(kind, _hex(raw), desc, raw))
        return n

    def _parse_control(self, events: List[Event]) -> int:
        """Devuelve cuántos bytes consumió, o 0 si el comando está incompleto."""
        buf = self._buf
        b = buf[0]
        if b == LF:
            return self._ev(events, "LF", 1, "LF (salto de línea)")
        if b == CR:
            return self._ev(events, "CR", 1, "CR (retorno de carro)")
        if b == ESC:
            return self._parse_esc(events)
        if b == GS:
            return self._parse_gs(events)
        return self._ev(events, "UNKNOWN", 1, f"?? {b:02X}")

    def _parse_esc(self, events) -> int:
        buf = self._buf
        if len(buf) < 2:
            return 0
        c = buf[1]
        if c == 0x40:  # ESC @
            return self._ev(events, "INIT", 2, "Inicializar")
        if c in (0x61, 0x45, 0x2D, 0x64, 0x74):  # comandos con 1 parámetro
            if len(buf) < 3:
                return 0
            n = buf[2]
            if c == 0x61:
                desc = f"Alinear: {_ALIGN.get(n, f'desconocido ({n})')}"
                return self._ev(events, "ALIGN", 3, desc)
            if c == 0x45:
                return self._ev(events, "BOLD", 3,
                                f"Negrita: {'activada' if n & 1 else 'desactivada'}")
            if c == 0x2D:
                desc = f"Subrayado: {_UNDERLINE.get(n, f'desconocido ({n})')}"
                return self._ev(events, "UNDERLINE", 3, desc)
            if c == 0x64:
                return self._ev(events, "FEED", 3, f"Avanzar {n} líneas")
            name = _CODEPAGES.get(n)
            desc = f"Página de códigos {n}" + (f" ({name})" if name else "")
            return self._ev(events, "CODEPAGE", 3, desc)
        return self._ev(events, "UNKNOWN", 2, f"?? 1B {c:02X}")

    def _parse_gs(self, events) -> int:
        buf = self._buf
        if len(buf) < 2:
            return 0
        c = buf[1]
        if c == 0x21:  # GS ! n
            if len(buf) < 3:
                return 0
            n = buf[2]
            w, h = (n >> 4) + 1, (n & 0x0F) + 1
            return self._ev(events, "SIZE", 3, f"Tamaño: ancho x{w}, alto x{h}")
        if c == 0x56:  # GS V m [n]
            if len(buf) < 3:
                return 0
            m = buf[2]
            if m in (0, 1, 48, 49):
                return self._ev(events, "CUT", 3, _CUT[m])
            if m in (65, 66):
                if len(buf) < 4:
                    return 0
                return self._ev(events, "CUT", 4, f"{_CUT[m]} ({buf[3]} pasos)")
            return self._ev(events, "UNKNOWN", 3, f"?? 1D 56 {m:02X} (corte desconocido)")
        if c == 0x76:  # GS v 0 m xL xH yL yH d1...dk
            if len(buf) < 3:
                return 0
            if buf[2] not in (0x30, 0x00):
                return self._ev(events, "UNKNOWN", 2, f"?? 1D 76 (subcomando {buf[2]:02X})")
            if len(buf) < 8:
                return 0
            m = buf[3]
            wbytes = buf[4] + buf[5] * 256
            height = buf[6] + buf[7] * 256
            total = 8 + wbytes * height
            if len(buf) < total:
                return 0
            return self._emit_raster(events, m, wbytes, height, total)
        return self._ev(events, "UNKNOWN", 2, f"?? 1D {c:02X}")

    def _emit_raster(self, events, m, wbytes, height, total) -> int:
        header = bytes(self._buf[:8])
        data = bytes(self._buf[8:total])
        self.raster_count += 1
        width = wbytes * 8
        modes = {0: "normal", 1: "doble ancho", 2: "doble alto", 3: "cuádruple",
                 48: "normal", 49: "doble ancho", 50: "doble alto", 51: "cuádruple"}
        ev = Event("RASTER", f"{_hex(header)} +{len(data)}B",
                   f"Imagen raster #{self.raster_count}: {width}x{height} px "
                   f"({wbytes} bytes/fila, modo {modes.get(m, m)})",
                   header + data, width_px=width, height_px=height)
        if self.raster_dir:
            path = os.path.join(self.raster_dir, f"raster_{self.raster_count}.png")
            try:
                ev.png_path = save_raster_png(wbytes, height, data, path)
                ev.desc += f" -> {ev.png_path}"
            except ImportError:
                ev.desc += " (instala Pillow para guardar PNG)"
        if self.on_raster:
            self.on_raster(ev, data)
        events.append(ev)
        return total


def _short_hex(raw: bytes) -> str:
    if len(raw) <= _MAX_HEX_BYTES:
        return _hex(raw)
    return _hex(raw[:_MAX_HEX_BYTES]) + " …"


# ------------------------------------------------------------------- CLI
def main(argv: Optional[List[str]] = None) -> int:
    ap = argparse.ArgumentParser(description="Monitor ESC/POS por puerto COM (impresora falsa).")
    ap.add_argument("--port", required=True, help="Puerto COM entrante, p. ej. COM5")
    ap.add_argument("--baud", type=int, default=9600, help="Baudios (en SPP casi no importa)")
    ap.add_argument("--out", default="capturas", help="Carpeta de salida (default: capturas/)")
    args = ap.parse_args(argv)

    try:
        import serial  # pyserial
    except ImportError:
        print("Falta pyserial: pip install -r tools/requirements.txt", file=sys.stderr)
        return 1

    # Consola de Windows: evitar errores con acentos/caracteres cp437.
    try:
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    except Exception:
        pass

    os.makedirs(args.out, exist_ok=True)
    stamp = datetime.now().strftime("%Y%m%d_%H%M%S")
    bin_path = os.path.join(args.out, f"sesion_{stamp}.bin")
    decoder = EscPosDecoder(raster_dir=args.out)

    try:
        ser = serial.Serial(args.port, args.baud, timeout=0.2)
    except serial.SerialException as e:
        print(f"No se pudo abrir {args.port}: {e}", file=sys.stderr)
        return 1

    print(f"Escuchando en {args.port} @ {args.baud}. Crudo -> {bin_path}. Ctrl+C para salir.")
    total = 0
    last_rx = time.monotonic()
    try:
        with ser, open(bin_path, "wb") as raw_out:
            while True:
                chunk = ser.read(4096)
                now = time.monotonic()
                if chunk:
                    raw_out.write(chunk)
                    raw_out.flush()
                    total += len(chunk)
                    last_rx = now
                    events = decoder.feed(chunk)
                elif now - last_rx > 0.5:
                    events = decoder.flush()  # texto sin LF tras una pausa
                else:
                    events = []
                for ev in events:
                    print(ev, flush=True)
    except KeyboardInterrupt:
        for ev in decoder.flush():
            print(ev)
        print(f"\nFin. {total} bytes recibidos, guardados en {bin_path}"
              + (f" ({decoder.pending} bytes de comando incompleto)" if decoder.pending else ""))
    except serial.SerialException as e:
        print(f"Error de puerto: {e}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
