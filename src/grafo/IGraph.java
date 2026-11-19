package grafo;

import java.util.List;

/**
 * Interface de grafo conforme o modelo UML da disciplina.
 * Implementada por {@link AdjListGraph} (Lista de Adjacência - LA)
 * e {@link AdjMatrixGraph} (Matriz de Adjacência - MA).
 *
 * Convenções:
 * <ul>
 *   <li>vértices numerados de 0 a numVertices()-1 (o rótulo pode guardar a numeração original);</li>
 *   <li>addEdge(u, v) cria aresta não ponderada (peso padrão = 1);</li>
 *   <li>addEdge(u, v, w) cria aresta ponderada;</li>
 *   <li>adj(u) devolve as arestas que saem de u, sempre com getU() == u
 *       (em grafo não-orientado a aresta aparece "vista" a partir de cada extremo);</li>
 *   <li>edges() devolve cada aresta uma única vez (também em grafo não-orientado).</li>
 * </ul>
 */
public interface IGraph {

    GraphType type();

    List<Vertex> vertices();

    List<Edge> edges();

    void addEdge(int u, int v);

    void addEdge(int u, int v, double weight);

    Edge getEdge(int u, int v);

    List<Edge> adj(int u);

    int numVertices();

    int numEdges();
}
