# 构建脚本：固定 JDK 与 Gradle 缓存路径后调用 wrapper
# 用法：powershell -ExecutionPolicy Bypass -File scripts\build.ps1 [任务名]

param(
    [string]$Task = 'build'
)

$ErrorActionPreference = 'Stop'

# 按需修改：JDK 17 与 Gradle 缓存目录都必须是 ASCII 路径
$jdk = 'D:\code\.tools\jdk-17.0.21.1+2'
$gradleHome = 'D:\code\.gcache'

if (-not (Test-Path -LiteralPath $jdk)) {
    throw "找不到 JDK 17：$jdk（请修改脚本里的 `$jdk）"
}

$env:JAVA_HOME = $jdk
$env:GRADLE_USER_HOME = $gradleHome
$env:GRADLE_OPTS = '-Xmx3G -Dfile.encoding=UTF-8'
$env:Path = "$jdk\bin;$env:Path"

Set-Location (Join-Path $PSScriptRoot '..')

Write-Host "[hei] JAVA_HOME     = $env:JAVA_HOME"
Write-Host "[hei] GRADLE_USER_HOME = $env:GRADLE_USER_HOME"
Write-Host "[hei] task = $Task"

& .\gradlew.bat $Task --console=plain
exit $LASTEXITCODE
