@rem Gradle startup script for Windows
@echo off
set DIR=%~dp0
if "%JAVA_HOME%"=="" set JAVA=java.exe
if not "%JAVA_HOME%"=="" set JAVA=%JAVA_HOME%\bin\java.exe
"%JAVA%" -classpath "%DIR%\gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain %*
