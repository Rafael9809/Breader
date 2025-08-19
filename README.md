# Breader

**Breader** es un lector de ebooks y documentos (TXT, PDF y en un futuro EPUB) construido con Kotlin y Jetpack Compose.

## Características (MVP)
- Biblioteca persistida con SharedPreferences + JSON.
- Importación de documentos mediante SAF (OpenDocument): TXT, PDF, EPUB.
- Lector de TXT con control de tamaño de fuente y Text-to-Speech (TTS).
- Lector de PDF usando PdfRenderer (sin dependencias externas), con modo simple/doble página.
- Pantalla de ajustes para configurar endpoint y API key de un LLM (persistencia local; invocación pendiente).

## Próximos Pasos
- Cambiar la persistencia a Room + DataStore.
- Añadir soporte completo para EPUB (LeafReader/FolioReader) y otros formatos (MOBI, FB2, HTML, RTF, ODT, CHM, CBR/CBZ).
- Implementar anotaciones, subrayado, resaltado y notas.
- Auto-scroll configurable y navegación por gestos, teclas de volumen o shake-to-page.
- Temas Día/Noche automáticos y personalización de márgenes, interlineado y colores.
- Búsqueda de texto completo (indexación).
- Integración con LLM local (llama.cpp) y en la nube (OpenAI/Azure) con caché de respuestas.
- Sincronización con servicios (Dropbox, Google Drive, servidor Calibre) y soporte OPDS.

## Instalación y Ejecución
1. Clona el repositorio.
2. Abre el proyecto en Android Studio (Flamingo o superior).
3. Sincroniza Gradle.
4. Ejecuta en dispositivo o emulador con API 24+.

## Permisos
- `<uses-permission android:name="android.permission.INTERNET"/>` (para futuras integraciones).
- Requiere SAF para importar archivos; no es necesario `READ_EXTERNAL_STORAGE`.

## Estructura del Proyecto
Para más detalles sobre la organización de carpetas, scripts y configuraciones, consulta [docs/ESTRUCTURA_DEL_PROYECTO.md](docs/ESTRUCTURA_DEL_PROYECTO.md).

## Pruebas
- Unitarias con JUnit4 en `app/src/test`.
- Tests de UI con Espresso y Compose Test en `app/src/androidTest`.
