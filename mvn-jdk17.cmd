@echo off
setlocal

set "JDK17_HOME="

if exist "F:\MCLDownload\ext\jre-v64-220420\jdk17\bin\java.exe" set "JDK17_HOME=F:\MCLDownload\ext\jre-v64-220420\jdk17"
if not defined JDK17_HOME if exist "%ProgramFiles%\Java\jdk-17\bin\java.exe" set "JDK17_HOME=%ProgramFiles%\Java\jdk-17"
if not defined JDK17_HOME if exist "%ProgramFiles%\Java\jdk-17.0.2\bin\java.exe" set "JDK17_HOME=%ProgramFiles%\Java\jdk-17.0.2"
if not defined JDK17_HOME if exist "%ProgramFiles%\Java\jdk-17.0.8\bin\java.exe" set "JDK17_HOME=%ProgramFiles%\Java\jdk-17.0.8"

if not defined JDK17_HOME (
  echo Unable to find a local JDK 17 installation.
  exit /b 1
)

set "JAVA_HOME=%JDK17_HOME%"
set "PATH=%JAVA_HOME%\bin;%PATH%"

call mvn %*
