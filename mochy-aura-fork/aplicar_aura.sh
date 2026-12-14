#!/usr/bin/env bash
# Instala o ACTUALIZA Aura en tu fork de Mochy-Music.
# Uso (dentro de la carpeta de tu fork):   bash /ruta/a/aplicar_aura.sh
# Sirve igual para un fork nuevo que para uno que ya tenga la versión anterior de Aura.
set -euo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
KT=app/src/main/kotlin/com/mochyy/mochymusic
[ -d "$KT" ] || { echo "Ejecuta esto DENTRO de la carpeta de tu fork de Mochy-Music."; exit 1; }

# 1) Archivos de Aura (son nuevos: se copian encima, así también actualiza la versión anterior)
cp -r "$HERE/files/app/." app/
echo "OK  archivos de Aura copiados"

# 2) Dos cambios mínimos en archivos de Mochy (solo si todavía no están)
apply_once () {  # $1 = archivo de Mochy, $2 = texto que ya existe si está aplicado, $3 = parche
  if grep -q "$2" "$1"; then
    echo "OK  $(basename "$1") ya tenía el cambio"
  elif git apply "$3" 2>/dev/null || git apply --3way "$3"; then
    echo "OK  $(basename "$1") modificado"
  else
    echo "ERROR: no pude modificar $1 (tu fork cambió esa zona). Pásale este mensaje a Claude."; exit 1
  fi
}
apply_once "$KT/constants/PreferenceKeys.kt" "AURA(" "$HERE/1_preferencekeys.patch"
apply_once "$KT/ui/player/styles/AlternatePlayerStyles.kt" "PlayerStyle.AURA" "$HERE/2_alternateplayerstyles.patch"

echo
echo "Listo. Siguiente:"
echo "  git checkout -B aura && git add -A && git commit -m 'Aura v2' && git push -u origin aura"
