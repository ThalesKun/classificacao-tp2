package app;

import grafo.GraphType;
import grafo.IGraph;
import grafo.Representacao;

/**
 * Grafos de entrada de exemplo para cada algoritmo, retirados dos slides / CLRS
 * (assim os resultados podem ser conferidos com as figuras das aulas).
 */
public final class Exemplos {

    private Exemplos() {}

    /** Exemplo apropriado para o algoritmo, na representação pedida. */
    public static IGraph para(Algoritmo a, Representacao rep) {
        switch (a) {
            case BFS: return bfs(rep);
            case DFS: return dfs(rep);
            case ORDENACAO_TOPOLOGICA: return ordenacaoTopologica(rep);
            case KRUSKAL:
            case PRIM: return agm(rep);
            case BELLMAN_FORD: return bellmanFord(rep);
            case DIJKSTRA: return dijkstra(rep);
            case FLOYD_WARSHALL: return floydWarshall(rep);
            case FORD_FULKERSON: return fluxo(rep);
            default: throw new IllegalArgumentException(a.name());
        }
    }

    /** Vértice de origem usado no exemplo (rótulo). */
    public static String origem(Algoritmo a) {
        switch (a) {
            case BFS: return "s";
            case PRIM: return "a";
            case BELLMAN_FORD:
            case DIJKSTRA:
            case FORD_FULKERSON: return "s";
            default: return null;
        }
    }

    /** Vértice de destino usado no exemplo (rótulo). */
    public static String destino(Algoritmo a) {
        return a == Algoritmo.FORD_FULKERSON ? "t" : null;
    }

    /** Monta um grafo a partir de rótulos e triplas {u, v, peso}. Peso null => aresta não ponderada. */
    static IGraph montar(Representacao rep, GraphType tipo, String[] rotulos, Object[][] arestas) {
        IGraph g = rep.criar(rotulos.length, tipo);
        for (int i = 0; i < rotulos.length; i++) g.vertices().get(i).setLabel(rotulos[i]);
        for (Object[] a : arestas) {
            int u = idx(rotulos, (String) a[0]);
            int v = idx(rotulos, (String) a[1]);
            if (a.length < 3 || a[2] == null) g.addEdge(u, v);
            else g.addEdge(u, v, ((Number) a[2]).doubleValue());
        }
        return g;
    }

    private static int idx(String[] r, String x) {
        for (int i = 0; i < r.length; i++) if (r[i].equals(x)) return i;
        throw new IllegalArgumentException(x);
    }

    /** BFS - grafo não dirigido, não ponderado (CLRS, figura da busca em largura). Origem s. */
    public static IGraph bfs(Representacao rep) {
        return montar(rep, GraphType.UNDIRECTED,
                new String[]{"r", "s", "t", "u", "v", "w", "x", "y"},
                new Object[][]{{"r", "s"}, {"r", "v"}, {"s", "w"}, {"w", "t"}, {"w", "x"},
                        {"t", "x"}, {"t", "u"}, {"x", "u"}, {"x", "y"}, {"u", "y"}});
    }

    /** DFS - grafo dirigido, não ponderado (CLRS, figura da busca em profundidade). */
    public static IGraph dfs(Representacao rep) {
        return montar(rep, GraphType.DIRECTED,
                new String[]{"u", "v", "w", "x", "y", "z"},
                new Object[][]{{"u", "v"}, {"u", "x"}, {"v", "y"}, {"w", "y"}, {"w", "z"},
                        {"x", "v"}, {"y", "x"}, {"z", "z"}});
    }

