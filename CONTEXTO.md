# Contexto del proyecto Galería

Última actualización: 2026-12-24. Leer esto antes de continuar.

## Qué es

Galería de fotos y videos para Android. Repo: `Fenixfo/galer-a`.

- Kotlin + Jetpack Compose, `minSdk` 29 (Android 10), `compileSdk` 37.2.
- Paquete `com.fenixfo.galeria`. Nombre visible: Galería.
- AGP 9.4.1 (Android Studio del equipo no admite más: **no actualizar**), Kotlin 2.5.0, Gradle 9.9.4.
- La ruta tiene tilde (`Galería`); por eso `android.overridePathCheck=true` en `gradle.properties`.

## Hecho

- Permisos de fotos y videos, incluido el acceso parcial de Android 14.
- Cuadrícula por fecha, con estados de carga, error, vacío y sin permiso.
- Visor: deslizar, zoom (pellizco y doble toque), video, compartir y borrar.
- Álbumes: pestañas Fotos / Álbumes, un álbum por carpeta.
- 9 pruebas unitarias pasan; lint sin errores (3 avisos).

## Estado de Git

- `main` está en GitHub con los álbumes; `.claude/` ya no se versiona (sigue visible en el historial, en el commit `galería inicial`).

## Falta

1. Probar a mano el pellizco (emulador: `Ctrl` + arrastrar).
2. Probar en Android 10 (emulador API 29): el borrado usa otro camino.
3. Probar en un celular real.
4. Añadir en GitHub los secretos `KEYSTORE_BASE64` y `KEYSTORE_PASSWORD` y lanzar el workflow `APK`.
5. **Edición:** recortar, rotar y filtros, guardando una copia sin tocar el original.
6. **Carpeta privada:** huella o PIN y cifrado. Pendiente decidir cómo recuperar las fotos, porque desinstalar la app las borraría.

## Publicación del APK

- `.github/workflows/apk.yml`: cada push a `main` (salvo cambios solo en `.md`) prueba, compila el release y publica `galeria.apk` en una Release `v0.1.<ejecución>`.
- Clave de firma en `../firma/` (fuera del repo). **Hacer copia de seguridad:** sin ella no se puede actualizar la app instalada.

## Herramientas

- Skills en `.claude/skills` (solo locales, no se versionan): 8 de Emil Kowalski, 6 de ECC (incluye TDD) e Impeccable sin hooks.
- No instaladas: taste (web; marcada crítica por SkillSpector) y `choreograph` de Emil. Playwright y 21st.dev son web y no aplican.
- Figma MCP instalado, pendiente de autenticar con `/mcp`.
- SkillSpector instalado con `uv`.

## Comandos

```bash
./gradlew installDebug                                  # instalar en emulador o celular
./gradlew assembleDebug testDebugUnitTest lintDebug     # verificar
```

APK: `app/build/outputs/apk/debug/app-debug.apk`
