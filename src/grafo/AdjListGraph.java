package grafo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Grafo representado por LISTA DE ADJACÊNCIA (LA) - modelo UML da disciplina.
 *
 * Adj[u] guarda as arestas que saem de u. Memória: Theta(V + E).
 * Grafo não-orientado: (u, v) aparece em Adj[u] e em Adj[v] (soma dos comprimentos = 2|E|).
 *
 * Grafo simples: inserir de novo uma aresta (u, v) já existente SUBSTITUI a anterior
 * (mesmo comportamento da matriz, para que LA e MA representem sempre o mesmo grafo).
 */
public class AdjListGraph implements IGraph {

    private final List<Vertex> vertices;
    private final List<Edge> edges;
    private final List<List<Edge>> adj;
    private final GraphType type;

    public AdjListGraph(int numVertices, GraphType type) {
        if (numVertices < 0) throw new IllegalArgumentException("Número de vértices não pode ser negativo: " + numVertices);
        if (type == null) throw new IllegalArgumentException("Tipo do grafo não pode ser nulo");
        this.type = type;
        this.vertices = new ArrayList<>(numVertices);
        this.edges = new ArrayList<>();
        this.adj = new ArrayList<>(numVertices);
        for (int i = 0; i < numVertices; i++) {
            vertices.add(new Vertex(i));
            adj.add(new ArrayList<Edge>());
        }
    }

    @Override
    public GraphType type() {
        return type;
    }

    @Override
    public List<Vertex> vertices() {
        return Collections.unmodifiableList(vertices);
    }

    @Override
    public List<Edge> edges() {
        return Collections.unmodifiableList(edges);
    }

    @Override
    public void addEdge(int u, int v) {
        addEdge(u, v, Edge.DEFAULT_WEIGHT);
    }

    @Override
    public void addEdge(int u, int v, double weight) {
        validateVertex(u);
        validateVertex(v);
        Vertex vu = vertices.get(u), vv = vertices.get(v);
        Edge e = new Edge(vu, vv, weight);

        int idx = indexOf(adj.get(u), v);
        if (idx >= 0) {                              // aresta já existe -> substitui
            Edge old = adj.get(u).get(idx);
            adj.get(u).set(idx, e);
            replaceInEdgeList(u, v, e);
            if (type == GraphType.UNDIRECTED && u != v) {
                int j = indexOf(adj.get(v), u);
                adj.get(v).set(j, new Edge(vv, vu, weight));
            }
            return;
        }
        edges.add(e);
        adj.get(u).add(e);
        if (type == GraphType.UNDIRECTED && u != v) {
            adj.get(v).add(new Edge(vv, vu, weight));   // mesma aresta vista a partir de v
        }
    }

    @Override
    public Edge getEdge(int u, int v) {
        validateVertex(u);
        validateVertex(v);
        for (Edge e : adj.get(u)) {
            if (e.getV().getId() == v) return e;
        }
        return null;
    }

    /** Theta(grau(u)): devolve diretamente a lista de adjacência de u (somente leitura). */
    @Override
    public List<Edge> adj(int u) {
        validateVertex(u);
        return Collections.unmodifiableList(adj.get(u));
    }

    @Override
    public int numVertices() {
        return vertices.size();
    }

    @Override
    public int numEdges() {
        return edges.size();
    }

    private void validateVertex(int u) {
        if (u < 0 || u >= numVertices()) {
            throw new IndexOutOfBoundsException("Vértice " + u + " fora do intervalo [0, " + (numVertices() - 1) + "]");
        }
    }

    private static int indexOf(List<Edge> list, int v) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getV().getId() == v) return i;
        }
        return -1;
    }

    private void replaceInEdgeList(int u, int v, Edge e) {
        for (int i = 0; i < edges.size(); i++) {
            Edge x = edges.get(i);
            int a = x.getU().getId(), b = x.getV().getId();
            boolean same = (a == u && b == v) || (type == GraphType.UNDIRECTED && a == v && b == u);
            if (same) {
                edges.set(i, e);
                return;
            }
        }
    }
}
