
#!/data/data/com.termux/files/usr/bin/bash
set -Eeuo pipefail

PROJECT="$HOME/SINTHARA_Android_Project"
DATE="$(date +%Y%m%d_%H%M%S)"
BACKUP="$HOME/SINTHARA_BACKUP_$DATE.tar.gz"
MAIN="$PROJECT/app/src/main/java/com/sinthara/studio/MainActivity.kt"

echo "=========================================="
echo "       SINTHARA STUDIO MASTER"
echo "=========================================="

# 1. Validar proyecto
if [ ! -d "$PROJECT" ]; then
    echo "ERROR: No existe $PROJECT"
    exit 1
fi

cd "$PROJECT"

if [ ! -f "$MAIN" ]; then
    echo "ERROR: No se encuentra MainActivity.kt"
    exit 1
fi

# 2. Respaldo antes de modificar
echo "[1/6] Creando respaldo..."
tar -czf "$BACKUP" \
    --exclude='./.gradle' \
    --exclude='*/build' \
    -C "$PROJECT" .

echo "Respaldo: $BACKUP"

# 3. Corregir zoom de vista previa
echo "[2/6] Corrigiendo vista previa..."

python3 - "$MAIN" <<'PY'
from pathlib import Path
import sys

path = Path(sys.argv[1])
source = path.read_text(encoding="utf-8")
original = source

# Importar graphicsLayer si todavía no existe.
graphics_import = "import androidx.compose.ui.graphics.graphicsLayer"

if graphics_import not in source:
    anchor = "import androidx.compose.ui.graphics.Color"
    if anchor not in source:
        raise SystemExit("No se encontró el import de Color.")
    source = source.replace(
        anchor,
        anchor + "\n" + graphics_import,
        1
    )

# Evitar reconstruir los efectos del reproductor al mover zoom/rotación.
old_effect = """    LaunchedEffect(player, brightness, contrast, zoom, rotation) {
        player?.setVideoEffects(
            listOf(
                Brightness(brightness),
                Contrast(contrast),
                ScaleAndRotateTransformation.Builder()
                    .setScale(zoom, zoom)
                    .setRotationDegrees(rotation)
                    .build()
            )
        )
    }"""

new_effect = """    LaunchedEffect(player, brightness, contrast) {
        player?.setVideoEffects(
            listOf(
                Brightness(brightness),
                Contrast(contrast)
            )
        )
    }"""

if old_effect in source:
    source = source.replace(old_effect, new_effect, 1)
elif new_effect not in source:
    raise SystemExit(
        "No se reconoció el bloque de efectos. "
        "No se modificó el archivo."
    )

# Aplicar zoom y rotación a la superficie de vista previa,
# sin reconfigurar el pipeline del reproductor.
old_modifier = """                    modifier = Modifier.fillMaxSize()
                )
            } else {"""

new_modifier = """                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            rotationZ = rotation
                        }
                )
            } else {"""

if old_modifier in source:
    source = source.replace(old_modifier, new_modifier, 1)
elif new_modifier not in source:
    raise SystemExit(
        "No se reconoció el bloque AndroidView. "
        "No se modificó el archivo."
    )

if source == original:
    print("El código ya contiene la corrección.")
else:
    path.write_text(source, encoding="utf-8")
    print("Vista previa actualizada.")
PY

# 4. Documentar el proyecto
echo "[3/6] Guardando documentación..."

mkdir -p docs

cat > docs/SINTHARA_MASTER_README.md <<'DOC'
# SINTHARA STUDIO

Aplicación Android de edición y creación audiovisual.

## Identidad
- Nombre: SINTHARA
- Paquete: com.sinthara.studio
- Lenguaje: Kotlin
- Interfaz: Jetpack Compose
- Reproductor: AndroidX Media3 ExoPlayer
- Exportación: Media3 Transformer

## Configuración
- Gradle Wrapper: 8.13
- Android Gradle Plugin: 8.13.2
- Kotlin: 2.2.20
- Java: 17
- Compile SDK: 36
- Target SDK: 35
- Min SDK: 26
- Media3: 1.8.0

## Funciones existentes en el código base
- Importación de videos.
- Reproducción y pausa.
- Vista previa.
- Control de posición.
- Recorte de inicio y final.
- Marcadores de división.
- Brillo y contraste.
- Zoom y rotación.
- Formatos Original, 9:16, 16:9, 1:1 y 4:5.
- Exportación MP4.
- Interfaz Creator Studio.

## Trabajo pendiente de implementación real
- Edición multipista y división efectiva de clips.
- Unión de clips.
- Pistas de audio y mezcla.
- Texto, títulos y subtítulos.
- Teleprompter.
- Grabación de cámara y voz.
- Procesamiento de audio.
- Herramientas de IA con modelos o servicios reales.

## Compilación
La compilación local requiere Android SDK configurado.
En este proyecto se puede compilar mediante GitHub Actions.

## Repositorio
https://github.com/cachorilla86-boop/SINTHARA.git

## Restauración
1. Extraer el respaldo TAR.GZ.
2. Entrar a SINTHARA_Android_Project.
3. Dar permiso: chmod +x gradlew
4. Recuperar el repositorio remoto si se necesita.
5. Compilar con GitHub Actions.
DOC

# 5. Revisar cambios
echo "[4/6] Revisando cambios..."

git status --short || true

# 6. Publicar para compilar APK
echo "[5/6] Preparando Git..."

git add app/src/main/java/com/sinthara/studio/MainActivity.kt
git add docs/SINTHARA_MASTER_README.md

if ! git diff --cached --quiet; then
    git commit -m "Fix preview zoom and add SINTHARA master documentation"
else
    echo "No hay cambios nuevos para confirmar."
fi

echo "[6/6] Publicación..."

if git remote get-url origin >/dev/null 2>&1; then
    git push origin main
    echo ""
    echo "Cambios enviados a GitHub."
    echo "Revisa Actions para obtener el APK."
else
    echo "No existe remote origin configurado."
    echo "Los cambios quedaron guardados localmente."
fi

echo ""
echo "=========================================="
echo "       PROCESO TERMINADO"
echo "=========================================="
echo "Respaldo: $BACKUP"
echo "Documentación: docs/SINTHARA_MASTER_README.md"
echo "Proyecto: $PROJECT"
0

