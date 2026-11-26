<div align="center">

# 🐱 Kiply by DSK

**Editor de vídeo para Android, potente y muy fácil de usar. Con pegatinas, textos animados y una gatita llamada Kip.**

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Media3](https://img.shields.io/badge/Media3-1.11-FF6F00?style=for-the-badge)
![OpenGL ES](https://img.shields.io/badge/OpenGL%20ES-5586A4?style=for-the-badge&logo=opengl&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-9.1-02303A?style=for-the-badge&logo=gradle&logoColor=white)
[![Licencia](https://img.shields.io/badge/Licencia-Apache%202.0-D22128?style=for-the-badge&logo=apache&logoColor=white)](LICENSE)

[![Versión](https://img.shields.io/github/v/release/dskmusic/kiply?style=flat-square)](https://github.com/dskmusic/kiply/releases/latest)
[![Estrellas](https://img.shields.io/github/stars/dskmusic/kiply?style=flat-square)](https://github.com/dskmusic/kiply/stargazers)
[![Último commit](https://img.shields.io/github/last-commit/dskmusic/kiply?style=flat-square)](https://github.com/dskmusic/kiply/commits)

[English](README.md) · [⬇️ Descargar](https://github.com/dskmusic/kiply/releases/latest/download/Kiply.apk)

</div>

<p align="center">
<img src="docs/screenshots/kiply01.jpg" width="23%" alt="Tutorial de bienvenida con Kip"> <img src="docs/screenshots/kiply02.jpg" width="23%" alt="Pantalla principal"> <img src="docs/screenshots/kiply03.jpg" width="23%" alt="Editor de proyecto"> <img src="docs/screenshots/kiply04.jpg" width="23%" alt="Vídeo mágico">
<br><sub>Tutorial de inicio · Pantalla principal · Editor de proyecto · Vídeo mágico</sub>
</p>

## ¿Qué es Kiply?

Un editor de vídeo **nativo** para Android pensado para chicas y chicos de 10-14 años (y para cualquiera que quiera
montar vídeos sin complicaciones). Sin cuentas, sin anuncios, sin analítica: todo ocurre en tu móvil.

- 🙌 **Modo Fácil por defecto**: botones grandes, pocas opciones, todo en 2-3 toques.
- 🛠️ **Modo Pro** (Ajustes): fotogramas clave con curvas, varias capas, color completo, velocidad con rampas, máscaras y audio detallado.
- 🎀 **Pegatinas protagonistas**: emojis, pack propio de Kiply (caritas, corazones, animales…), GIFs online y tus imágenes; se arrastran, giran, animan y siguen **un camino dibujado con el dedo**.
- ✨ **Plantillas de texto animadas** (neón, cómic, meme, gaming…) con fuentes libres.
- 🪄 **Vídeo mágico**: elige fotos, un estilo (Kawaii, Meme, Baile, Vlog, Mascotas, Amigas, Antes y después, DIY…) y una música; Kiply monta el vídeo al ritmo.
- 🎬 **Ideas**: 25 plantillas de vídeo ya montadas (cumpleaños, Navidad, Halloween, amigas, mascota, baile, kawaii, meme, viaje…) con transiciones, textos, pegatinas y música. Cambia las fotos por las tuyas con **Sustituir**.
- 🧬 **Morph**: elige 2 fotos o más y se transforman una en otra de verdad (ojos, nariz y boca se mueven para encajar, no es un simple fundido). Las caras se detectan solas en tu móvil o pones los puntos tú. Zoom lento e ida y vuelta opcionales.
- 📖 **Guía integrada** con buscador e índice (el botón **?**), escrita para quien empieza.
- 🎞️ Línea de tiempo multipista, transiciones, filtros, efectos, música, narración y exportación en segundo plano (MP4 y GIF).
- 🔎 **Importar online** con **filtro seguro siempre activo**: Pexels, Pixabay, Unsplash, Coverr, GIPHY, KLIPY, Jamendo, Freesound, Openverse y NASA.
- 🐱 **Kip**, la gatita mascota, dibujada por código (¡reacciona cuando la tocas!).

## Claves de API (recursos online)

La release de GitHub **no lleva claves**: añádelas en **Ajustes → Claves de API** (todas son gratuitas y opcionales). Openverse y NASA funcionan sin clave.

| Servicio | Qué aporta | Conseguir la clave |
|---|---|---|
| Pixabay | Fotos, ilustraciones y vídeo | https://pixabay.com/api/docs/ |
| Pexels | Fotos y vídeo | https://www.pexels.com/api/ |
| Unsplash | Fotos | https://unsplash.com/developers |
| Coverr | Vídeos | https://api.coverr.co/docs/ |
| Wallhaven | Fondos | https://wallhaven.cc/settings/account |
| GIPHY | GIFs y pegatinas | https://developers.giphy.com/ |
| KLIPY | GIFs y pegatinas | https://klipy.com/developers |
| Jamendo | Música | https://developer.jamendo.com/v3.0 |
| Freesound | Efectos de sonido | https://freesound.org/apiv2/apply/ |

Si compilas tú, copia `local.properties.example` a `local.properties` y rellena las `api.*`: quedarán integradas **en tu APK** (no lo compartas).

## Compilar

**Android Studio**: abre la carpeta, *Sync* y ▶. **Consola**: `gradlew assembleDebug` (o `compilar.bat`). Necesita JDK 17+ (el de Android Studio vale).

**Lanzar una release**: sube la versión en `version.properties`, haz push y ejecuta *Actions → Build release APK → Run workflow*. Publica `Kiply.apk` en Releases.

## Estructura

Un solo módulo `app`, sin Hilt ni Room: `model/` (proyecto inmutable + operaciones + historial), `engine/` (shaders, composición, vista previa, exportación), `media/`, `data/` (proyectos `.kiply`, ajustes, online), `mascot/` y `ui/`.
## Licencia y créditos

[Apache 2.0](LICENSE). Conserva el [NOTICE](NOTICE) y la mención a **Kiply by DSK**. Fuentes con licencia OFL/Apache (ver `app/src/main/assets/fonts/licenses`). Los recursos online tienen sus propias licencias: revísalas antes de publicar un vídeo.
