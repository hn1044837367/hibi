param([string]$tools="$env:ANDROID_HOME/build-tools/35.0.0", [string]$platform="$env:ANDROID_HOME/platforms/android-35/android.jar")
$ErrorActionPreference='Stop'
$tools=(Resolve-Path $tools).Path
$platform=(Resolve-Path $platform).Path
$env:Path="$env:JAVA_HOME/bin;$tools;$env:Path"
Set-Location $PSScriptRoot
New-Item -ItemType Directory -Force build/classes | Out-Null
Set-Location build
function Confirm-Tool { if ($LASTEXITCODE -ne 0){throw "Build failed $LASTEXITCODE"} }
aapt2 compile --dir ../res -o compiled.zip
Confirm-Tool
Copy-Item -LiteralPath $platform -Destination android.jar -Force
aapt2 link -I android.jar --manifest ../AndroidManifest.xml -A ../assets -0 mp3 --java . -o base.apk compiled.zip
Confirm-Tool
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$platform;$tools/core-lambda-stubs.jar" -d classes ../src/Main.java ../src/Player.java
Confirm-Tool
jar cf code.jar -C classes .
java -cp "$tools/lib/d8.jar" com.android.tools.r8.D8 --lib $platform --min-api 26 --output . code.jar
Confirm-Tool
aapt add base.apk classes.dex
Confirm-Tool
python ../normalize.py
Confirm-Tool
zipalign -f -p 4 base.apk aligned.apk
Confirm-Tool

if (!(Test-Path debug.jks)) {
 keytool -genkeypair -keystore debug.jks -alias debug -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Local Debug" -storepass android -keypass android
 Confirm-Tool
}
java -jar "$tools/lib/apksigner.jar" sign --ks debug.jks --ks-pass pass:android --v4-signing-enabled false --out Hibi-debug.apk aligned.apk
Confirm-Tool
java -jar "$tools/lib/apksigner.jar" verify Hibi-debug.apk
Confirm-Tool

