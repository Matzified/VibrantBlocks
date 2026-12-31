$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$dist = Join-Path $root "dist"
$work = Join-Path $root "build\bundle-work"
if (Test-Path $work) { Remove-Item $work -Recurse -Force }
New-Item -ItemType Directory -Force -Path "$work\tool", "$work\boot21", "$work\boot25" | Out-Null

$cache = "$env:USERPROFILE\.gradle\caches\modules-2\files-2.1"
$loaderJar = Get-ChildItem -LiteralPath "$cache\net.fabricmc\fabric-loader\0.20.1" -Recurse -Filter "fabric-loader-0.20.1.jar" | Select-Object -First 1 -ExpandProperty FullName
$mixinJar  = Get-ChildItem -LiteralPath "$cache\net.fabricmc\sponge-mixin\0.17.5+mixin.0.8.7" -Recurse -Filter "*.jar" | Where-Object { $_.Name -notlike "*sources*" -and $_.Name -notlike "*javadoc*" } | Select-Object -First 1 -ExpandProperty FullName
$slf4jJar  = Get-ChildItem -LiteralPath "$cache\org.slf4j\slf4j-api\2.0.9" -Recurse -Filter "slf4j-api-2.0.9.jar" | Select-Object -First 1 -ExpandProperty FullName
$asmJar    = Get-ChildItem -LiteralPath "$cache\org.ow2.asm\asm\9.10.1" -Recurse -Filter "asm-9.10.1.jar" | Select-Object -First 1 -ExpandProperty FullName
$asmComJar = Get-ChildItem -LiteralPath "$cache\org.ow2.asm\asm-commons\9.10.1" -Recurse -Filter "asm-commons-9.10.1.jar" | Select-Object -First 1 -ExpandProperty FullName
$asmTree   = Get-ChildItem -LiteralPath "$cache\org.ow2.asm\asm-tree\9.10.1" -Recurse -Filter "asm-tree-9.10.1.jar" | Select-Object -First 1 -ExpandProperty FullName
if (-not $mixinJar) { throw "sponge-mixin jar not found" }

$jdk21 = "C:\Program Files\Microsoft\jdk-21.0.12.101-hotspot\bin\javac.exe"
$jdk25 = "C:\Program Files\Microsoft\jdk-25.0.4.101-hotspot\bin\javac.exe"
$java25 = "C:\Program Files\Microsoft\jdk-25.0.4.101-hotspot\bin\java.exe"

$bootSources = @(Get-ChildItem "$root\bundle\src" -Recurse -Filter "*.java" | Select-Object -ExpandProperty FullName)
$bootCp = "$loaderJar;$mixinJar;$slf4jJar;$asmJar;$asmTree"

# Compile bootstrap classes for Java 21 (1.21-1.21.11) and Java 25 (26.1-26.4)
& $jdk21 --release 21 -encoding UTF-8 -cp $bootCp -d "$work\boot21" $bootSources
if ($LASTEXITCODE -ne 0) { throw "Failed compiling Java 21 bootstrap" }

& $jdk25 --release 25 -encoding UTF-8 -cp $bootCp -d "$work\boot25" $bootSources
if ($LASTEXITCODE -ne 0) { throw "Failed compiling Java 25 bootstrap" }

# Compile bundler tool
$toolCp = "$asmJar;$asmComJar;$asmTree"
& $jdk25 --release 25 -encoding UTF-8 -cp $toolCp -d "$work\tool" "$root\scripts\BundleMultiVersion.java"
if ($LASTEXITCODE -ne 0) { throw "Failed compiling BundleMultiVersion" }

# Build 1.21-1.21.11 bundle (6 distinct bytecodes covering all 12 releases)
& $java25 -cp "$work\tool;$toolCp" BundleMultiVersion `
    "$dist\VibrantBlocks-1.0.0+1.21-1.21.11.jar" `
    "1.0.0+1.21-1.21.11" `
    ">=1.21 <=1.21.11" `
    "21" `
    "$work\boot21" `
    "$dist\VibrantBlocks-1.0.0+1.21.11.jar" `
    "v1_21_0=$dist\VibrantBlocks-1.0.0+1.21.jar" `
    "v1_21_2=$dist\VibrantBlocks-1.0.0+1.21.2.jar" `
    "v1_21_5=$dist\VibrantBlocks-1.0.0+1.21.5.jar" `
    "v1_21_6=$dist\VibrantBlocks-1.0.0+1.21.6.jar" `
    "v1_21_9=$dist\VibrantBlocks-1.0.0+1.21.9.jar" `
    "v1_21_11=$dist\VibrantBlocks-1.0.0+1.21.11.jar"
if ($LASTEXITCODE -ne 0) { throw "Failed bundling 1.21-1.21.11" }

# Build 26.1-26.4 bundle (4 distinct bytecodes covering all 6 releases)
& $java25 -cp "$work\tool;$toolCp" BundleMultiVersion `
    "$dist\VibrantBlocks-1.0.0+26.1-26.4.jar" `
    "1.0.0+26.1-26.4" `
    ">=26.1 <=26.4" `
    "25" `
    "$work\boot25" `
    "$dist\VibrantBlocks-1.0.0+26.4.jar" `
    "v26_1=$dist\VibrantBlocks-1.0.0+26.1.jar" `
    "v26_2=$dist\VibrantBlocks-1.0.0+26.2.jar" `
    "v26_3=$dist\VibrantBlocks-1.0.0+26.3.jar" `
    "v26_4=$dist\VibrantBlocks-1.0.0+26.4.jar"
if ($LASTEXITCODE -ne 0) { throw "Failed bundling 26.1-26.4" }

Write-Host "Both multi-version bundles built cleanly."
