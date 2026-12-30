@echo off
if exist "sources\bombsim-runtime" rmdir /s /q "sources\bombsim-runtime"

jlink --add-modules java.base,java.desktop,java.logging,jdk.unsupported --strip-debug --no-header-files --no-man-pages --compress=zip-9 --output "sources\bombsim-runtime"

if exist "sources\bombsim-runtime\legal" rmdir /s /q "sources\bombsim-runtime\legal"
del /f /q "sources\bombsim-runtime\bin\server\classes*.jsa" 2>nul
if exist "sources\bombsim-runtime\bin" rmdir /s /q "sources\bombsim-runtime\bin"

powershell -Command "'{0:N2} MB' -f ((Get-ChildItem -Recurse 'sources\bombsim-runtime' | Measure-Object -Property Length -Sum).Sum / 1MB)"