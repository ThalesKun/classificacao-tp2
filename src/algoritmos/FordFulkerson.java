package algoritmos;

import grafo.Edge;
import grafo.GraphType;
import grafo.Grafos;
import grafo.IGraph;

import java.io.PrintStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * FORD-FULKERSON(G, s, t) (CLRS / slides). Fluxo máximo em rede de fluxo (grafo dirigido;
 * o peso de cada aresta é a sua capacidade c(u, v)).
 *
 * Capacidades c e fluxos f ficam em matrizes |V| x |V| (c(u,v) = 0 se (u,v) ∉ E).
 * Capacidade residual: cf(u,v) = c(u,v) - f(u,v) + f(v,u).
 * Aumento ao longo de p (linhas 5-8 dos slides): para cada (u,v) em p, primeiro cancela fluxo
 * de (v,u) e o restante soma em (u,v). Sem arestas antiparalelas isso é exatamente
 *    if (u,v) ∈ G.E: (u,v).f += cf(p)   else: (v,u).f -= cf(p)
 * e com antiparalelas (comuns nos grafos aleatórios) continua correto, dispensando a
 * transformação com vértice extra v' mostrada nos slides.
 *
 * O caminho aumentador é procurado por BFS (= Edmonds-Karp, O(VE^2)) ou DFS (Ford-Fulkerson básico).
 */
public final class FordFulkerson {

    public enum Busca { LARGURA, PROFUNDIDADE }

    private static final double EPS = 1e-12;

    private FordFulkerson() {}

    public static Resultado executar(IGraph g, int s, int t) {
        return executar(g, s, t, Busca.LARGURA);
    }

    public static Resultado executar(IGraph g, int s, int t, Busca busca) {
        if (g.type() != GraphType.DIRECTED) throw new IllegalArgumentException("Fluxo máximo exige grafo DIRIGIDO (rede de fluxo)");
        if (s == t) throw new IllegalArgumentException("Origem e destino devem ser diferentes");
        int n = g.numVertices();
        double[][] c = new double[n][n];
        double[][] f = new double[n][n];               // 1-2  (u,v).f = 0
        boolean[][] viz = new boolean[n][n];
        for (int u = 0; u < n; u++) {
            for (Edge e : g.adj(u)) {
                int v = e.getV().getId();
                if (u == v) continue;                  // autolaço não transporta fluxo
                if (e.getWeight() < 0) throw new IllegalArgumentException("Capacidade negativa em " + e);
                c[u][v] += e.getWeight();
                viz[u][v] = viz[v][u] = true;
            }
        }
        int[][] vizinhos = new int[n][];               // vizinhos na rede residual (saída ∪ entrada)
        for (int u = 0; u < n; u++) {
            int k = 0;
            for (int v = 0; v < n; v++) if (viz[u][v]) k++;
            vizinhos[u] = new int[k];
            k = 0;
            for (int v = 0; v < n; v++) if (viz[u][v]) vizinhos[u][k++] = v;
        }

        int[] pi = new int[n];
        double fluxo = 0;
        List<String> log = new ArrayList<>();
        int iteracoes = 0;
        while (busca == Busca.LARGURA ? bfs(c, f, vizinhos, s, t, pi) : dfs(c, f, vizinhos, s, t, pi)) { // 3
            double cfp = Double.POSITIVE_INFINITY;                                   // 4
            for (int v = t; v != s; v = pi[v]) cfp = Math.min(cfp, residual(c, f, pi[v], v));
            for (int v = t; v != s; v = pi[v]) {                                     // 5
                int u = pi[v];
                double cancela = Math.min(cfp, f[v][u]);
                f[v][u] -= cancela;                                                  // 8
                f[u][v] += cfp - cancela;                                            // 6-7
            }
            fluxo += cfp;
            iteracoes++;
            if (log.size() < 30) log.add(formatarCaminho(g, pi, s, t) + "  cf(p) = " + Edge.fmt(cfp));
        }
        boolean[] ladoS = new boolean[n];              // vértices alcançáveis de s na rede residual final
        bfs(c, f, vizinhos, s, -1, pi);
        for (int v = 0; v < n; v++) ladoS[v] = (v == s) || pi[v] != -1;
        return new Resultado(s, t, fluxo, c, f, ladoS, iteracoes, log, busca);
    }

    private static double residual(double[][] c, double[][] f, int u, int v) {
        return c[u][v] - f[u][v] + f[v][u];
    }

