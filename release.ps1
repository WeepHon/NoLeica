$ErrorActionPreference='Stop'
$PSNativeCommandUseErrorActionPreference=$true
$bt="$env:ANDROID_HOME/build-tools/34.0.0"
gradle -p $PSScriptRoot :app:assembleRelease @args
$app="$PSScriptRoot/app"
$out="$app/build/outputs/apk/release"
$tmp=New-Item -Type Directory "$app/build/$([guid]::NewGuid())"
$r8=$env:R8_JAR
if(!$r8){
    $r8="$app/build/r8.jar"
    Invoke-WebRequest 'https://storage.googleapis.com/r8-releases/raw/8.8.34/r8.jar' -OutFile $r8
}
if((Get-FileHash $r8).Hash -ne '84F28F3934F983AF27939460E6B7B5E617530BCF8D61D9F72BB035B6819EC900'){throw 'R8 checksum mismatch'}
java -cp $r8 com.android.tools.r8.D8 --min-api 34 --lib "$env:ANDROID_HOME/platforms/android-34/android.jar" --output $tmp.FullName "$app/libs/service.jar" "$app/libs/interface.jar"
Copy-Item "$out/app-release-unsigned.apk" "$tmp/raw.apk"
$zip=[IO.Compression.ZipFile]::Open("$tmp/raw.apk",'Update')
try {
    $i=2
    while($zip.GetEntry("classes$i.dex")){$i++}
    [void][IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip,"$tmp/classes.dex","classes$i.dex",'NoCompression')
}finally{$zip.Dispose()}
& "$bt/zipalign.exe" -f 4 "$tmp/raw.apk" "$out/NoLeica-unsigned.apk"
