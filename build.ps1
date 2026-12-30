param(
    [Parameter(Mandatory)][string]$Apk,
    [Parameter(Mandatory)][string]$Tools,
    [Parameter(Mandatory)][string]$AndroidJar,
    [Parameter(Mandatory)][string]$Deps,
    [string]$Build="$PSScriptRoot/build"
)
$ErrorActionPreference='Stop'
$PSNativeCommandUseErrorActionPreference=$true
if ($PSVersionTable.PSVersion -lt [version]'7.4') {throw 'Requires PowerShell 7.4+'}
if ((Get-FileHash $Apk).Hash -ne '9C95D2D2CE0C2D448DD199E061C5F17601A7325D9746E60CFCDC581057DBD1EF') {throw 'Unsupported input'}
foreach ($name in 'tools','stubout','module','moon') {
    New-Item -ItemType Directory -Force -Path "$Build/$name" | Out-Null
}
$code=(Get-ChildItem "$PSScriptRoot/src/*.java").FullName
javac -encoding UTF-8 -cp "$Deps/*" -d "$Build/tools" "$PSScriptRoot/tools/Build.java" "$PSScriptRoot/tools/Look.java"
javac -encoding UTF-8 -Xlint:-options --release 8 -d "$Build/stubout" "$PSScriptRoot/stub/tm/d8.java"
javac -encoding UTF-8 -Xlint:-options --release 8 -d "$Build/moon" -cp "$AndroidJar;$Build/stubout" $code
jar cf "$Build/module/theme.jar" -C "$Build/moon" .
java -cp "$Tools/lib/d8.jar" com.android.tools.r8.D8 --release --min-api 24 --lib $AndroidJar --classpath "$Build/stubout" --output "$Build/module" "$Build/module/theme.jar"
java -Xmx1800m -cp "$Build/tools;$Deps/*" Build $Apk $Build
python "$PSScriptRoot/tools/assemble.py" $Apk $Build "$PSScriptRoot/assets"
& "$Tools/zipalign.exe" -P 16 -f 4 "$Build/raw.apk" "$Build/aligned.apk"
& "$Tools/zipalign.exe" -P 16 -c 4 "$Build/aligned.apk"
