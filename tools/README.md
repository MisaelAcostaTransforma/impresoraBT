# Monitor ESC/POS (impresora falsa en la PC)

Sin impresora térmica física, la PC con Windows hace de impresora: recibe por un
puerto COM Bluetooth (perfil SPP) lo que envía la app Android y muestra cada
comando ESC/POS decodificado.

La app se conecta por SPP con el UUID `00001101-0000-1000-8000-00805F9B34FB`.

## 1. Emparejar el teléfono con la PC

1. Activa Bluetooth en el teléfono y en la PC.
2. En Windows: **Configuración → Bluetooth y dispositivos → Agregar dispositivo → Bluetooth** y elige el teléfono (o empareja desde el teléfono). Confirma el código en ambos.

## 2. Crear el puerto COM entrante

1. **Configuración → Bluetooth y dispositivos → Dispositivos → Más opciones de Bluetooth** (en la parte de abajo, "Configuración relacionada").
2. Pestaña **Puertos COM → Agregar…**
3. Elige **Entrante (el dispositivo inicia la conexión)** → Aceptar.
4. Anota el puerto creado, por ejemplo `COM5`.

## 3. Instalar dependencias

```powershell
pip install -r tools/requirements.txt
```

## 4. Ejecutar el monitor

Desde la raíz del repo:

```powershell
python tools/escpos_monitor.py --port COM5
```

Opciones: `--baud 9600` (en SPP casi no importa) y `--out capturas/` (carpeta de salida, por defecto `capturas/`).

Luego, en la app, elige la PC en la lista de dispositivos emparejados y conecta. Verás una línea por evento:

```
1B 40                      Inicializar
1B 61 01                   Alinear: centro
1B 45 01                   Negrita: activada
48 6F 6C 61                TEXT "Hola"
0A                         LF (salto de línea)
1D 21 11                   Tamaño: ancho x2, alto x2
1D 76 30 00 30 00 64 00 +4800B Imagen raster #1: 384x100 px (48 bytes/fila, modo normal) -> capturas\raster_1.png
1B 64 03                   Avanzar 3 líneas
1D 56 42 00                Corte parcial con avance (0 pasos)
```

Se guardan en `--out`:

- `sesion_<YYYYmmdd_HHMMSS>.bin`: todos los bytes crudos recibidos.
- `raster_<n>.png`: cada imagen `GS v 0` (bit 1 = negro, MSB primero).

Los comandos no reconocidos aparecen como `?? 1B xx` / `?? 1D xx` y el flujo sigue.
Como la app envía en bloques (~512 bytes), los comandos pueden llegar partidos: el
decodificador los retiene hasta completarlos. El texto sin `LF` final se muestra tras
~0,5 s sin datos.

## Comandos decodificados

| Comando | Descripción |
|---|---|
| `ESC @` | Inicializar |
| `ESC a n` | Alinear (0/1/2 = izquierda/centro/derecha) |
| `ESC E n` | Negrita |
| `ESC - n` | Subrayado |
| `GS ! n` | Tamaño (ancho = (n>>4)+1, alto = (n&0xF)+1) |
| `ESC d n` | Avanzar n líneas |
| `ESC t n` | Página de códigos |
| `GS V m [n]` | Corte (m = 0/1/48/49 sin n; 65/66 con n) |
| `GS v 0 m xL xH yL yH d…` | Imagen raster |
| `LF` | Salto de línea |
| texto | `TEXT "..."` decodificado en cp437 |

## Pruebas

```powershell
python -m unittest tools/test_escpos_monitor.py
```

(El test del PNG se omite si Pillow no está instalado.)
