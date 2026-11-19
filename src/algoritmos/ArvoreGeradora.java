package algoritmos;

import grafo.Edge;
import grafo.IGraph;

import java.io.PrintStream;
import java.util.List;

/** Resultado de Kruskal/Prim: conjunto A de arestas da árvore (ou floresta) geradora mínima. */
public final class ArvoreGeradora {

    public final List<Edge> arestas;
    public final double pesoTotal;
    public final int numVertices;

    ArvoreGeradora(List<Edge> arestas, int numVertices) {
        this.arestas = arestas;
        this.numVertices = numVertices;
        double s = 0;
        for (Edge e : arestas) s += e.getWeight();
        this.pesoTotal = s;
    }

    /** Uma árvore geradora tem exatamente |V| - 1 arestas; menos que isso => grafo desconexo (floresta). */
    public boolean ehArvore() {
        return arestas.size() == Math.max(0, numVertices - 1);
    }

    public void imprimir(IGraph g, PrintStream out, int maxLinhas) {
        out.println("Arestas de A (na ordem em que foram adicionadas):");
        int k = 0;
        for (Edge e : arestas) {
            if (k++ == maxLinhas) { out.println("  ... (" + (arestas.size() - maxLinhas) + " arestas omitidas)"); break; }
            out.println("  " + e);
        }
        out.println("|A| = " + arestas.size() + " arestas (|V|-1 = " + Math.max(0, numVertices - 1) + ")");
        out.println("Peso total da " + (ehArvore() ? "árvore geradora mínima" : "FLORESTA geradora mínima (grafo desconexo)")
                + " = " + Edge.fmt(pesoTotal));
    }
}
