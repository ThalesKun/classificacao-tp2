package app;

import algoritmos.ArvoreGeradora;
import algoritmos.BellmanFord;
import algoritmos.BuscaEmLargura;
import algoritmos.BuscaEmProfundidade;
import algoritmos.CaminhosMinimos;
import algoritmos.Dijkstra;
import algoritmos.FloydWarshall;
import algoritmos.FordFulkerson;
import algoritmos.Kruskal;
import algoritmos.OrdenacaoTopologica;
import algoritmos.Prim;
import grafo.GraphType;
import grafo.IGraph;
import grafo.Representacao;

import java.io.PrintStream;

/**
 * Catálogo dos algoritmos do trabalho: nome, representação usada em aula, tipo de grafo exigido,
 * se precisa de vértice de origem/destino, e como executar/imprimir o resultado.
 */
public enum Algoritmo {

    BFS("Busca em Largura (BFS)", "BFS", Representacao.LA, null, true, false) {
        Object executar(IGraph g, int s, int t) { return BuscaEmLargura.executar(g, s); }
        void imprimir(Object r, IGraph g, PrintStream out, int max) { ((BuscaEmLargura.Resultado) r).imprimir(g, out, max); }
    },
    DFS("Busca em Profundidade (DFS)", "DFS", Representacao.LA, null, false, false) {
        Object executar(IGraph g, int s, int t) { return BuscaEmProfundidade.executar(g); }
        void imprimir(Object r, IGraph g, PrintStream out, int max) { ((BuscaEmProfundidade.Resultado) r).imprimir(g, out, max); }
    },
    ORDENACAO_TOPOLOGICA("Ordenação Topológica (via DFS)", "TOPO", Representacao.LA, GraphType.DIRECTED, false, false) {
        Object executar(IGraph g, int s, int t) { return OrdenacaoTopologica.executar(g); }
        void imprimir(Object r, IGraph g, PrintStream out, int max) { ((OrdenacaoTopologica.Resultado) r).imprimir(g, out, max); }
    },
    KRUSKAL("Árvore Geradora Mínima - Kruskal", "KRUSKAL", Representacao.LA, GraphType.UNDIRECTED, false, false) {
        Object executar(IGraph g, int s, int t) { return Kruskal.executar(g); }
        void imprimir(Object r, IGraph g, PrintStream out, int max) { ((ArvoreGeradora) r).imprimir(g, out, max); }
    },
    PRIM("Árvore Geradora Mínima - Prim", "PRIM", Representacao.LA, GraphType.UNDIRECTED, true, false) {
        Object executar(IGraph g, int s, int t) { return Prim.executar(g, s); }
        void imprimir(Object r, IGraph g, PrintStream out, int max) { ((ArvoreGeradora) r).imprimir(g, out, max); }
    },
    BELLMAN_FORD("Caminhos Mínimos de Origem Única - Bellman-Ford", "BF", Representacao.LA, GraphType.DIRECTED, true, false) {
        Object executar(IGraph g, int s, int t) { return BellmanFord.executar(g, s); }
        void imprimir(Object r, IGraph g, PrintStream out, int max) { ((CaminhosMinimos) r).imprimir(g, out, max); }
    },
    DIJKSTRA("Caminhos Mínimos de Origem Única - Dijkstra", "DIJKSTRA", Representacao.LA, GraphType.DIRECTED, true, false) {
        Object executar(IGraph g, int s, int t) { return Dijkstra.executar(g, s); }
        void imprimir(Object r, IGraph g, PrintStream out, int max) { ((CaminhosMinimos) r).imprimir(g, out, max); }
    },
    FLOYD_WARSHALL("Caminhos Mínimos entre Todos os Pares - Floyd-Warshall", "FW", Representacao.MA, GraphType.DIRECTED, false, false) {
        Object executar(IGraph g, int s, int t) { return FloydWarshall.executar(g); }
        void imprimir(Object r, IGraph g, PrintStream out, int max) { ((FloydWarshall.Resultado) r).imprimir(g, out, max); }
    },
    FORD_FULKERSON("Fluxo Máximo - Ford-Fulkerson", "FF", Representacao.MA, GraphType.DIRECTED, true, true) {
        Object executar(IGraph g, int s, int t) { return FordFulkerson.executar(g, s, t); }
        void imprimir(Object r, IGraph g, PrintStream out, int max) { ((FordFulkerson.Resultado) r).imprimir(g, out, max); }
    };

    public final String nome;
    public final String sigla;
    /** Representação usada em aula para este algoritmo. */
    public final Representacao representacaoAula;
    /** Tipo de grafo exigido (null = qualquer). */
    public final GraphType tipoExigido;
    public final boolean usaOrigem;
    public final boolean usaDestino;

    Algoritmo(String nome, String sigla, Representacao rep, GraphType tipo, boolean usaOrigem, boolean usaDestino) {
        this.nome = nome;
        this.sigla = sigla;
        this.representacaoAula = rep;
        this.tipoExigido = tipo;
        this.usaOrigem = usaOrigem;
        this.usaDestino = usaDestino;
    }

    abstract Object executar(IGraph g, int s, int t);

    abstract void imprimir(Object resultado, IGraph g, PrintStream out, int maxLinhas);

    /** Tipo de grafo a usar ao ler um arquivo .gr para este algoritmo. */
    public GraphType tipoParaArquivo() {
        return tipoExigido == null ? GraphType.DIRECTED : tipoExigido;
    }

    public static Algoritmo parse(String s) {
        String t = s.trim().toUpperCase().replace('-', '_');
        for (Algoritmo a : values()) {
            if (a.name().equals(t) || a.sigla.equals(t)) return a;
        }
        if (t.equals("DJ")) return DIJKSTRA;
        if (t.equals("TOPOLOGICA") || t.equals("TS")) return ORDENACAO_TOPOLOGICA;
        throw new IllegalArgumentException("Algoritmo desconhecido: " + s
                + " (use BFS, DFS, TOPO, KRUSKAL, PRIM, BF, DIJKSTRA, FW, FF)");
    }
}
