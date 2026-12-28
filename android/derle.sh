#!/bin/bash
# Gerekenler: JDK 17+, apt: aapt apksigner zipalign dalvik-exchange
# assets/ilaclar.json varsa liste uygulamaya hazır yüklenir (depoya girmez).
set -e; cd "$(dirname "$0")"; mkdir -p lib; rm -rf build; mkdir -p build/gen build/cls
V=14-robolectric-10818077; J=lib/android-all.jar
[ -f $J ] || curl -fsSL -o $J https://repo1.maven.org/maven2/org/robolectric/android-all/$V/android-all-$V.jar
KS=${ANAHTAR:-$HOME/ilac.keystore}
[ -f "$KS" ] || keytool -genkeypair -keystore "$KS" -storepass ilactakip -alias a -keyalg RSA -keysize 2048 -validity 10000 -dname CN=IlacSaati
aapt package -f -m -J build/gen -M AndroidManifest.xml -S res -A assets -I $J -F build/a.apk
javac -nowarn --release 8 -encoding UTF-8 -cp $J -d build/cls $(find src build/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/cls
(cd build && aapt add a.apk classes.dex >/dev/null)
zipalign -f 4 build/a.apk build/b.apk
apksigner sign --ks "$KS" --ks-pass pass:ilactakip --min-sdk-version 26 --out build/IlacSaati.apk build/b.apk
apksigner verify --verbose build/IlacSaati.apk; ls -l build/IlacSaati.apk
