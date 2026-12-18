# Xbox Controller Modder (prototipo 0.1)

Prototipo Android sin root para detectar mandos gamepad/joystick y probar botones/ejes mientras la app está en primer plano.

## Compilar en Android
Abre esta carpeta como proyecto Gradle en AndroidIDE (o Android Studio). Usa JDK 17 o superior, Android Gradle Plugin 8.7.3 y SDK 35. Sincroniza Gradle y ejecuta `app` para generar el APK.

## Compilar con GitHub Actions
Cada push a `main` compila el APK debug automáticamente. Descárgalo desde la pestaña Actions > último run > Artifacts (`XboxControllerModder-debug-apk`).

## Límites
- Este prototipo NO modifica el firmware del mando.
- No puede reasignar botones globalmente en todas las apps/juegos.
- Los cambios de sensibilidad solo pueden aplicarse dentro de una app que procese las entradas; Android no ofrece una API pública para reprogramar el firmware Xbox por Bluetooth.
- Los eventos de entrada se muestran cuando esta app está en primer plano.
