param(
    [string]$JavaHome = 'G:\java17',
    [string]$Libraries = 'G:\MC\PCL\.minecraft\libraries',
    [string]$GtJar = 'G:\MC\PCL\.minecraft\versions\Sky of Grind\mods\gtceu-1.20.1-7.4.1.jar'
)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$deps = @(
    'net\minecraft\client\1.20.1-20230612.114412\client-1.20.1-20230612.114412-srg.jar'
    'net\minecraftforge\mergetool\1.1.5\mergetool-1.1.5-api.jar'
    'org\spongepowered\mixin\0.8.5\mixin-0.8.5.jar'
    'net\minecraftforge\forge\1.20.1-47.4.3\forge-1.20.1-47.4.3-universal.jar'
    'net\minecraftforge\javafmllanguage\1.20.1-47.4.3\javafmllanguage-1.20.1-47.4.3.jar'
    'net\minecraftforge\eventbus\6.0.5\eventbus-6.0.5.jar'
)
$classpath = ($deps | ForEach-Object { Join-Path $Libraries $_ }) -join ';'
$utils = Join-Path (Split-Path $GtJar) 'gtmutils-2.7.1.jar'
Add-Type -AssemblyName System.IO.Compression.FileSystem
function Extract-Library($archive, $entry, $output) {
    $zip = [IO.Compression.ZipFile]::OpenRead($archive)
    try {
        [IO.Compression.ZipFileExtensions]::ExtractToFile($zip.GetEntry($entry), (Join-Path $PSScriptRoot $output), $true)
    } finally {
        $zip.Dispose()
    }
}
New-Item -ItemType Directory -Force -Path build | Out-Null
Extract-Library $GtJar 'META-INF/jarjar/ldlib-forge-1.20.1-1.0.40.b.jar' 'build\ldlib.jar'
Extract-Library $GtJar 'META-INF/jarjar/mixinextras-forge-0.5.2.jar' 'build\extras-forge.jar'
Extract-Library (Join-Path $PSScriptRoot 'build\extras-forge.jar') 'META-INF/jars/MixinExtras-0.5.2.jar' 'build\extras.jar'
$classpath += ";$GtJar;$utils;build\extras.jar;build\ldlib.jar"
$classes = Join-Path $PSScriptRoot 'build\classes'
New-Item -ItemType Directory -Force -Path $classes,'build\libs' | Out-Null
$sources = (Get-ChildItem src -Recurse -Filter *.java).FullName
& "$JavaHome\bin\javac.exe" --release 17 -encoding UTF-8 -proc:none -cp $classpath -d $classes $sources
if ($LASTEXITCODE) { throw 'Compile failed' }
$outputJar = 'build\libs\GTCEu-Recipe-Optimization-1.20.1-1.0.0-test.6.jar'
& "$JavaHome\bin\jar.exe" cfm $outputJar MANIFEST.MF -C $classes . -C resources . LICENSE
if ($LASTEXITCODE) { throw 'Packaging failed' }
Get-FileHash $outputJar
