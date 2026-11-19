package algoritmos;

import grafo.Edge;
import grafo.GraphType;
import grafo.Grafos;
import grafo.IGraph;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/**
 * Busca em Profundidade - DFS(G) e DFS-VISITA(G, u) (CLRS / slides).
 * Representação de aula: lista de adjacência. Grafo dirigido ou não dirigido.
 * Calcula carimbos de tempo d/f, predecessores pi e classifica as arestas:
 * T (árvore), B (retorno), F (avanço) e C (cruzada).
 * Tempo: Theta(V + E) com LA; Theta(V^2) com MA.
 */
public final class BuscaEmProfundidade {

    private final IGraph g;
    private final Cor[] cor;
    private final int[] d, f, pi;
    private final LinkedList<Integer> listaTermino = new LinkedList<>(); // vértices inseridos à frente ao terminar
    private final List<String> classificacao = new ArrayList<>();
    private final int[] contagem = new int[4]; // T, B, F, C
    private int tempo;

    private BuscaEmProfundidade(IGraph g) {
        this.g = g;
        int n = g.numVertices();
        cor = new Cor[n];
        d = new int[n];
        f = new int[n];
        pi = new int[n];
    }

    public static Resultado executar(IGraph g) {
        BuscaEmProfundidade b = new BuscaEmProfundidade(g);
        b.dfs();
        return new Resultado(b.d, b.f, b.pi, b.listaTermino, b.classificacao, b.contagem);
    }

    private void dfs() {
        int n = g.numVertices();
        for (int u = 0; u < n; u++) {          // 1-3
            cor[u] = Cor.BRANCO;
            pi[u] = -1;
        }
        tempo = 0;                             // 4
        for (int u = 0; u < n; u++) {          // 5
            if (cor[u] == Cor.BRANCO) {        // 6
                dfsVisita(u);                  // 7
            }
        }
    }

    private void dfsVisita(int u) {
        tempo = tempo + 1;                     // 1
        d[u] = tempo;                          // 2
        cor[u] = Cor.CINZA;                    // 3
        for (Edge e : g.adj(u)) {              // 4  explorar cada aresta (u, v)
            int v = e.getV().getId();
            classificar(u, v);
            if (cor[v] == Cor.BRANCO) {        // 5
                pi[v] = u;                     // 6
                dfsVisita(v);                  // 7
            }
        }
        tempo = tempo + 1;                     // 8
        f[u] = tempo;                          // 9
        cor[u] = Cor.PRETO;                    // 10
        listaTermino.addFirst(u);              // usado pela ordenação topológica
    }

    private void classificar(int u, int v) {
        char tipo;
        if (g.type() == GraphType.UNDIRECTED) {
            // Em grafo não-dirigido a aresta é classificada na 1ª vez em que é explorada: só há T e B.
            if (cor[v] == Cor.BRANCO) tipo = 'T';
            else if (cor[v] == Cor.CINZA && v != pi[u]) tipo = 'B';
            else return;                       // já classificada a partir do outro extremo
        } else {
            if (cor[v] == Cor.BRANCO) tipo = 'T';
            else if (cor[v] == Cor.CINZA) tipo = 'B';
            else if (d[u] < d[v]) tipo = 'F';
            else tipo = 'C';
        }
        contagem["TBFC".indexOf(tipo)]++;
        if (classificacao.size() < 200) {
            classificacao.add("(" + Grafos.rotulo(g, u) + "," + Grafos.rotulo(g, v) + "):" + tipo);
        }
    }

    public static final class Resultado {
        public final int[] d, f, pi;
        /** Vértices em ordem decrescente de tempo de término (inseridos à frente da lista). */
        public final List<Integer> listaTermino;
        public final List<String> classificacaoArestas;
        /** Quantidade de arestas T, B, F e C, nessa ordem. */
        public final int[] contagem;

        Resultado(int[] d, int[] f, int[] pi, List<Integer> listaTermino, List<String> cls, int[] contagem) {
            this.d = d;
            this.f = f;
            this.pi = pi;
            this.listaTermino = listaTermino;
            this.classificacaoArestas = cls;
            this.contagem = contagem;
        }

        /** true se há aresta de retorno (B): em dígrafo, significa que o grafo tem ciclo. */
        public boolean temArestaDeRetorno() {
            return contagem[1] > 0;
        }

        public void imprimir(IGraph g, PrintStream out, int maxLinhas) {
            out.printf("%8s | %5s | %5s | %6s%n", "vértice", "d", "f", "pi");
            int lim = Math.min(maxLinhas, g.numVertices());
            for (int v = 0; v < lim; v++) {
                out.printf("%8s | %5d | %5d | %6s%n", Grafos.rotulo(g, v), d[v], f[v], Grafos.rotulo(g, pi[v]));
            }
            if (lim < g.numVertices()) out.println("... (" + (g.numVertices() - lim) + " vértices omitidos)");
            out.println("Estrutura de parênteses (d/f): " + parenteses(g, maxLinhas));
            int arvores = 0;
            for (int p : pi) if (p == -1) arvores++;
            out.println("Floresta de busca em profundidade: " + arvores + " árvore(s); arestas de árvore: "
                    + Caminhos.arestasArvore(g, pi, maxLinhas));
            out.printf("Classificação das arestas: T=%d  B=%d  F=%d  C=%d%n", contagem[0], contagem[1], contagem[2], contagem[3]);
            int k = Math.min(classificacaoArestas.size(), maxLinhas);
            out.println("  " + String.join(" ", classificacaoArestas.subList(0, k))
                    + (classificacaoArestas.size() > k ? " ..." : ""));
        }

        private String parenteses(IGraph g, int max) {
            int n = g.numVertices();
            int[] evento = new int[2 * n + 1];        // tempo -> vértice (+1 descoberta, -1 término)
            for (int v = 0; v < n; v++) {
                evento[d[v]] = v + 1;
                evento[f[v]] = -(v + 1);
            }
            StringBuilder sb = new StringBuilder();
            for (int t = 1; t <= 2 * n; t++) {
                if (t > 2 * max) { sb.append(" ..."); break; }
                int e = evento[t];
                if (e > 0) sb.append('(').append(Grafos.rotulo(g, e - 1)).append(' ');
                else sb.append(Grafos.rotulo(g, -e - 1)).append(") ");
            }
            return sb.toString().trim();
        }
    }
}
