# Xbox Controller Modder (v0.2)

App Android sin root para probar, calibrar y remapear mandos gamepad/joystick (Xbox y similares) mientras la app está en primer plano.

## Funciones
- **Mando**: dibujo del control en vivo (sticks, gatillos, bumpers, D-pad, ABXY), datos del dispositivo (VID/PID, ejes, batería si Android la expone), frecuencia de eventos y prueba de vibración.
- **Ajustes**: zona muerta y sensibilidad de los sticks, invertir Y del stick derecho, intercambiar sticks. Se guardan en el dispositivo.
- **Mapeo**: reasigna o desactiva botones (A, B, X, Y, LB, RB, L3, R3, Menú, Vista) dentro de la app.
- **Registro**: historial de los últimos eventos de botones.

## Compilar con GitHub Actions
Cada push a `main` compila el APK debug. Descárgalo desde Actions > último run > Artifacts (`XboxControllerModder-debug-apk`).

## Compilar en local
Abre la carpeta en Android Studio/AndroidIDE (JDK 17+, AGP 8.7.3, SDK 35).

## Límites
- No modifica el firmware del mando.
- No puede reasignar botones globalmente en otras apps/juegos (Android no ofrece API pública sin root).
- Los ajustes y el mapeo solo afectan a lo que muestra esta app.
- La vibración y la batería dependen de que Android las exponga para tu mando (por Bluetooth muchas veces no).
