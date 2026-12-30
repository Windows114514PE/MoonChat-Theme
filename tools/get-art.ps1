$ErrorActionPreference='Stop'
$folder=New-Item -Force -ItemType Directory -Path "$PSScriptRoot/../assets"
foreach ($line in Get-Content "$PSScriptRoot/assets.sha256") {
    $sha,$name=$line.Split(' ')
    $path=Join-Path $folder.FullName $name
    if (!(Test-Path -LiteralPath $path)) {
        Invoke-WebRequest -Uri "https://www.cho-kaguyahime.com/assets/img/character/$name" -OutFile $path
    }
    if ((Get-FileHash $path).Hash -ne $sha) {throw "Unexpected artwork: $name"}
}
