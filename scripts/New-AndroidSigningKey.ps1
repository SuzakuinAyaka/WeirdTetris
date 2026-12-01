#requires -Version 7.2
[CmdletBinding()]
param(
    [string]$SigningDirectory = (Join-Path $env:LOCALAPPDATA 'WeirdTetris/signing'),
    [switch]$RequireExisting
)

$ErrorActionPreference = 'Stop'
if (!$IsWindows) {
    throw '签名脚本使用 Windows DPAPI，请在 Windows 的 PowerShell 7 中运行。'
}

$directory = [IO.Path]::GetFullPath($SigningDirectory)
$keystore = Join-Path $directory 'release-fallback.p12'
$passwordFile = Join-Path $directory 'release-fallback.password.dpapi'
$alias = 'weirdtetris-release'
$hasKeystore = Test-Path -LiteralPath $keystore -PathType Leaf
$hasPassword = Test-Path -LiteralPath $passwordFile -PathType Leaf
if ($hasKeystore -ne $hasPassword) {
    throw "签名库和加密密码文件需要成对保留。请检查 $directory。"
}
if ($RequireExisting -and !$hasKeystore) {
    throw "在 $directory 找不到发布签名。请先运行 New-AndroidSigningKey.ps1 或恢复已备份的签名。"
}

$keytool = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/keytool.exe' }
if (!$keytool -or !(Test-Path -LiteralPath $keytool -PathType Leaf)) {
    $keytool = (Get-Command keytool.exe -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1).Source
}
if (!$keytool) {
    throw '找不到 keytool。请设置 JAVA_HOME，或将 JDK 的 bin 目录加入 PATH。'
}

function Get-SigningFingerprint([string]$Path) {
    $details = & $keytool '-J-Duser.language=en' '-J-Duser.country=US' -list -v -keystore $Path `
        -alias $alias -storepass:env WEIRDTETRIS_KEYTOOL_PASSWORD
    if ($LASTEXITCODE -ne 0) {
        throw '读取签名库失败。请确认使用保存该签名的 Windows 账户。'
    }
    $fingerprint = [regex]::Match(($details -join "`n"), '(?m)^\s*SHA256:\s*([0-9A-F:]+)\s*$')
    if (!($details -match '^Entry type: PrivateKeyEntry$') -or !$fingerprint.Success) {
        throw '签名库缺少带私钥的发布签名。'
    }
    ($fingerprint.Groups[1].Value -replace ':', '').ToLowerInvariant()
}

$previousPassword = $env:WEIRDTETRIS_KEYTOOL_PASSWORD
try {
    if ($hasKeystore) {
        $secure = Get-Content -Raw -LiteralPath $passwordFile | ConvertTo-SecureString
        $env:WEIRDTETRIS_KEYTOOL_PASSWORD = [Net.NetworkCredential]::new('', $secure).Password
        $digest = Get-SigningFingerprint $keystore
    } else {
        $env:WEIRDTETRIS_KEYTOOL_PASSWORD = [Convert]::ToBase64String(
            [Security.Cryptography.RandomNumberGenerator]::GetBytes(36)
        )
        $temporary = Join-Path $directory ('.new-signing-' + [Guid]::NewGuid().ToString('N'))
        [IO.Directory]::CreateDirectory($temporary) | Out-Null
        $newKeystore = Join-Path $temporary 'release.p12'
        $newPasswordFile = Join-Path $temporary 'password.dpapi'
        $savedKeystore = $false
        try {
            & $keytool -genkeypair -noprompt -keystore $newKeystore -storetype PKCS12 `
                -storepass:env WEIRDTETRIS_KEYTOOL_PASSWORD -keyalg RSA -keysize 3072 `
                -validity 10000 -alias $alias -dname 'CN=WeirdTetris Release' | Out-Null
            if ($LASTEXITCODE -ne 0) {
                throw '生成签名库失败。'
            }
            $digest = Get-SigningFingerprint $newKeystore
            ConvertTo-SecureString $env:WEIRDTETRIS_KEYTOOL_PASSWORD -AsPlainText -Force |
                ConvertFrom-SecureString |
                Set-Content -NoNewline -LiteralPath $newPasswordFile

            [IO.File]::Move($newKeystore, $keystore)
            $savedKeystore = $true
            [IO.File]::Move($newPasswordFile, $passwordFile)
        } catch {
            if ($savedKeystore) {
                [IO.File]::Delete($keystore)
            }
            throw
        } finally {
            [IO.File]::Delete($newKeystore)
            [IO.File]::Delete($newPasswordFile)
            [IO.Directory]::Delete($temporary)
        }
    }
} finally {
    $env:WEIRDTETRIS_KEYTOOL_PASSWORD = $previousPassword
}

[pscustomobject]@{
    KeystorePath = $keystore
    PasswordFile = $passwordFile
    KeyAlias = $alias
    CertificateSha256 = $digest
    Reused = $hasKeystore
}
