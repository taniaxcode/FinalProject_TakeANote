$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$javaHome = $env:JAVA_HOME

if (-not $javaHome -or -not (Test-Path (Join-Path $javaHome 'bin\jpackage.exe'))) {
    $javaHome = Join-Path $env:LOCALAPPDATA 'jdks\jdk-25.0.2'
}

$jpackage = Join-Path $javaHome 'bin\jpackage.exe'
if (-not (Test-Path $jpackage)) {
    throw "JDK 25 with jpackage.exe was not found. Set JAVA_HOME to a JDK 25 installation."
}

$env:JAVA_HOME = $javaHome
$env:Path = "$(Join-Path $javaHome 'bin');$env:Path"

$stagingDirectory = Join-Path $projectRoot 'target\jpackage-input'
$dependencyDirectory = Join-Path $stagingDirectory 'lib'
$packageDirectory = Join-Path $projectRoot 'dist\windows-package'
$jarName = 'TakeANote-1.0-SNAPSHOT.jar'

foreach ($directory in @($stagingDirectory, $packageDirectory)) {
    if (Test-Path $directory) {
        Remove-Item $directory -Recurse -Force
    }
}

New-Item -ItemType Directory -Force $dependencyDirectory | Out-Null

Push-Location $projectRoot
try {
    & '.\mvnw.cmd' '-DskipTests' 'package' 'org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies' '-DincludeScope=runtime' "-DoutputDirectory=$dependencyDirectory"
    if ($LASTEXITCODE -ne 0) {
        throw "Maven packaging failed with exit code $LASTEXITCODE."
    }
}
finally {
    Pop-Location
}

$builtJar = Join-Path $projectRoot "target\$jarName"
if (-not (Test-Path $builtJar)) {
    throw "Expected application JAR was not created: $builtJar"
}
Copy-Item $builtJar $stagingDirectory

& $jpackage '--type' 'app-image' '--name' 'TakeANote' '--app-version' '1.0.0' '--input' $stagingDirectory '--main-jar' $jarName '--main-class' 'com.example.takeanote.Launcher' '--java-options' '-Dtakeanote.demo=true' '--dest' $packageDirectory
if ($LASTEXITCODE -ne 0) {
    throw "jpackage failed with exit code $LASTEXITCODE."
}

Write-Output "Application executable: $(Join-Path $packageDirectory 'TakeANote\TakeANote.exe')"