    /** BFS na rede residual; preenche pi e devolve true se alcançou t. */
    private static boolean bfs(double[][] c, double[][] f, int[][] viz, int s, int t, int[] pi) {
        Arrays.fill(pi, -1);
        boolean[] vis = new boolean[pi.length];
        ArrayDeque<Integer> q = new ArrayDeque<>();
        q.add(s);
        vis[s] = true;
        while (!q.isEmpty()) {
            int u = q.poll();
            for (int v : viz[u]) {
                if (!vis[v] && residual(c, f, u, v) > EPS) {
                    vis[v] = true;
                    pi[v] = u;
                    if (v == t) return true;
                    q.add(v);
                }
            }
        }
        return false;
    }

    /** DFS (iterativa) na rede residual; preenche pi e devolve true se alcançou t. */
    private static boolean dfs(double[][] c, double[][] f, int[][] viz, int s, int t, int[] pi) {
        Arrays.fill(pi, -1);
        boolean[] vis = new boolean[pi.length];
        int[] proximo = new int[pi.length];
        ArrayDeque<Integer> pilha = new ArrayDeque<>();
        pilha.push(s);
        vis[s] = true;
        while (!pilha.isEmpty()) {
            int u = pilha.peek();
            if (u == t) return true;
            if (proximo[u] < viz[u].length) {
                int v = viz[u][proximo[u]++];
                if (!vis[v] && residual(c, f, u, v) > EPS) {
                    vis[v] = true;
                    pi[v] = u;
                    pilha.push(v);
                }
            } else {
                pilha.pop();
            }
        }
        return false;
    }

    private static String formatarCaminho(IGraph g, int[] pi, int s, int t) {
        List<Integer> c = Caminhos.caminho(pi, s, t);
        return Caminhos.formatar(g, c);
    }

    public static final class Resultado {
        public final int s, t;
        public final double fluxoMaximo;
        public final double[][] capacidade, fluxo;
        public final boolean[] ladoS;
        public final int caminhosAumentadores;
        public final List<String> log;
        public final Busca busca;

        Resultado(int s, int t, double fluxoMaximo, double[][] c, double[][] f, boolean[] ladoS,
                  int iter, List<String> log, Busca busca) {
            this.s = s;
            this.t = t;
            this.fluxoMaximo = fluxoMaximo;
            this.capacidade = c;
            this.fluxo = f;
            this.ladoS = ladoS;
            this.caminhosAumentadores = iter;
            this.log = log;
            this.busca = busca;
        }

        /** Capacidade do corte mínimo (S, T): deve ser igual ao fluxo máximo (teorema fluxo máx./corte mín.). */
        public double capacidadeCorte() {
            double cap = 0;
            for (int u = 0; u < ladoS.length; u++) {
                if (!ladoS[u]) continue;
                for (int v = 0; v < ladoS.length; v++) if (!ladoS[v]) cap += capacidade[u][v];
            }
            return cap;
        }

        public void imprimir(IGraph g, PrintStream out, int maxLinhas) {
            out.println("Origem s = " + Grafos.rotulo(g, s) + ", destino t = " + Grafos.rotulo(g, t)
                    + " | busca do caminho aumentador: " + (busca == Busca.LARGURA ? "largura (Edmonds-Karp)" : "profundidade"));
            out.println("Caminhos aumentadores encontrados: " + caminhosAumentadores);
            for (int i = 0; i < log.size() && i < maxLinhas; i++) out.println("  p" + (i + 1) + ": " + log.get(i));
            if (caminhosAumentadores > Math.min(log.size(), maxLinhas)) out.println("  ...");
            out.println("Fluxo nas arestas (f/c), apenas arestas com fluxo > 0:");
            int k = 0, n = ladoS.length;
            outer:
            for (int u = 0; u < n; u++) {
                for (int v = 0; v < n; v++) {
                    if (capacidade[u][v] > 0 && fluxo[u][v] > EPS) {
                        if (k++ == maxLinhas) { out.println("  ..."); break outer; }
                        out.println("  (" + Grafos.rotulo(g, u) + ", " + Grafos.rotulo(g, v) + "): "
                                + Edge.fmt(fluxo[u][v]) + "/" + Edge.fmt(capacidade[u][v]));
                    }
                }
            }
            StringBuilder sb = new StringBuilder();
            int q = 0;
            for (int v = 0; v < n; v++) if (ladoS[v]) { if (q++ < maxLinhas) sb.append(Grafos.rotulo(g, v)).append(' '); }
            out.println("Corte mínimo: S = { " + sb + (q > maxLinhas ? "... " : "") + "} (" + q + " vértices), capacidade c(S,T) = "
                    + Edge.fmt(capacidadeCorte()));
            out.println("FLUXO MÁXIMO |f| = " + Edge.fmt(fluxoMaximo));
        }
    }
}
