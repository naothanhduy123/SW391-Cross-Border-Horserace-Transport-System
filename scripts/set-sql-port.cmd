@echo off
rem Chay bang "Run as administrator". Dat cong co dinh 1433 cho SQL Server instance MSSQLSERVER01.
setlocal
set "INST=MSSQLSERVER01"
set "ID="
for /f "tokens=2*" %%A in ('reg query "HKLM\SOFTWARE\Microsoft\Microsoft SQL Server\Instance Names\SQL" /v %INST% 2^>nul') do set "ID=%%B"
if "%ID%"=="" ( echo Khong tim thay instance %INST%. & exit /b 1 )
echo Instance ID: %ID%
set "KEY=HKLM\SOFTWARE\Microsoft\Microsoft SQL Server\%ID%\MSSQLServer\SuperSocketNetLib\Tcp\IPAll"
reg add "%KEY%" /v TcpPort /t REG_SZ /d 14330 /f || ( echo Loi: hay chay bang quyen Administrator. & exit /b 1 )
reg add "%KEY%" /v TcpDynamicPorts /t REG_SZ /d "" /f
echo Dang khoi dong lai SQL Server (%INST%)...
net stop "MSSQL$%INST%" /y
net start "MSSQL$%INST%"
echo Xong. SQL Server nghe o cong 14330.
netstat -ano | findstr ":14330 " | findstr LISTENING
