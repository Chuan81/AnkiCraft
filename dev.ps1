$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$jdk = Join-Path $PSScriptRoot '.tools\jdk-21.0.13.1+2'
if (Test-Path "$jdk\bin\javac.exe") { $env:JAVA_HOME = $jdk }

# Query the current Windows proxy for this invocation only.
$settings = Get-ItemProperty 'HKCU:\Software\Microsoft\Windows\CurrentVersion\Internet Settings'
if ($settings.ProxyEnable -and $settings.ProxyServer -match '^(?:http://)?([\w.-]+):(\d+)$') {
    $server = $Matches[1]
    $port = $Matches[2]
    $env:JAVA_TOOL_OPTIONS += " -Dhttp.proxyHost=$server -Dhttp.proxyPort=$port -Dhttps.proxyHost=$server -Dhttps.proxyPort=$port"
    # Java bypasses localhost and loopback addresses by default.
}
& "$PSScriptRoot\gradlew.bat" @args
exit $LASTEXITCODE



