@echo off
rem Trastazo 2 para PC (Windows 10 u 11, 64 bits): necesita Java 8 o superior (https://adoptium.net)
where javaw >nul 2>nul
if errorlevel 1 (
  echo No se ha encontrado Java. Instala Java gratis desde https://adoptium.net y vuelve a abrir Trastazo 2.
  start "" https://adoptium.net/es/temurin/releases/
  pause
  exit /b 1
)
start "" javaw -Xms256m -Xmx1024m -jar "%~dp0Trastazo2.jar" %*
