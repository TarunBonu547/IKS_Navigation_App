$ErrorActionPreference = "Stop"

$packageName = "com.example.iksnavigationapp"
$remoteFilesDir = "/sdcard/Android/data/$packageName/files"

$devices = @(adb devices -l | Select-String "^\S+\s+device\b")
if ($devices.Count -ne 1) {
    throw "Expected exactly one authorized adb device; found $($devices.Count)."
}
$deviceId = ($devices[0].Line -split "\s+")[0]

$mapFile = Join-Path $PSScriptRoot "offline-assets\hyderabad.map"
$cityPbfFile = Join-Path $PSScriptRoot "offline-assets\routing_data_city_core.osm.pbf"
$pbfFile = Join-Path $PSScriptRoot "offline-assets\routing_data.pbf"

if (-not (Test-Path $mapFile)) { throw "Missing $mapFile" }
if (-not (Test-Path $pbfFile)) { throw "Missing $pbfFile" }

adb -s $deviceId shell mkdir -p "$remoteFilesDir"
adb -s $deviceId push "$mapFile" "$remoteFilesDir/hyderabad.map"
adb -s $deviceId push "$pbfFile" "$remoteFilesDir/routing_data.pbf"
if (Test-Path $cityPbfFile) {
    adb -s $deviceId push "$cityPbfFile" "$remoteFilesDir/routing_data_city_core.osm.pbf"
}

Write-Host "Offline assets pushed to $remoteFilesDir on $deviceId"
