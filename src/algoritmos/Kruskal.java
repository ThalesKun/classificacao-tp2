package algoritmos;

import grafo.Edge;
import grafo.GraphType;
import grafo.IGraph;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * AGM-KRUSKAL(G, w) (CLRS / slides). Grafo NÃO-DIRIGIDO e ponderado; representação de aula: LA.
 * Usa conjuntos disjuntos (união pelo posto + compressão de caminho).
 * Tempo: O(E lg V).
 */
public final class Kruskal {

    private Kruskal() {}

    public static ArvoreGeradora executar(IGraph g) {
        if (g.type() != GraphType.UNDIRECTED) {
            throw new IllegalArgumentException("Kruskal exige grafo NÃO-DIRIGIDO ponderado");
        }
        int n = g.numVertices();
        List<Edge> a = new ArrayList<>();                      // 1  A = Ø
        ConjuntosDisjuntos cd = new ConjuntosDisjuntos(n);
        for (int v = 0; v < n; v++) cd.criaConjunto(v);       // 2-3
        List<Edge> lista = new ArrayList<>(g.edges());         // 4  lista única das arestas de G.E
        lista.sort(Comparator.comparingDouble(Edge::getWeight)); // 5  ordem crescente de peso
        for (Edge e : lista) {                                  // 6
            int u = e.getU().getId(), v = e.getV().getId();
            if (cd.encontraConjunto(u) != cd.encontraConjunto(v)) { // 7
                a.add(e);                                       // 8
                cd.uniao(u, v);                                 // 9
            }
        }
        return new ArvoreGeradora(a, n);                       // 10
    }
}
