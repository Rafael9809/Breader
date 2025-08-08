Breader
=======

Lector de ebooks y documentos basado en Jetpack Compose. Este es un MVP funcional que sienta las bases para el resto de funcionalidades solicitadas.

Estado actual (MVP)
- Biblioteca básica persistida con SharedPreferences.
- Importación de documentos mediante SAF (OpenDocument): TXT, PDF, EPUB (detectado; lector pendiente).
- Lector TXT con control simple de tamaño de fuente y Text-to-Speech (TTS) del contenido completo.
- Lector PDF usando PdfRenderer (sin dependencias externas), incluye modo simple/doble página.
- Ajustes para configurar endpoint y API key de un LLM (persistencia local; invocación a integrar).

Próximos pasos sugeridos
- Sustituir persistencia por Room + DataStore.
- Soporte EPUB (FolioReader-Android o epublib) y otros formatos (MOBI, FB2, HTML, RTF, ODT, CHM, CBR/CBZ, PDF avanzado).
- Anotaciones, subrayado, resaltado y notas: modelo de datos, overlay en PDF/TXT; para PDF escritura nativa requiere librería.
- Auto-scroll configurable, paso de página con gestos, teclas de volumen y shake-to-page.
- Temas Día/Noche automáticos y personalización completa (márgenes, interlineado, alineación, colores).
- Búsqueda de texto completo (indexación por formato).
- Integración LLM local (llama.cpp via JNI) y nube (OpenAI/Azure), con caché de respuestas.
- Sincronización con Dropbox/Google Drive y servidor Calibre.
- OPDS para catálogos.

Construcción
1. Abrir en Android Studio Flamingo o superior.
2. Sincronizar Gradle. Se usan Compose y Material3.
3. Ejecutar en un dispositivo API 24+.

Permisos
- INTERNET para futuras integraciones LLM/sync.
- Se utiliza SAF, por lo que no se requiere READ_EXTERNAL_STORAGE.

Estructura
- app/src/main/java/com/example/breader/
  - MainActivity: navegación simple por estado entre Biblioteca, Lector y Ajustes.
  - model/Book.kt: modelo simple de libro.
  - repo/LibraryRepository.kt: persistencia en JSON sobre SharedPreferences.
  - ui/screens: LibraryScreen, TxtReaderScreen, PdfReaderScreen, SettingsScreen.

Pruebas
- Añadir pruebas unitarias y de UI. Ejemplos mínimos pendientes de ampliación.
