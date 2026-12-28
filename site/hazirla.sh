#!/bin/sh
# Natro'ya yüklenecek zip'i hazırlar: sh hazirla.sh <gizli-klasör-adı> <yeni-çıktı-dizini> [ilaclar.json]
# Klasör adı ve ilaç listesi gizlidir, bu herkese açık depoya yazılmaz.
set -e
AD="${1:?klasör adı}"; C="${2:?çıktı dizini}"; K="$(cd "$(dirname "$0")" && pwd)"
[ ! -e "$C" ] || { echo "$C zaten var, yeni bir dizin verin"; exit 1; }
mkdir -p "$C/$AD/veri"
cp "$K"/index.html "$K"/api.php "$K"/sw.js "$K"/manifest.webmanifest "$K"/kalp-*.png "$C/$AD/"
[ -z "$3" ] || { printf '<?php http_response_code(404); exit; ?>\n'; cat "$3"; } > "$C/$AD/baslangic.php"
printf 'Options -Indexes\nDirectoryIndex index.html\nAddType application/manifest+json .webmanifest\n' > "$C/$AD/.htaccess"
printf 'Require all denied\n' > "$C/$AD/veri/.htaccess"
(cd "$C" && zip -qr "$AD.zip" "$AD"); echo "$C/$AD.zip"
