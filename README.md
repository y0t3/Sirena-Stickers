# Sirena Stickers

Aplicación Android independiente (v0.1.0, prueba de integración) para organizar packs y añadirlos a WhatsApp por el mecanismo oficial de terceros. No necesita servidor, cuenta ni conexión a Internet para importar archivos locales.

## Primera versión
- Importar 3–30 archivos WebP o un ZIP que contenga WebP.
- Validación de 512 × 512, tamaño, duración y separación entre packs animados y estáticos.
- Vista previa animada, guardado local y botón Añadir a WhatsApp.
- Identificador de pack inmutable; no se sobrescriben packs ya instalados.
- Android 9 o superior. Compilación de prueba con firma debug; aún no establecemos firma persistente para actualizaciones.
- No incluye editor de video, catálogo remoto ni recursos gráficos preinstalados. Los packs se importan desde archivos locales.

## Prueba
En GitHub Actions, descargar el artefacto de la compilación. Instalar APK, importar el ZIP de la colección animada, tocar Añadir a WhatsApp y confirmar en WhatsApp. Verificar que el fondo siga transparente y que los stickers se reproduzcan. La confirmación depende de WhatsApp instalado; falta prueba en dispositivo real.

## Identidad
Ver character/IDENTIDAD.md. Las referencias gráficas maestras se mantienen separadas de la aplicación. No se promete identidad exacta entre generaciones IA.

Referencia de integración: https://github.com/WhatsApp/stickers/tree/main/Android
