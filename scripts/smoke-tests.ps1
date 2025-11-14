$ErrorActionPreference = 'Stop'

$BASE_URL = $env:BASE_URL
if (-not $BASE_URL) { $BASE_URL = 'http://localhost:8080/api' }
$USER_ID = $env:USER_ID
if (-not $USER_ID) { $USER_ID = '1' }

function Invoke-Post($path, $json) {
  curl -sS -H "Content-Type: application/json" -H "X-User-Id: $USER_ID" -X POST "$BASE_URL$path" -d $json
}

Write-Output "# Smoke: fanfare"
$idem = "ci-$([System.Guid]::NewGuid().ToString('N').Substring(0,8))-$(Get-Date -UFormat %s)"
Invoke-Post "/draw/orders" "{`"poolId`":1,`"mode`":`"fanfare`",`"count`":5,`"idempotencyKey`":`"$idem`"}"
Write-Output ""
Write-Output "# Repeat idem (should reuse)"
Invoke-Post "/draw/orders" "{`"poolId`":1,`"mode`":`"fanfare`",`"count`":5,`"idempotencyKey`":`"$idem`"}"
Write-Output ""

Write-Output "# Smoke: infinite"
$idem2 = "ci-$([System.Guid]::NewGuid().ToString('N').Substring(0,8))-$(Get-Date -UFormat %s)"
Invoke-Post "/draw/orders" "{`"poolId`":2,`"mode`":`"infinite`",`"count`":10,`"idempotencyKey`":`"$idem2`"}"
Write-Output ""
Write-Output "# Done"


