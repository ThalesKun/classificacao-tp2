@echo off
rem Compila (se preciso) e executa o programa.
rem   executar.bat                 -> menu interativo
rem   executar.bat exemplos        -> todos os exemplos dos slides
rem   executar.bat testes          -> testes automaticos
rem   executar.bat executar BF dados\sample500-249500.gr MA
rem   executar.bat experimento --execucoes 10 --saida resultados
cd /d "%~dp0"
chcp 65001 > nul
if not exist out call compilar.bat
java -Xms1g -Xmx1g -cp out app.Main %*
