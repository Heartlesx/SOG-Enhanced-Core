param(
    [string]$JavaHome,
    [string]$Libraries,
    [string]$GtJar
)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
. .\scripts\paths.ps1
$deps = @(
    'it\unimi\dsi\fastutil\8.5.9\fastutil-8.5.9.jar'
    'com\mojang\datafixerupper\6.0.8\datafixerupper-6.0.8.jar'
    'com\mojang\brigadier\1.1.8\brigadier-1.1.8.jar'
    'net\minecraftforge\fmlcore\1.20.1-47.4.3\fmlcore-1.20.1-47.4.3.jar'
    'net\minecraft\client\1.20.1-20230612.114412\client-1.20.1-20230612.114412-srg.jar'
    'net\minecraftforge\mergetool\1.1.5\mergetool-1.1.5-api.jar'
    'org\spongepowered\mixin\0.8.5\mixin-0.8.5.jar'
    'net\minecraftforge\forge\1.20.1-47.4.3\forge-1.20.1-47.4.3-universal.jar'
    'net\minecraftforge\javafmllanguage\1.20.1-47.4.3\javafmllanguage-1.20.1-47.4.3.jar'
    'net\minecraftforge\eventbus\6.0.5\eventbus-6.0.5.jar'
)
$classpath = ($deps | ForEach-Object { Join-Path $Libraries $_ }) -join ';'
$utils = Join-Path (Split-Path $GtJar) 'gtmutils-2.7.1.jar'
. .\scripts\extract.ps1
New-Item -ItemType Directory -Force -Path build | Out-Null
Extract-Library $GtJar 'META-INF/jarjar/ldlib-forge-1.20.1-1.0.40.b.jar' 'build\ldlib.jar'
Extract-Library $GtJar 'META-INF/jarjar/Registrate-MC1.20-1.3.11.jar' 'build\registrate.jar'
Extract-Library $GtJar 'META-INF/jarjar/mixinextras-forge-0.5.2.jar' 'build\extras-forge.jar'
Extract-Library (Join-Path $PSScriptRoot 'build\extras-forge.jar') 'META-INF/jars/MixinExtras-0.5.2.jar' 'build\extras.jar'
$classpath += ";$GtJar;$utils;$aeJar;$emiJar;build\extras.jar;build\ldlib.jar;build\registrate.jar"
$classes = Join-Path $PSScriptRoot 'build\classes'
if (Test-Path -LiteralPath $classes) {
    $item = Get-Item -LiteralPath $classes
    if ($item.FullName -ne $classes -or $item.LinkType -or (Get-Item build).LinkType) { throw 'Unexpected classes path' }
    Remove-Item -LiteralPath $classes -Recurse -Force
}
New-Item -ItemType Directory -Force -Path $classes,'build\libs' | Out-Null
$sources = (Get-ChildItem src -Recurse -Filter *.java).FullName
& "$JavaHome\bin\javac.exe" --release 17 -encoding UTF-8 -proc:none -cp $classpath -d $classes $sources
if ($LASTEXITCODE) { throw 'Compile failed' }
$outputJar = 'build\libs\SOG-Enhanced-Core-1.20.1-0.0.1.jar'
& "$JavaHome\bin\jar.exe" cfm $outputJar MANIFEST.MF -C $classes . -C resources . LICENSE
if ($LASTEXITCODE) { throw 'Packaging failed' }
$archive = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $outputJar).Path)
try {
    $entry = $archive.GetEntry('pack.mcmeta')
    if (!$entry) { throw 'Missing pack.mcmeta at jar root' }
    $reader = [IO.StreamReader]::new($entry.Open())
    try {
        $pack = (ConvertFrom-Json -InputObject $reader.ReadToEnd()).pack
        if ($pack.pack_format -ne 15 -or [string]::IsNullOrWhiteSpace($pack.description)) {
            throw 'Invalid pack.mcmeta for Minecraft 1.20.1'
        }
    } finally {
        $reader.Dispose()
    }
} finally {
    $archive.Dispose()
}
Get-FileHash $outputJar
