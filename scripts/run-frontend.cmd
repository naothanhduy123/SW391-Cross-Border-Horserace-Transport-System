@echo off
cd /d "%~dp0..\frontend"
if not exist node_modules call npm ci
npm run dev
