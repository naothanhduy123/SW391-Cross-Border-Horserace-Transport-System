@echo off
rem Dien gia tri that vao file local-env.cmd (copy tu local-env.example.cmd). KHONG commit file nay.
set "PATH=C:\Users\TNTKing\Downloads\tools\apache-maven-3.9.16\bin;%PATH%"
if not exist "%~dp0local-env.cmd" (
  echo Chua co scripts\local-env.cmd - hay copy tu local-env.example.cmd roi dien mat khau.
  exit /b 1
)
call "%~dp0local-env.cmd"
cd /d "%~dp0..\backend"
mvn spring-boot:run
