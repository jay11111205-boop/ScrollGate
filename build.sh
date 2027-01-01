#!/bin/bash
# Copyright (c) 2027 Jay Parmar. All rights reserved. Made by Jay Parmar.
# Needs $T holding root/ (aapt2, zipalign), r8.jar, ecj.jar, apksigner.jar, core-lambda-stubs.jar, platform/android-11/android.jar
set -e
T=${T:-$HOME/tools}; cd "$(dirname "$0")"
export LD_LIBRARY_PATH=$(find $T/root -name '*.so*' -printf '%h\n' | sort -u | tr '\n' ':')
AJ=$T/platform/android-11/android.jar
O=$(mktemp -d); mkdir -p $O/classes $O/dex $O/test
java -jar $T/ecj.jar -nowarn -11 -d $O/test src/com/jay/scrollgate/{Limiter,Rules,Master}.java test/Test.java && java -cp $O/test Test
$T/root/usr/bin/aapt2 compile --dir res -o $O/res.zip
$T/root/usr/bin/aapt2 link -I $AJ --manifest AndroidManifest.xml -o $O/base.apk $O/res.zip --java $O/gen
java -jar $T/ecj.jar -nowarn -1.8 -bootclasspath $AJ:$T/core-lambda-stubs.jar -d $O/classes src/com/jay/scrollgate/*.java
java -cp $T/r8.jar com.android.tools.r8.D8 --min-api 26 --lib $AJ --output $O/dex $(find $O/classes -name '*.class')
(cd $O/dex && python3 -c "import zipfile;z=zipfile.ZipFile('../base.apk','a',zipfile.ZIP_DEFLATED);z.write('classes.dex')")
$T/root/usr/bin/zipalign -f 4 $O/base.apk $O/aligned.apk
[ -f signing.keystore ] || keytool -genkeypair -keystore signing.keystore -storepass android -keypass android -alias key -keyalg RSA -validity 10000 -dname CN=ScrollGate
java -jar $T/apksigner.jar sign --ks signing.keystore --ks-pass pass:android --v4-signing-enabled false --out $O/signed.apk $O/aligned.apk; cat $O/signed.apk > ScrollGate.apk
java -jar $T/apksigner.jar verify ScrollGate.apk && echo SIGNED
