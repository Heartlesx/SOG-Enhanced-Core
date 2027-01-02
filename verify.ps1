param(
    [string]$JavaHome,
    [string]$Libraries,
    [string]$GtJar
)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
. .\scripts\paths.ps1
. .\scripts\extract.ps1
$mods = Split-Path $GtJar
$jar = (Resolve-Path 'build\libs\SOG-Enhanced-Core-1.20.1-0.0.1.jar').Path
$work = Join-Path $PSScriptRoot 'build\verify'
if (Test-Path -LiteralPath $work) {
    $item = Get-Item -LiteralPath $work
    if ($item.FullName -ne $work -or $item.LinkType -or (Get-Item build).LinkType) { throw 'Unexpected verify path' }
    Remove-Item -LiteralPath $work -Recurse -Force
}
New-Item -ItemType Directory -Path $work | Out-Null
Extract-Library (Join-Path $mods 'extendedae_plus-1.6.4.jar') 'META-INF/jars/mixinextras-forge-0.5.4.jar' 'build\verify\forge.jar'
Extract-Library "$work\forge.jar" 'META-INF/jars/MixinExtras-0.5.4.jar' 'build\verify\extras.jar'
$libs = Get-ChildItem $Libraries -Recurse -File | Where-Object { $_.Name -match '^(asm(-tree|-util|-analysis|-commons)?-9.6|launchwrapper-1.12|mixin-0.8.5|log4j-(api|core)-2.17.0|guava-31.1-jre|gson-2.10.1|jopt-simple-5.0.4|commons-io-2.11.0|failureaccess-1.0.1)\.jar$' }
$cp = ($libs.FullName -join ';') + ";$work;$work\extras.jar;$jar;$GtJar;$mods\gtmutils-2.7.1.jar;$PSScriptRoot\build\ldlib.jar"
$cp += ";$aeJar;$emiJar;$Libraries\it\unimi\dsi\fastutil\8.5.9\fastutil-8.5.9.jar"
$cp += ";$Libraries\net\minecraftforge\forge\1.20.1-47.4.3\forge-1.20.1-47.4.3-universal.jar"
$cp += ";$Libraries\net\minecraft\client\1.20.1-20230612.114412\client-1.20.1-20230612.114412-srg.jar"
$torch = Get-ChildItem -LiteralPath $mods -File -Filter 'Torcherino-forge-1.20.1-*.jar'
if ($torch) { $cp += ';' + ($torch.FullName -join ';') }
& "$JavaHome\bin\javac.exe" -proc:none -encoding UTF-8 -cp $cp -d $work tests\mixin\Check.java
if ($LASTEXITCODE) { throw 'Mixin check compilation failed' }
$files = (Get-ChildItem tests\fixtures,tests\regression,tests\benchmark -Recurse -Filter *.java).FullName
Push-Location $work
try {
    & "$JavaHome\bin\java.exe" -cp $cp Check
    if ($LASTEXITCODE) { throw 'Mixin transformation failed' }
    & "$JavaHome\bin\java.exe" -cp $cp Check client
    if ($LASTEXITCODE) { throw 'EMI client transformation failed' }
    # Keep simulated handlers out of the real transformation classpath.
    $cp = "$jar;extras.jar;fixtures;$Libraries\it\unimi\dsi\fastutil\8.5.9\fastutil-8.5.9.jar"
    & "$JavaHome\bin\javac.exe" -proc:none -nowarn -encoding UTF-8 -cp $cp -d fixtures $files
    if ($LASTEXITCODE) { throw 'Fixture compilation failed' }
    $pkg = 'com.extrarawstyle.sogcore.mixin.gtceu.recipe'
    foreach ($test in 'Verify','CircuitTest','SecEmiAliasTest',"$pkg.Flow","$pkg.BusTest","$pkg.Layout") {
        & "$JavaHome\bin\java.exe" -ea -cp $cp $test
        if ($LASTEXITCODE) { throw "Test failed: $test" }
    }
} finally {
    Pop-Location
}
