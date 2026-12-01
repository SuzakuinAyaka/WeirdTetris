#requires -Version 7.2
[CmdletBinding(SupportsShouldProcess)]
param(
    [switch]$ConfigureSigning,
    [string]$SigningDirectory
)

$ErrorActionPreference = 'Stop'
$requiredSecrets = @(
    'ANDROID_KEYSTORE_BASE64'
    'ANDROID_KEYSTORE_PASSWORD'
    'ANDROID_KEY_ALIAS'
    'ANDROID_KEY_PASSWORD'
)

function Invoke-ReleaseCommand([string]$Command, [string[]]$Arguments) {
    & $Command @Arguments
    if ($LASTEXITCODE -ne 0) {
        throw "$Command 执行失败（退出码 $LASTEXITCODE）。"
    }
}

function Wait-MainTests([string]$Repository, [string]$Commit) {
    $deadline = [DateTime]::UtcNow.AddMinutes(2)
    do {
        $runId = Invoke-ReleaseCommand gh @('run', 'list', '--repo', $Repository,
            '--workflow', 'android.yml', '--branch', 'main', '--commit', $Commit, '--event', 'push',
            '--limit', '1', '--json', 'databaseId', '--jq', '.[0].databaseId // empty')
        if ($runId) {
            Write-Output "测试任务 https://github.com/$Repository/actions/runs/$runId"
            Invoke-ReleaseCommand gh @('run', 'watch', $runId, '--repo', $Repository, '--compact', '--exit-status')
            return
        }
        Start-Sleep -Seconds 5
    } while ([DateTime]::UtcNow -lt $deadline)
    throw '没有找到这个提交的 main 测试任务。请在 GitHub Actions 查看状态后重试。'
}

function Set-ReleaseSigning([string]$Repository) {
    $keyOptions = @{ RequireExisting = $true }
    if ($SigningDirectory) {
        $keyOptions.SigningDirectory = $SigningDirectory
    }
    $signing = & (Join-Path $PSScriptRoot 'New-AndroidSigningKey.ps1') @keyOptions
    $secure = Get-Content -Raw -LiteralPath $signing.PasswordFile | ConvertTo-SecureString
    $password = [Net.NetworkCredential]::new('', $secure).Password
    $keystore = [Convert]::ToBase64String([IO.File]::ReadAllBytes($signing.KeystorePath))

    @"
ANDROID_KEYSTORE_BASE64=$keystore
ANDROID_KEYSTORE_PASSWORD=$password
ANDROID_KEY_ALIAS=$($signing.KeyAlias)
ANDROID_KEY_PASSWORD=$password
"@ | gh secret set --repo $Repository --app actions --env-file -
    if ($LASTEXITCODE -ne 0) {
        throw '写入 GitHub Actions 签名 Secrets 失败。'
    }
    Invoke-ReleaseCommand gh @('variable', 'set', 'ANDROID_SIGNING_CERT_SHA256',
        '--repo', $Repository, '--body', $signing.CertificateSha256)
}

Push-Location (Join-Path $PSScriptRoot '..')
try {
    $branch = Invoke-ReleaseCommand git @('branch', '--show-current')
    if ($branch -cne 'main') {
        throw '请切换到 main 后再发布。'
    }
    if (Invoke-ReleaseCommand git @('status', '--porcelain', '--untracked-files=no')) {
        throw '还有已跟踪的改动未提交。请提交本次发版内容再继续。'
    }
    $commit = Invoke-ReleaseCommand git @('rev-parse', 'HEAD')
    $gradle = Invoke-ReleaseCommand git @('show', "${commit}:app/build.gradle.kts")
    $version = [regex]::Match(($gradle -join "`n"), '(?m)^\s*versionName\s*=\s*"([0-9]+\.[0-9]+\.[0-9]+)"')
    if (!$version.Success) {
        throw '无法读取已提交的 versionName，发布版本需采用 X.Y.Z。'
    }
    $tag = "v$($version.Groups[1].Value)"
    $tagRef = "refs/tags/$tag"
    $remote = @(Invoke-ReleaseCommand git @('remote', 'get-url', '--push', '--all', 'origin'))
    $github = [regex]::Match(($remote -join "`n"),
        '\A(?:https://github\.com/|git@github\.com:|ssh://git@github\.com/)([\w.-]+/[\w.-]+?)(?:\.git)?/?\z')
    if (!$github.Success) {
        throw 'origin 需要且只能有一个 GitHub 推送地址。'
    }
    $repo = $github.Groups[1].Value
    $localTag = Invoke-ReleaseCommand git @('tag', '--list', $tag)
    if ($localTag -and (Invoke-ReleaseCommand git @('rev-parse', "${tagRef}^{commit}")) -ne $commit) {
        throw "本地标签 $tag 已指向其他提交。请核对版本号。"
    }

    $action = if ($ConfigureSigning) {
        '配置发布签名，并推送 main 和版本标签'
    } else {
        '推送 main 和版本标签'
    }
    if (!$PSCmdlet.ShouldProcess("$repo $tag @ $commit", $action)) {
        return
    }

    $remoteTag = Invoke-ReleaseCommand git @('ls-remote', '--tags', 'origin', $tagRef, "$tagRef^{}")
    if ($remoteTag) {
        throw "GitHub 已存在标签 $tag。可在 Actions 查看或重跑已有的发布任务。"
    }

    Invoke-ReleaseCommand gh @('auth', 'status', '--hostname', 'github.com')
    if ($ConfigureSigning) {
        Set-ReleaseSigning $repo
    } else {
        $configured = @(Invoke-ReleaseCommand gh @('secret', 'list', '--repo', $repo, '--app', 'actions',
            '--json', 'name', '--jq', '.[].name'))
        $missing = $requiredSecrets | Where-Object { $_ -notin $configured }
        if ($missing) {
            throw "缺少签名 Secrets：$($missing -join ', ')。首次使用备用签名时加上 -ConfigureSigning。"
        }
    }

    Invoke-ReleaseCommand git @('push', 'origin', "${commit}:refs/heads/main")
    Write-Output '等待 GitHub Actions 验证 main 上的发布提交。'
    Wait-MainTests $repo $commit
    if (!$localTag) {
        Invoke-ReleaseCommand git @('tag', '-a', $tag, $commit, '-m', $tag)
    }
    Invoke-ReleaseCommand git @('push', 'origin', $tagRef)
    Write-Output "已推送 $tag。查看发布任务 https://github.com/$repo/actions/workflows/android.yml"
    Write-Output "任务通过后可在 https://github.com/$repo/releases/tag/$tag 下载 APK。"
} finally {
    Pop-Location
}
