#!/usr/bin/env bash
# Compila (se preciso) e executa o programa.
#   ./executar.sh                 -> menu interativo
#   ./executar.sh exemplos        -> todos os exemplos dos slides
#   ./executar.sh testes          -> testes automáticos
#   ./executar.sh executar BF dados/sample500-249500.gr MA
#   ./executar.sh experimento --execucoes 10 --saida resultados
set -e
cd "$(dirname "$0")"
[ -d out ] || ./compilar.sh
java -Xms1g -Xmx1g -cp out app.Main "$@"
