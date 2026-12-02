#!/usr/bin/env pwsh
# University Management System — Test Runner (bypasses NetBeans Ant JUnit classpath issue)
# Usage:  pwsh run-tests.ps1
#         (run from the project root directory)

$ErrorActionPreference = "Stop"
$projectDir = Get-Location
$srcDir     = "$projectDir\src"
$testSrcDir = "$projectDir\test"
$libDir     = "$projectDir\lib"
$mainOut    = "$projectDir\build\classes"
$testOut    = "$projectDir\build\test\classes"

# Build classpath from all jars in lib/
$libJars = Get-ChildItem -Path $libDir -Filter *.jar -File | ForEach-Object { $_.FullName }
$classpath = ($libJars -join ';')

# Compile main sources
Write-Host "Compiling main sources..." -ForegroundColor Cyan
New-Item -ItemType Directory -Path $mainOut -Force | Out-Null
javac --release 17 -cp $classpath -d $mainOut @(Get-ChildItem -Path "$srcDir\uni" -Filter *.java | ForEach-Object { $_.FullName })

# Compile test sources (main classes + all lib jars on classpath)
Write-Host "Compiling test sources..." -ForegroundColor Cyan
New-Item -ItemType Directory -Path $testOut -Force | Out-Null
$testClasspath = "$mainOut;$classpath"
javac --release 17 -cp $testClasspath -d $testOut @(Get-ChildItem -Path "$testSrcDir\uni" -Filter *.java | ForEach-Object { $_.FullName })

# Run JUnit tests
Write-Host "Running JUnit tests..." -ForegroundColor Cyan
$runClasspath = "$mainOut;$testOut;$classpath"
java -cp $runClasspath org.junit.runner.JUnitCore uni.PasswordUtilTest uni.ResultsTest

Write-Host "Done." -ForegroundColor Green
