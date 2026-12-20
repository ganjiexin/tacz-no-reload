#requires -Version 5.1
<#
.SYNOPSIS
Builds dist/tacz-no-reload-1.2.1.jar without Gradle.

.DESCRIPTION
Compiles src/main/java against the jars of a NeoForge 1.21.1 installation
(NeoForge 21.1.264), a TaCZ 1.1.8 jar, Sponge Mixin and their compile-time
dependencies found under -LibrariesDir.

.PARAMETER TaczJar
Full path to the TaCZ mod jar (tacz-neoforge-1.21.1-1.1.8-hotfix-r7.jar).

.PARAMETER JdkHome
JDK 21 home directory. Defaults to the JAVA_HOME environment variable.

.PARAMETER LibrariesDir
Minecraft libraries directory. Defaults to %APPDATA%\.minecraft\libraries.

.PARAMETER OutDir
Directory the finished jar is written to. Defaults to .\dist next to this script.

.EXAMPLE
.\build.ps1 -JdkHome 'C:\Program Files\Eclipse Adoptium\jdk-21.0.8+9' `
  -LibrariesDir "$env:APPDATA\.minecraft\libraries" `
  -TaczJar 'D:\minecraft\mods\tacz-neoforge-1.21.1-1.1.8-hotfix-r7.jar'
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$TaczJar,

    [string]$JdkHome = $env:JAVA_HOME,

    [string]$LibrariesDir = (Join-Path $env:APPDATA '.minecraft\libraries'),

    [string]$OutDir = ''
)

$ErrorActionPreference = 'Stop'
if (-not $OutDir) { $OutDir = Join-Path $PSScriptRoot 'dist' }
$NeoForgeVersion = '21.1.264'
$Version = '1.2.1'
$LoaderVersion = '4.0.45'

if (-not $JdkHome) { throw 'Pass -JdkHome or set JAVA_HOME to a JDK 21 installation.' }
$javac = Join-Path $JdkHome 'bin\javac.exe'
$jarTool = Join-Path $JdkHome 'bin\jar.exe'
if (-not (Test-Path -LiteralPath $javac)) { throw "javac not found: $javac" }
if (-not (Test-Path -LiteralPath $TaczJar)) { throw "TaCZ jar not found: $TaczJar" }
if (-not (Test-Path -LiteralPath $LibrariesDir)) { throw "Minecraft libraries directory not found: $LibrariesDir" }

$cp = @(
    "$LibrariesDir\net\neoforged\neoforge\$NeoForgeVersion\neoforge-$NeoForgeVersion-client.jar",
    "$LibrariesDir\net\neoforged\neoforge\$NeoForgeVersion\neoforge-$NeoForgeVersion-universal.jar",
    "$LibrariesDir\net\neoforged\fancymodloader\loader\$LoaderVersion\loader-$LoaderVersion.jar",
    "$LibrariesDir\net\neoforged\bus\8.0.5\bus-8.0.5.jar",
    "$LibrariesDir\net\neoforged\mergetool\2.0.0\mergetool-2.0.0-api.jar",
    "$LibrariesDir\com\google\code\gson\gson\2.10.1\gson-2.10.1.jar",
    "$LibrariesDir\com\mojang\brigadier\1.3.10\brigadier-1.3.10.jar",
    "$LibrariesDir\net\fabricmc\sponge-mixin\0.16.4+mixin.0.8.7\sponge-mixin-0.16.4+mixin.0.8.7.jar",
    "$LibrariesDir\org\ow2\asm\asm-tree\9.10.1\asm-tree-9.10.1.jar",
    "$LibrariesDir\org\ow2\asm\asm\9.10.1\asm-9.10.1.jar",
    "$LibrariesDir\net\minecraft\client\1.21.1-20240808.144430\client-1.21.1-20240808.144430-srg.jar",
    $TaczJar
)
foreach ($entry in $cp) {
    if (-not (Test-Path -LiteralPath $entry)) { throw "Compile dependency not found: $entry" }
}

$classes = Join-Path $PSScriptRoot 'build\classes'
if (Test-Path -LiteralPath $classes) { Remove-Item -LiteralPath $classes -Recurse -Force }
New-Item -ItemType Directory -Force -Path $classes | Out-Null

$sources = @(Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'src\main\java') -Recurse -Filter '*.java' | ForEach-Object { $_.FullName })
if ($sources.Count -eq 0) { throw 'No Java sources found under src\main\java.' }

& $javac -encoding UTF-8 --release 21 -parameters -proc:none -Xlint:all -cp ($cp -join ';') -d $classes $sources
if ($LASTEXITCODE -ne 0) { throw "javac failed with exit code $LASTEXITCODE" }

Copy-Item -Recurse -Force (Join-Path $PSScriptRoot 'src\main\resources\*') $classes
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
$outJar = Join-Path $OutDir "tacz-no-reload-$Version.jar"
& $jarTool --create --file $outJar -C $classes .
if ($LASTEXITCODE -ne 0) { throw "jar failed with exit code $LASTEXITCODE" }

Write-Host "Built $outJar"
Get-FileHash -Algorithm SHA256 -LiteralPath $outJar | Format-List
