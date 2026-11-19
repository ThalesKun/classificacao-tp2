package algoritmos;

import grafo.Edge;
import grafo.IGraph;

/**
 * BELLMAN-FORD(G, w, s) (CLRS / slides). Grafo dirigido ponderado; admite pesos negativos.
 * Retorna FALSO se houver ciclo de peso negativo alcançável a partir de s.
 *
 * "for cada aresta (u, v) ∈ G.E" é percorrido pela própria representação:
 * para cada u, para cada aresta em Adj[u]. Assim o custo de uma passagem é
 * Theta(V + E) na LA e Theta(V^2) na MA, e o algoritmo todo é
 * O(V^2 + VE) na LA e O(V^3) na MA - é isso que o experimento compara.
 */
public final class BellmanFord {

    private BellmanFord() {}

    /** Versão fiel ao pseudocódigo: sempre |V|-1 passagens. */
    public static CaminhosMinimos executar(IGraph g, int s) {
        return executar(g, s, false);
    }

    /**
     * @param paradaAntecipada se true, interrompe quando uma passagem inteira não relaxa nenhuma
     *                         aresta (otimização clássica; NÃO faz parte do pseudocódigo da aula).
     */
    public static CaminhosMinimos executar(IGraph g, int s, boolean paradaAntecipada) {
        int n = g.numVertices();
        double[] d = new double[n];
        int[] pi = new int[n];
        CaminhosMinimos.inicializaOrigemUnica(d, pi, s);       // 1

        for (int i = 1; i <= n - 1; i++) {                       // 2
            boolean mudou = false;
            for (int u = 0; u < n; u++) {                        // 3  cada aresta (u, v) ∈ G.E
                for (Edge e : g.adj(u)) {
                    if (CaminhosMinimos.relaxa(d, pi, u, e.getV().getId(), e.getWeight())) { // 4
                        mudou = true;
                    }
                }
            }
            if (paradaAntecipada && !mudou) break;
        }
        for (int u = 0; u < n; u++) {                            // 5
            for (Edge e : g.adj(u)) {
                if (d[e.getV().getId()] > d[u] + e.getWeight()) { // 6
                    return new CaminhosMinimos("Bellman-Ford", s, d, pi, false); // 7 FALSO
                }
            }
        }
        return new CaminhosMinimos("Bellman-Ford", s, d, pi, true);  // 8 VERDADE
    }
}
