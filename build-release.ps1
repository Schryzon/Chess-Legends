param(
    [string]$Version = "1.0.0"
)

$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $repoRoot

$appName = "Chess Legends Beng Beng"
$distRoot = Join-Path $repoRoot "dist"
$stageDir = Join-Path $distRoot "stage"
$classesDir = Join-Path $stageDir "classes"
$inputDir = Join-Path $stageDir "input"
$runtimeDir = Join-Path $stageDir "runtime"
$releaseDest = Join-Path $distRoot "release"
$appImageDir = Join-Path $releaseDest $appName
$zipPath = Join-Path $distRoot ("Chess-Legends-Beng-Beng-v{0}-windows-x64.zip" -f $Version)

$driverJar = Get-ChildItem (Join-Path $repoRoot "lib") -Filter "mariadb-java-client-*.jar" | Select-Object -First 1
if (-not $driverJar) {
    throw "MariaDB JDBC driver JAR not found in lib/"
}
$iconFile = Join-Path $repoRoot "assets\App-Icon.ico"
if (-not (Test-Path $iconFile)) {
    throw "Windows icon not found: $iconFile"
}

Write-Host "[1/6] Cleaning dist/..."
if (Test-Path $distRoot) {
    Remove-Item -Recurse -Force $distRoot
}
New-Item -ItemType Directory -Force -Path $classesDir, $inputDir, $releaseDest | Out-Null

Write-Host "[2/6] Compiling Java sources..."
$sourcesFile = Join-Path $stageDir "sources.txt"
Get-ChildItem -Path (Join-Path $repoRoot "src\main\java") -Recurse -Filter "*.java" |
    ForEach-Object { '"' + $_.FullName.Replace('\', '/') + '"' } |
    Set-Content -Encoding ASCII $sourcesFile

javac --release 21 -encoding UTF-8 -cp $driverJar.FullName -d $classesDir "@$sourcesFile"
if ($LASTEXITCODE -ne 0) {
    throw "javac compilation failed"
}

Write-Host "[3/6] Bundling assets, sounds, and default database config into chess-legends.jar..."
$stagedAssets = Join-Path $classesDir "assets"
$stagedSounds = Join-Path $stagedAssets "sounds"
$stagedDb = Join-Path $classesDir "database"
New-Item -ItemType Directory -Force -Path $stagedSounds, $stagedDb | Out-Null

foreach ($img in @("App-Icon.png", "Logo-Wide.png", "Logo-1-1.png")) {
    $srcImg = Join-Path $repoRoot ("assets\" + $img)
    if (Test-Path $srcImg) {
        Copy-Item $srcImg $stagedAssets
    }
}
Get-ChildItem (Join-Path $repoRoot "assets\sounds") -Filter "*.wav" | ForEach-Object {
    Copy-Item $_.FullName $stagedSounds
}
Copy-Item (Join-Path $repoRoot "database\db.properties") $stagedDb

$manifestFile = Join-Path $stageDir "MANIFEST.MF"
@(
    "Manifest-Version: 1.0",
    "Main-Class: chesslegends.app.Main",
    ("Class-Path: " + $driverJar.Name),
    ""
) | Set-Content -Encoding ASCII $manifestFile

$mainJar = Join-Path $inputDir "chess-legends.jar"
jar cfm $mainJar $manifestFile -C $classesDir .
if ($LASTEXITCODE -ne 0) {
    throw "jar packaging failed"
}
Copy-Item $driverJar.FullName (Join-Path $inputDir $driverJar.Name)

Write-Host "[4/6] Building trimmed JDK 21 runtime image via jlink..."
$modules = "java.base,java.desktop,java.logging,java.management,java.naming,java.security.jgss,java.sql,jdk.crypto.ec,jdk.net"
jlink `
    --add-modules $modules `
    --strip-debug `
    --no-man-pages `
    --no-header-files `
    --compress=zip-6 `
    --output $runtimeDir
if ($LASTEXITCODE -ne 0) {
    throw "jlink failed"
}

Write-Host "[5/6] Packaging native Windows executable via jpackage..."
jpackage `
    --type app-image `
    --name $appName `
    --app-version $Version `
    --vendor "Universitas Mataram OOP Practicum" `
    --description "Chess Legends: Beng Beng - Tactical 8x8 Chess with 6 Signature Skills" `
    --icon $iconFile `
    --runtime-image $runtimeDir `
    --input $inputDir `
    --main-jar "chess-legends.jar" `
    --main-class "chesslegends.app.Main" `
    --dest $releaseDest
if ($LASTEXITCODE -ne 0) {
    throw "jpackage failed"
}

Write-Host "[6/6] Adding editable database config, schema, README, and creating portable zip..."
$releaseDbDir = Join-Path $appImageDir "database"
New-Item -ItemType Directory -Force -Path $releaseDbDir | Out-Null
Copy-Item (Join-Path $repoRoot "database\db.properties") $releaseDbDir
Copy-Item (Join-Path $repoRoot "database\schema.sql") $releaseDbDir

$readmeLines = @(
    "Chess Legends: Beng Beng v$Version (Windows x64 Portable Release)",
    "================================================================",
    "",
    "Quick Start:",
    "1. Extract this entire folder anywhere on Windows 10/11.",
    "2. Double-click 'Chess Legends Beng Beng.exe' (no separate Java install required).",
    "",
    "MariaDB Ranked Mode Setup (Optional; Guest Mode works offline automatically):",
    "1. Ensure MariaDB or MySQL is running locally on port 3306.",
    "2. Import database\schema.sql into your MariaDB server:",
    "     mariadb -u root < database\schema.sql",
    "3. Default credentials are in database\db.properties (user=root, empty password).",
    "   To customize host, port, user, or password, edit database\db.properties or",
    "   create a db.local.properties file in this folder beside the .exe."
)
$readmeLines | Set-Content -Encoding UTF8 (Join-Path $appImageDir "RELEASE_README.txt")

Compress-Archive -Path $appImageDir -DestinationPath $zipPath -Force

$exePath = Join-Path $appImageDir ($appName + ".exe")
$exeInfo = Get-Item $exePath
$zipInfo = Get-Item $zipPath
Write-Host ""
Write-Host ("BUILD COMPLETE:")
Write-Host ("  Executable : {0} ({1:N0} bytes)" -f $exeInfo.FullName, $exeInfo.Length)
Write-Host ("  PortableZip: {0} ({1:N2} MB)" -f $zipInfo.FullName, ($zipInfo.Length / 1MB))
