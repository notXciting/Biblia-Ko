# Creates Biblia Ko's release signing key, OUTSIDE this repository.
#
#   powershell -ExecutionPolicy Bypass -File tools\create-release-key.ps1
#
# Run it ONCE, ever. It asks for a password and writes two private files to
# %USERPROFILE%\.bibliako (readable only by your Windows account):
#   bibliako-release.p12   the signing key
#   keystore.properties    its password, read by app/build.gradle.kts
# It never replaces an existing key. Back up both files: without this key,
# installed copies of the app may never be able to update again.
param(
    [string]$Directory = (Join-Path $env:USERPROFILE '.bibliako'),
    # Only for testing this script; leave it out to be asked for the password.
    [securestring]$Password
)
$ErrorActionPreference = 'Stop'

$alias = 'bibliako'
$keyFile = Join-Path $Directory 'bibliako-release.p12'
$propertiesFile = Join-Path $Directory 'keystore.properties'

function ConvertTo-PlainText([securestring]$Value) {
    (New-Object System.Net.NetworkCredential('', $Value)).Password
}

foreach ($file in @($keyFile, $propertiesFile)) {
    if (Test-Path -LiteralPath $file) { throw "$file already exists. Nothing was changed: never replace a release key." }
}

$keytool = @(
    $(if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\keytool.exe' }),
    (Get-ChildItem "$env:ProgramFiles\Eclipse Adoptium\jdk-17*\bin\keytool.exe" -ErrorAction SilentlyContinue |
        Select-Object -First 1 -ExpandProperty FullName),
    (Get-Command keytool.exe -ErrorAction SilentlyContinue | Select-Object -First 1 -ExpandProperty Source)
) | Where-Object { $_ -and (Test-Path -LiteralPath $_) } | Select-Object -First 1
if (-not $keytool) { throw 'keytool.exe was not found. Install JDK 17 or set JAVA_HOME.' }

if ($Password) {
    $plain = ConvertTo-PlainText $Password
} else {
    Write-Host 'Choose a password: 16 or more letters, numbers or symbols, no spaces.'
    Write-Host 'Save it in your password manager BEFORE you continue. Never share it.'
    $plain = ConvertTo-PlainText (Read-Host 'Password' -AsSecureString)
    $again = ConvertTo-PlainText (Read-Host 'Type it again' -AsSecureString)
    if ($plain -cne $again) { throw 'The passwords do not match. Nothing was created.' }
}
# Printable ASCII only: the same in keytool and in a .properties file.
if ($plain -cnotmatch '\A[\x21-\x7E]{16,}\z') {
    throw 'Use 16 or more letters, numbers or symbols (no spaces or accented letters). Nothing was created.'
}

# Private folder first, so the files are never readable by other accounts.
New-Item -ItemType Directory -Force -Path $Directory | Out-Null
$me = [System.Security.Principal.WindowsIdentity]::GetCurrent().User.Value
& icacls.exe $Directory /inheritance:r /grant:r "*${me}:(OI)(CI)F" | Out-Null
if ($LASTEXITCODE -ne 0) { throw "Could not make $Directory private. Nothing was created." }

try {
    # Through the environment: command lines are visible to other programs.
    $env:BIBLIAKO_KEY_PASSWORD = $plain
    & $keytool -genkeypair -keystore $keyFile -storetype PKCS12 -alias $alias `
        -keyalg RSA -keysize 4096 -sigalg SHA256withRSA -validity 18250 `
        -dname 'CN=Biblia Ko, O=notXciting' '-storepass:env' BIBLIAKO_KEY_PASSWORD
    if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $keyFile)) { throw 'keytool could not create the key.' }

    $escaped = $plain.Replace('\', '\\')
    $lines = @(
        '# Biblia Ko release signing. PRIVATE: never share it or add it to Git.',
        "storeFile=$(Split-Path $keyFile -Leaf)",
        "storePassword=$escaped",
        "keyAlias=$alias"
    )
    [System.IO.File]::WriteAllText($propertiesFile, ($lines -join "`r`n") + "`r`n", [System.Text.Encoding]::ASCII)

    $details = & $keytool -list -v -keystore $keyFile -alias $alias '-storepass:env' BIBLIAKO_KEY_PASSWORD
    if ($LASTEXITCODE -ne 0) { throw 'The key was created but could not be opened. Do not use it for a release.' }
    Write-Host ''
    Write-Host "Created in ${Directory}:"
    Write-Host '  bibliako-release.p12  and  keystore.properties'
    Write-Host 'Back up both files now, encrypted, in two places (one away from this PC).'
    Write-Host ''
    Write-Host 'Public certificate fingerprint (safe to share):'
    Write-Host (($details | Select-String 'SHA256:' | Select-Object -First 1).Line.Trim())
} finally {
    Remove-Item Env:\BIBLIAKO_KEY_PASSWORD -ErrorAction SilentlyContinue
    $plain = $null
    $again = $null
    $escaped = $null
    $lines = $null
}
