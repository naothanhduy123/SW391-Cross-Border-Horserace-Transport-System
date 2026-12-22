# Chay bang PowerShell "Run as administrator"
Write-Host "== Dich vu SQL Server =="
$svc = Get-Service | Where-Object { $_.Name -like 'MSSQL*' -and $_.Name -notlike '*Launchpad*' -and $_.Name -notlike '*FD*' }
$svc | Format-Table Name, DisplayName, Status -AutoSize
foreach ($s in $svc) { if ($s.Status -ne 'Running') { Write-Host "Dang bat $($s.Name)..."; Start-Service $s.Name -ErrorAction Continue } }
Write-Host "== Cong dang lang nghe (sqlservr) =="
Get-Process sqlservr -ErrorAction SilentlyContinue | ForEach-Object {
  Get-NetTCPConnection -State Listen -OwningProcess $_.Id -ErrorAction SilentlyContinue | Format-Table LocalAddress, LocalPort -AutoSize
}
Write-Host "== Thu ket noi localhost:1433 =="
Test-NetConnection localhost -Port 1433 | Select-Object ComputerName, RemotePort, TcpTestSucceeded
