<#
.SYNOPSIS
    Construit l'application de bureau Garéo pour Windows (Gareo.exe, Java inclus).

.DESCRIPTION
    L'exe ne contient que l'interface (mode --gui) : il se connecte à l'API Garéo hébergée sur un serveur,
    dont l'adresse est fixée ici (-ApiUrl). Les utilisateurs n'ont rien à installer ni à configurer.

    -Type app-image : dossier target\dist\Gareo\ avec Gareo.exe (à zipper et partager). Aucun outil en plus.
    -Type exe       : installateur target\dist\Gareo-<version>.exe (raccourcis menu Démarrer et bureau,
                      désinstallation). Demande le WiX Toolset 3 ou 4+ installé (https://wixtoolset.org).

.EXAMPLE
    .\packaging\construire-exe.ps1 -ApiUrl https://api.mon-domaine.fr/api/v1
    .\packaging\construire-exe.ps1 -ApiUrl https://api.mon-domaine.fr/api/v1 -Type exe -Version 1.1.0
    .\packaging\construire-exe.ps1      # serveur local http://localhost:7070/api/v1, pour tester
#>
param(
    [string]$ApiUrl = "http://localhost:7070/api/v1",
    [ValidateSet("app-image", "exe")]
    [string]$Type = "app-image",
    # Trois nombres (exigé par Windows) ; l'incrémenter à chaque version publiée pour que l'installateur mette à jour
    [ValidatePattern('^\d+\.\d+\.\d+$')]
    [string]$Version = "1.0.0"
)

$ErrorActionPreference = "Stop"
$racine = Split-Path $PSScriptRoot -Parent
Set-Location $racine

# ---------- Outils : JDK (jpackage, jdeps) et Maven ----------
function Find-Jdk {
    $candidats = @()
    if ($env:JAVA_HOME) { $candidats += $env:JAVA_HOME }
    $candidats += Get-ChildItem "$env:USERPROFILE\.jdks" -Directory -ErrorAction SilentlyContinue |
            Where-Object { $_.Name -notlike ".*" } | Sort-Object Name -Descending | ForEach-Object FullName
    $candidats += Get-ChildItem "C:\Program Files\Java", "C:\Program Files\Eclipse Adoptium" -Directory -ErrorAction SilentlyContinue |
            Sort-Object Name -Descending | ForEach-Object FullName
    foreach ($c in $candidats) {
        if (Test-Path (Join-Path $c "bin\jpackage.exe")) { return $c }
    }
    throw "JDK 17+ introuvable (jpackage.exe). Définis JAVA_HOME vers un JDK complet."
}

function Find-Maven {
    $mvn = Get-Command mvn -ErrorAction SilentlyContinue
    if ($mvn) { return $mvn.Source }
    $intellij = Get-ChildItem "$env:LOCALAPPDATA\Programs", "C:\Program Files\JetBrains" -Recurse -Filter mvn.cmd -ErrorAction SilentlyContinue |
            Select-Object -First 1
    if ($intellij) { return $intellij.FullName }
    throw "Maven introuvable : installe-le ou ajoute-le au PATH."
}

$jdk = Find-Jdk
$env:JAVA_HOME = $jdk
$mvn = Find-Maven
Write-Host "JDK   : $jdk"
Write-Host "Maven : $mvn"
Write-Host "API   : $ApiUrl"

if ($ApiUrl -notmatch '^https://' -and $ApiUrl -notmatch '^http://(localhost|127\.0\.0\.1)') {
    Write-Warning "L'adresse de l'API n'est pas en HTTPS : les mots de passe circuleraient en clair sur Internet."
}

# ---------- 1. Jar exécutable ----------
& $mvn -q -B -DskipTests package
if ($LASTEXITCODE -ne 0) { throw "La compilation Maven a échoué." }

$entree = Join-Path $racine "target\jpackage-entree"
$dist = Join-Path $racine "target\dist"
Remove-Item $entree, $dist -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force $entree, $dist | Out-Null
Copy-Item "target\Parking-1.0-SNAPSHOT.jar" (Join-Path $entree "gareo.jar")

# ---------- 2. Modules Java à embarquer (runtime réduit) ----------
$modules = (& "$jdk\bin\jdeps.exe" --ignore-missing-deps --print-module-deps --multi-release 17 (Join-Path $entree "gareo.jar")).Trim()
# + noms de jours et de mois en français, HTTPS moderne, et sun.misc.Unsafe (Jackson, HikariCP)
$disponibles = & "$jdk\bin\java.exe" --list-modules | ForEach-Object { ($_ -split '@')[0] }
foreach ($m in "jdk.localedata", "jdk.crypto.ec", "jdk.unsupported", "jdk.charsets") {
    if ($disponibles -contains $m) { $modules += ",$m" }
}
Write-Host "Modules : $modules"

# ---------- 3. jpackage ----------
$arguments = @(
    "--type", $Type,
    "--name", "Gareo",
    "--app-version", $Version,
    "--vendor", "Garéo",
    "--description", "Garéo - ta place de parking, sans tourner en rond",
    "--icon", (Join-Path $PSScriptRoot "gareo.ico"),
    "--input", $entree,
    "--main-jar", "gareo.jar",
    "--main-class", "com.parking.Main",
    "--arguments", "--gui",
    "--java-options", "-Dapi.url=$ApiUrl",
    "--java-options", "-Dfile.encoding=UTF-8",
    "--java-options", "-Dsun.java2d.uiScale.enabled=true",
    "--add-modules", $modules,
    "--jlink-options", "--strip-debug --no-man-pages --no-header-files --strip-native-commands --include-locales=fr,en",
    "--dest", $dist
)
if ($Type -eq "exe") {
    $arguments += @(
        "--win-menu", "--win-menu-group", "Garéo",
        "--win-shortcut", "--win-shortcut-prompt",
        "--win-dir-chooser",
        "--win-per-user-install",
        # identifiant fixe : une nouvelle version remplace l'ancienne au lieu de s'installer à côté
        "--win-upgrade-uuid", "6f1c8d2e-4b7a-4f3e-9c55-0a7e2b9d41c3"
    )
}

& "$jdk\bin\jpackage.exe" @arguments
if ($LASTEXITCODE -ne 0) {
    if ($Type -eq "exe") {
        throw "jpackage a échoué. Pour un installateur, le WiX Toolset doit être installé (https://wixtoolset.org)."
    }
    throw "jpackage a échoué."
}

if ($Type -eq "app-image") {
    $zip = Join-Path $dist "Gareo-$Version-windows.zip"
    Compress-Archive -Path (Join-Path $dist "Gareo") -DestinationPath $zip -Force
    Write-Host ""
    Write-Host "Application : $(Join-Path $dist 'Gareo\Gareo.exe')"
    Write-Host "A partager  : $zip"
} else {
    Write-Host ""
    Write-Host "Installateur : $(Get-ChildItem $dist -Filter *.exe | Select-Object -First 1 -ExpandProperty FullName)"
}
