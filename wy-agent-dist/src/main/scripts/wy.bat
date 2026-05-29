@echo off
setlocal
set SCRIPT_DIR=%~dp0
set AGENT_HOME=%SCRIPT_DIR%..
java -cp "%AGENT_HOME%\lib\*" com.wy.agent.repl.ReplApp %*
