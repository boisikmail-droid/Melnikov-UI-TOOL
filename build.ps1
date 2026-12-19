[CmdletBinding()]
param([switch]$Personal, [string]$Sdk=$env:ANDROID_HOME, [string]$Jdk=$env:JAVA_HOME)
$ErrorActionPreference='Stop'
function Check-Exit { if ($LASTEXITCODE -ne 0) { throw "Tool failed ($LASTEXITCODE)" } }
Push-Location $PSScriptRoot
$previousJava=$env:JAVA_HOME
$previousPath=$env:Path
try {
    if (Test-Path .local/sdk/android-14/aapt2.exe) {
        $tools=(Resolve-Path .local/sdk/android-14).Path
        $android=(Resolve-Path .local/sdk/android-34*/android.jar).Path
        $Jdk=(Resolve-Path .local/sdk/jdk17*).Path
    } else {
        if (!$Sdk -or !$Jdk) { throw 'Set ANDROID_HOME and JAVA_HOME or pass -Sdk and -Jdk.' }
        $tools=Join-Path $Sdk 'build-tools/34.0.0'
        $android=Join-Path $Sdk 'platforms/android-34/android.jar'
    }
    $env:JAVA_HOME=$Jdk
    $env:Path="$Jdk\bin;$previousPath"
    $build="build/$([guid]::NewGuid().ToString('N'))"
    New-Item -ItemType Directory -Force "$build/classes",'.local/signing','dist' | Out-Null
    javac -encoding UTF-8 -source 8 -target 8 -bootclasspath $android -d "$build/classes" app/Main.java
    Check-Exit
    jar --create --file "$build/classes.jar" -C "$build/classes" .
    Check-Exit
    & "$tools/d8.bat" --min-api 26 --lib $android --output $build "$build/classes.jar"
    Check-Exit
    $res="$build/res"
    Copy-Item app/res $res -Recurse
    if ($Personal -and (Test-Path .local/tiles)) {
        New-Item -ItemType Directory -Force "$res/drawable-nodpi" | Out-Null
        foreach ($tile in 'kerch.png','btphoto.png') {
            if (Test-Path ".local/tiles/$tile") { Copy-Item ".local/tiles/$tile" "$res/drawable-nodpi" }
        }
    }
    & "$tools/aapt2.exe" compile --dir $res -o "$build/res.zip"
    Check-Exit
    $assets=@()
    $output='dist/Melnikov-UI-TOOL.apk'
    if ($Personal) {
        $images=Get-ChildItem -LiteralPath .local/slides -File | Where-Object Extension -in '.jpg','.jpeg','.png','.webp' | Sort-Object Name
        if (!$images) { throw 'No images in .local/slides' }
        New-Item -ItemType Directory "$build/photos" | Out-Null
        $i=0
        foreach ($image in $images) {Copy-Item -LiteralPath $image.FullName -Destination ("$build/photos/{0:D4}{1}" -f $i++, $image.Extension.ToLowerInvariant())}
        $assets=@('-A',"$build/photos")
        $output='dist/Melnikov-UI-TOOL-personal.apk'
    }
    & "$tools/aapt2.exe" link @assets -I $android --manifest app/AndroidManifest.xml -o "$build/base.apk" "$build/res.zip"
    Check-Exit
    Push-Location $build
    try { & "$tools/aapt.exe" add base.apk classes.dex; Check-Exit } finally { Pop-Location }
    $key='.local/signing/spektr.jks'
    $pass='.local/signing/key.dpapi'
    if (!(Test-Path $key) -and !(Test-Path $pass)) {
        $env:MEL_SIGN=[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(24))
        $env:MEL_SIGN | ConvertTo-SecureString -AsPlainText -Force | ConvertFrom-SecureString | Set-Content $pass
        keytool -genkeypair -keystore $key -storepass:env MEL_SIGN -alias spektr -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=Melnikov UI TOOL'
        Check-Exit
    }
    $env:MEL_SIGN=[Net.NetworkCredential]::new('',(Get-Content $pass | ConvertTo-SecureString)).Password
    & "$tools/zipalign.exe" -f 4 "$build/base.apk" "$build/aligned.apk"
    Check-Exit
    & "$tools/apksigner.bat" sign --ks $key --ks-pass env:MEL_SIGN --v4-signing-enabled false --out $output "$build/aligned.apk"
    Check-Exit
    & "$tools/apksigner.bat" verify --verbose $output
    Check-Exit
    Get-FileHash $output
} finally {
    $env:MEL_SIGN=$null
    $env:JAVA_HOME=$previousJava
    $env:Path=$previousPath
    Pop-Location
}
