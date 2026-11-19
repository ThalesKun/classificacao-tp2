package grafo;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Grafo representado por MATRIZ DE ADJACÊNCIA (MA) - modelo UML da disciplina.
 *
 * matrix[u][v] guarda a aresta (u, v) ou null (NIL) se não existe. Memória: Theta(V^2).
 * Grafo não-orientado: matriz simétrica (A = A^T).
 *
 * Grafo simples: inserir de novo uma aresta (u, v) já existente SUBSTITUI a anterior.
 */
public class AdjMatrixGraph implements IGraph {

    private final List<Vertex> vertices;
    private final List<Edge> edges;
    private final Edge[][] matrix;
    private final GraphType type;

    public AdjMatrixGraph(int numVertices, GraphType type) {
        if (numVertices < 0) throw new IllegalArgumentException("Número de vértices não pode ser negativo: " + numVertices);
        if (type == null) throw new IllegalArgumentException("Tipo do grafo não pode ser nulo");
        this.type = type;
        this.vertices = new ArrayList<>(numVertices);
        this.edges = new ArrayList<>();
        this.matrix = new Edge[numVertices][numVertices];
        for (int i = 0; i < numVertices; i++) {
            vertices.add(new Vertex(i));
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

        if (matrix[u][v] != null) {                 // aresta já existe -> substitui
            replaceInEdgeList(u, v, e);
        } else {
            edges.add(e);
        }
        matrix[u][v] = e;
        if (type == GraphType.UNDIRECTED && u != v) {
            matrix[v][u] = new Edge(vv, vu, weight);  // matriz simétrica
        }
    }

    /** Theta(1): acesso direto à posição [u][v] da matriz. */
    @Override
    public Edge getEdge(int u, int v) {
        validateVertex(u);
        validateVertex(v);
        return matrix[u][v];
    }

    /**
     * Devolve uma VISÃO (somente leitura, sem cópia) da linha u da matriz.
     * Percorrer essa lista com for-each equivale a:
     * <pre>  for v = 0 .. |V|-1:  if matrix[u][v] != NIL: ...</pre>
     * ou seja, custa Theta(V) por vértice, independentemente do grau de u.
     * É esse custo que diferencia a MA da LA quando os algoritmos percorrem Adj[u].
     */
    @Override
    public List<Edge> adj(int u) {
        validateVertex(u);
        return new LinhaDaMatriz(matrix[u]);
    }

    /** Lista somente leitura apoiada diretamente em uma linha da matriz (ignora as posições nulas). */
    private static final class LinhaDaMatriz extends AbstractList<Edge> {
        private final Edge[] linha;

        LinhaDaMatriz(Edge[] linha) {
            this.linha = linha;
        }

        @Override
        public Iterator<Edge> iterator() {
            return new Iterator<Edge>() {
                private int v = proxima(0);

                private int proxima(int i) {
                    while (i < linha.length && linha[i] == null) i++;
                    return i;
                }

                @Override
                public boolean hasNext() {
                    return v < linha.length;
                }

                @Override
                public Edge next() {
                    if (v >= linha.length) throw new NoSuchElementException();
                    Edge e = linha[v];
                    v = proxima(v + 1);
                    return e;
                }
            };
        }

        /** Theta(V). */
        @Override
        public int size() {
            int k = 0;
            for (Edge e : linha) if (e != null) k++;
            return k;
        }

        /** Theta(V): acesso posicional exige percorrer a linha. */
        @Override
        public Edge get(int index) {
            if (index < 0) throw new IndexOutOfBoundsException("índice " + index);
            int k = 0;
            for (Edge e : linha) {
                if (e != null && k++ == index) return e;
            }
            throw new IndexOutOfBoundsException("índice " + index);
        }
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