    /** Ordenação topológica - GAD do Professor Bumstead se vestindo (CLRS / slides). */
    public static IGraph ordenacaoTopologica(Representacao rep) {
        return montar(rep, GraphType.DIRECTED,
                new String[]{"cueca", "calca", "cinto", "camisa", "gravata", "paleto", "meias", "sapatos", "relogio"},
                new Object[][]{{"cueca", "calca"}, {"cueca", "sapatos"}, {"calca", "cinto"}, {"calca", "sapatos"},
                        {"cinto", "paleto"}, {"camisa", "cinto"}, {"camisa", "gravata"}, {"gravata", "paleto"},
                        {"meias", "sapatos"}});
    }

    /** AGM - grafo não dirigido ponderado de 9 vértices (CLRS / slides). Peso da AGM = 37. */
    public static IGraph agm(Representacao rep) {
        return montar(rep, GraphType.UNDIRECTED,
                new String[]{"a", "b", "c", "d", "e", "f", "g", "h", "i"},
                new Object[][]{{"a", "b", 4}, {"a", "h", 8}, {"b", "c", 8}, {"b", "h", 11}, {"c", "d", 7},
                        {"c", "f", 4}, {"c", "i", 2}, {"d", "e", 9}, {"d", "f", 14}, {"e", "f", 10},
                        {"f", "g", 2}, {"g", "h", 1}, {"g", "i", 6}, {"h", "i", 7}});
    }

    /** Bellman-Ford - dígrafo com pesos negativos, sem ciclo negativo (CLRS / slides). */
    public static IGraph bellmanFord(Representacao rep) {
        return montar(rep, GraphType.DIRECTED,
                new String[]{"s", "t", "x", "y", "z"},
                new Object[][]{{"s", "t", 6}, {"s", "y", 7}, {"t", "x", 5}, {"t", "y", 8}, {"t", "z", -4},
                        {"x", "t", -2}, {"y", "x", -3}, {"y", "z", 9}, {"z", "x", 7}, {"z", "s", 2}});
    }

    /** Bellman-Ford - variação com ciclo de peso negativo alcançável (deve retornar FALSO). */
    public static IGraph bellmanFordCicloNegativo(Representacao rep) {
        return montar(rep, GraphType.DIRECTED,
                new String[]{"s", "a", "b", "c"},
                new Object[][]{{"s", "a", 3}, {"a", "b", 2}, {"b", "c", -6}, {"c", "a", 1}});
    }

    /** Dijkstra - dígrafo com pesos não negativos (CLRS / slides). */
    public static IGraph dijkstra(Representacao rep) {
        return montar(rep, GraphType.DIRECTED,
                new String[]{"s", "t", "x", "y", "z"},
                new Object[][]{{"s", "t", 10}, {"s", "y", 5}, {"t", "x", 1}, {"t", "y", 2}, {"x", "z", 4},
                        {"y", "t", 3}, {"y", "x", 9}, {"y", "z", 2}, {"z", "s", 7}, {"z", "x", 6}});
    }

    /** Floyd-Warshall - dígrafo de 5 vértices com pesos negativos (CLRS / slides). */
    public static IGraph floydWarshall(Representacao rep) {
        return montar(rep, GraphType.DIRECTED,
                new String[]{"1", "2", "3", "4", "5"},
                new Object[][]{{"1", "2", 3}, {"1", "3", 8}, {"1", "5", -4}, {"2", "4", 1}, {"2", "5", 7},
                        {"3", "2", 4}, {"4", "1", 2}, {"4", "3", -5}, {"5", "4", 6}});
    }

    /** Ford-Fulkerson - rede de fluxo do CLRS / slides (s, v1..v4, t). Fluxo máximo = 23. */
    public static IGraph fluxo(Representacao rep) {
        return montar(rep, GraphType.DIRECTED,
                new String[]{"s", "v1", "v2", "v3", "v4", "t"},
                new Object[][]{{"s", "v1", 16}, {"s", "v2", 13}, {"v1", "v3", 12}, {"v2", "v1", 4},
                        {"v2", "v4", 14}, {"v3", "v2", 9}, {"v3", "t", 20}, {"v4", "v3", 7}, {"v4", "t", 4}});
    }
}
