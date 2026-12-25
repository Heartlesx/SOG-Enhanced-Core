Add-Type -AssemblyName System.IO.Compression.FileSystem
function Extract-Library($archive, $entry, $output) {
    $zip = [IO.Compression.ZipFile]::OpenRead($archive)
    try {
        [IO.Compression.ZipFileExtensions]::ExtractToFile($zip.GetEntry($entry), (Join-Path $PWD $output), $true)
    } finally {
        $zip.Dispose()
    }
}
