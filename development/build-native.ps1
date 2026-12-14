param([string]$JavaHome=$env:JAVA_HOME,[string]$PlatformToolset="")
$ErrorActionPreference="Stop"
if (-not (Test-Path "$JavaHome/include/jni.h")) { throw "Set JAVA_HOME or pass -JavaHome to a JDK directory." }
$vswhere="${env:ProgramFiles(x86)}/Microsoft Visual Studio/Installer/vswhere.exe"
$msbuild= & $vswhere -latest -products '*' -find 'MSBuild/**/Bin/MSBuild.exe' | Select-Object -First 1
if(-not $msbuild) { throw "MSBuild with C++ tools is required." }
foreach($platform in @('Win32','x64')) {
    $nativeOutput="$PSScriptRoot/target/native/$platform/"
    $buildArgs=@("$PSScriptRoot/dll/VS/gurux.serial.vcxproj",'/p:Configuration=Release',"/p:Platform=$platform","/p:JAVA_HOME=$JavaHome","/p:OutDir=$nativeOutput",'/nologo','/verbosity:minimal')
    if($PlatformToolset) { $buildArgs+="/p:PlatformToolset=$PlatformToolset" }
    & $msbuild @buildArgs
    if($LASTEXITCODE -ne 0) { throw "Native $platform build failed." }
    $resource=if($platform -eq 'Win32'){'win32'}else{'win64'}
    New-Item -ItemType Directory -Force -Path "$PSScriptRoot/target/native-resources/$resource" | Out-Null
    Copy-Item -LiteralPath "$nativeOutput/gurux.serial.java.dll" -Destination "$PSScriptRoot/target/native-resources/$resource/gurux.serial.java.dll"
}
