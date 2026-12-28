$config = Join-Path $PSScriptRoot '..\local.paths.psd1'
if (Test-Path -LiteralPath $config) {
    $paths = Import-PowerShellDataFile -LiteralPath $config
    if (!$JavaHome) { $JavaHome = $paths.JavaHome }
    if (!$Libraries) { $Libraries = $paths.Libraries }
    if (!$GtJar) { $GtJar = $paths.GtJar }
}
if (!$JavaHome) { $JavaHome = $env:JAVA_HOME }
if (!$JavaHome -or !$Libraries -or !$GtJar) {
    throw 'Supply -JavaHome <JDK 17> -Libraries <Minecraft libraries> -GtJar <GTCEu jar> or set these keys in local.paths.psd1.'
}
$modDir = Split-Path $GtJar
$aeJar = (Get-ChildItem -LiteralPath $modDir -Filter '*appliedenergistics2-forge-15.4.12.jar').FullName
$emiJar = Join-Path $modDir 'emi-unofficial-2.1.2-1.20.1-forge.jar'
