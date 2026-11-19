package grafo;

import java.io.IOException;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/** Utilitários: densidade, conversão entre representações e visualização (impressão / Graphviz). */
public final class Grafos {

    private Grafos() {}

    /** D = |E| / (|V|(|V|-1)) para dígrafo; D = 2|E| / (|V|(|V|-1)) para grafo não-orientado. */
    public static double densidade(int v, int e, GraphType tipo) {
        if (v < 2) return 0.0;
        double max = (double) v * (v - 1);
        return (tipo == GraphType.UNDIRECTED ? 2.0 * e : e) / max;
    }

    public static double densidade(IGraph g) {
        return densidade(g.numVertices(), g.numEdges(), g.type());
    }

    /** true se alguma aresta tem peso diferente do padrão (1). */
    public static boolean ponderado(IGraph g) {
        for (Edge e : g.edges()) if (e.getWeight() != Edge.DEFAULT_WEIGHT) return true;
        return false;
    }

    /** Cria uma cópia do grafo na outra representação (mesmos vértices, rótulos e arestas). */
    public static IGraph converter(IGraph g, Representacao rep) {
        IGraph h = rep.criar(g.numVertices(), g.type());
        for (int i = 0; i < g.numVertices(); i++) h.vertices().get(i).setLabel(g.vertices().get(i).getLabel());
        for (Edge e : g.edges()) h.addEdge(e.getU().getId(), e.getV().getId(), e.getWeight());
        return h;
    }

    /** Busca o índice de um vértice pelo rótulo (ou pelo número, se não houver rótulo igual). */
    public static int indice(IGraph g, String rotulo) {
        String r = rotulo.trim();
        for (Vertex v : g.vertices()) if (v.getLabel().equals(r)) return v.getId();
        for (Vertex v : g.vertices()) if (v.getLabel().equalsIgnoreCase(r)) return v.getId();
        throw new IllegalArgumentException("Vértice '" + rotulo + "' não existe no grafo");
    }

    public static String rotulo(IGraph g, int id) {
        return id < 0 ? "NIL" : g.vertices().get(id).getLabel();
    }

    public static String descricao(IGraph g) {
        return String.format(Locale.ROOT, "%s, %s | %s | |V|=%d, |E|=%d, D=%.4f",
                g.type() == GraphType.DIRECTED ? "DIRIGIDO (dígrafo)" : "NÃO-DIRIGIDO",
                ponderado(g) ? "ponderado" : "não ponderado",
                Representacao.de(g).descricao(), g.numVertices(), g.numEdges(), densidade(g));
    }

    /**
     * Imprime o grafo de entrada: resumo, lista de adjacência e (se pequeno) matriz de adjacência.
     * @param maxVertices quantos vértices listar no máximo (grafos grandes são truncados)
     */
    public static void imprimir(IGraph g, PrintStream out, int maxVertices) {
        boolean pond = ponderado(g);
        out.println("Grafo: " + descricao(g));
        out.println("Lista de adjacência" + (pond ? " [vizinho(peso)]" : "") + ":");
        int n = g.numVertices();
        int lim = Math.min(n, maxVertices);
        int larg = 3;
        for (int u = 0; u < lim; u++) larg = Math.max(larg, g.vertices().get(u).getLabel().length());
        for (int u = 0; u < lim; u++) {
            StringBuilder sb = new StringBuilder();
            sb.append(String.format("  %" + larg + "s ->", g.vertices().get(u)));
            List<Edge> adj = g.adj(u);
            int k = 0;
            for (Edge e : adj) {
                if (k == 25) { sb.append(" ... (+").append(adj.size() - 25).append(")"); break; }
                sb.append(' ').append(e.getV());
                if (pond) sb.append('(').append(Edge.fmt(e.getWeight())).append(')');
                k++;
            }
            out.println(sb);
        }
        if (lim < n) out.println("  ... (" + (n - lim) + " vértices omitidos)");
        if (n <= 20) imprimirMatriz(g, out);
    }

    public static void imprimirMatriz(IGraph g, PrintStream out) {
        boolean pond = ponderado(g);
        int n = g.numVertices();
        int w = 4;
        for (Vertex v : g.vertices()) w = Math.max(w, v.getLabel().length() + 1);
        for (Edge e : g.edges()) w = Math.max(w, Edge.fmt(e.getWeight()).length() + 1);
        String f = "%" + w + "s";
        out.println("Matriz de adjacência" + (pond ? " (pesos; '.' = sem aresta)" : " (1 = aresta; 0 = sem aresta)") + ":");
        StringBuilder sb = new StringBuilder(String.format(f, ""));
        for (int j = 0; j < n; j++) sb.append(String.format(f, g.vertices().get(j)));
        out.println(sb);
        for (int i = 0; i < n; i++) {
            sb = new StringBuilder(String.format(f, g.vertices().get(i)));
            for (int j = 0; j < n; j++) {
                Edge e = g.getEdge(i, j);
                String c = e == null ? (pond ? "." : "0") : (pond ? Edge.fmt(e.getWeight()) : "1");
                sb.append(String.format(f, c));
            }
            out.println(sb);
        }
    }

    /** Exporta o grafo no formato DOT (Graphviz). Visualizar com: dot -Tpng arq.dot -o arq.png */
    public static void exportarDot(IGraph g, Path destino) throws IOException {
        boolean dir = g.type() == GraphType.DIRECTED;
        boolean pond = ponderado(g);
        try (PrintWriter pw = new PrintWriter(Files.newBufferedWriter(destino, StandardCharsets.UTF_8))) {
            pw.println((dir ? "digraph" : "graph") + " G {");
            pw.println("  rankdir=LR; node [shape=circle];");
            for (Vertex v : g.vertices()) pw.println("  \"" + v.getLabel() + "\";");
            for (Edge e : g.edges()) {
                pw.print("  \"" + e.getU() + "\" " + (dir ? "->" : "--") + " \"" + e.getV() + "\"");
                if (pond) pw.print(" [label=\"" + Edge.fmt(e.getWeight()) + "\"]");
                pw.println(";");
            }
            pw.println("}");
        }
    }
}
