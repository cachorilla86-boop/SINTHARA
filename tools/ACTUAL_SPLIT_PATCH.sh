#!/data/data/com.termux/files/usr/bin/bash
set -Eeuo pipefail

MAIN="app/src/main/java/com/sinthara/studio/MainActivity.kt"
BACKUP="$HOME/SINTHARA_PRE_SPLIT_$(date +%Y%m%d_%H%M%S).tar.gz"

echo "SINTHARA - INSTALACION DE DIVISION REAL"

tar -czf "$BACKUP" \
  --exclude='./.gradle' \
  --exclude='*/build' \
  -C "$PWD" .

python3 - "$MAIN" <<'PY'
from pathlib import Path
import sys

p = Path(sys.argv[1])
s = p.read_text()

if "import androidx.media3.transformer.EditedMediaItemSequence" not in s:
    anchor = "import androidx.media3.transformer.*"
    if anchor not in s:
        raise SystemExit("No se encontro el import de Transformer.")
    s = s.replace(
        anchor,
        anchor + "\nimport androidx.media3.transformer.EditedMediaItemSequence",
        1
    )

start = s.find("                                val clippedMediaItem = MediaItem.Builder()")
end_marker = "                                transformer.start(editedItem, outputFile.absolutePath)"
end = s.find(end_marker, start)

if start < 0 or end < 0:
    raise SystemExit(
        "No se reconocio el bloque de exportacion. "
        "No se modifico el archivo."
    )

end += len(end_marker)

replacement = r'''
                                val cutBoundaries = (
                                    listOf(trimStartMs) +
                                    splitPoints
                                        .filter { it > trimStartMs && it < trimEndMs }
                                        .distinct()
                                        .sorted() +
                                    listOf(trimEndMs)
                                )

                                val videoEffects =
                                    mutableListOf<androidx.media3.common.Effect>()

                                videoEffects.add(Brightness(brightness))
                                videoEffects.add(Contrast(contrast))
                                videoEffects.add(
                                    ScaleAndRotateTransformation.Builder()
                                        .setScale(zoom, zoom)
                                        .setRotationDegrees(rotation)
                                        .build()
                                )

                                if (outputAspect > 0f) {
                                    videoEffects.add(
                                        Presentation.createForAspectRatio(
                                            outputAspect,
                                            Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                                        )
                                    )
                                }

                                val exportEffects = Effects(
                                    emptyList(),
                                    videoEffects
                                )

                                val segments = cutBoundaries
                                    .zipWithNext()
                                    .filter { (start, end) -> end - start >= 100L }
                                    .map { (start, end) ->
                                        val segmentMediaItem = MediaItem.Builder()
                                            .setUri(inputUri)
                                            .setClippingConfiguration(
                                                MediaItem.ClippingConfiguration.Builder()
                                                    .setStartPositionMs(start)
                                                    .setEndPositionMs(end)
                                                    .build()
                                            )
                                            .build()

                                        EditedMediaItem.Builder(segmentMediaItem)
                                            .setEffects(exportEffects)
                                            .build()
                                    }

                                if (segments.isEmpty()) {
                                    throw IllegalArgumentException(
                                        "No hay segmentos validos para exportar."
                                    )
                                }

                                val videoSequence =
                                    EditedMediaItemSequence.withAudioAndVideoFrom(segments)

                                val composition =
                                    TransformerComposition.Builder(videoSequence).build()

                                transformer.start(composition, outputFile.absolutePath)'''

s = s[:start] + replacement + s[end:]
p.write_text(s)
print("Division real integrada en la exportacion.")
PY

git add "$MAIN" tools/ACTUAL_SPLIT_PATCH.sh
git commit -m "Implement real split segments in video export"
git push origin main

echo ""
echo "ACTUALIZACION ENVIADA A GITHUB"
echo "Respaldo: $BACKUP"
