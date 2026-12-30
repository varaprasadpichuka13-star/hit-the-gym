# Run after assembling the release variant. Never generate a replacement key here.
$ErrorActionPreference = 'Stop'
$tools = Join-Path $env:ANDROID_HOME 'build-tools\36.1.0'
$store = Join-Path $env:LOCALAPPDATA 'FitnessRelease'
$expected = 'daaece8053395dcc7c479d6182aa8d03c437ee55734e219e0ac8354b5019c402'
$dir = Join-Path $PSScriptRoot 'app\build\outputs\apk\release'
$meta = Get-Content "$dir\output-metadata.json" -Raw | ConvertFrom-Json
if ($meta.applicationId -ne 'dev.resolution02.fitness' -or $meta.variantName -ne 'release' -or $meta.elements.Count -ne 1) {
    throw 'Expected one Fitness release APK.'
}
$version = $meta.elements[0].versionName
if ($version -notmatch '^[0-9.]+$') { throw 'Review version name.' }
$output = Join-Path $PSScriptRoot "..\release\Fitness-$version-release.apk"
if (Test-Path $output) { throw 'Release already exists. Review version before publishing.' }
$unsigned = "$dir\app-release-unsigned.apk"
$signed = "$dir\verified-fitness.apk"
$password = Get-Content "$store\password.dpapi" | ConvertTo-SecureString
try {
    $env:FITNESS_APK_PASSWORD = [Net.NetworkCredential]::new('', $password).Password
    & "$tools\apksigner.bat" sign --ks "$store\fitness.p12" --ks-key-alias fitness --ks-pass env:FITNESS_APK_PASSWORD --v4-signing-enabled false --out $signed $unsigned
    if ($LASTEXITCODE) { throw 'Signing failed.' }
} finally {
    $env:FITNESS_APK_PASSWORD = $null
    $password.Dispose()
}
$report = & "$tools\apksigner.bat" verify --verbose --print-certs $signed
if ($LASTEXITCODE -or $report -notcontains "Signer #1 certificate SHA-256 digest: $expected" -or $report -notcontains 'Number of signers: 1') {
    throw 'Signature or permanent certificate check failed.'
}
$report | Select-String 'Verified using|Number of signers'
& "$tools\zipalign.exe" -c -P 16 4 $signed
if ($LASTEXITCODE) { throw 'Alignment check failed.' }
New-Item -ItemType Directory -Force -Path (Split-Path $output) | Out-Null
[IO.File]::Copy($signed, $output, $false)
Get-FileHash $output
