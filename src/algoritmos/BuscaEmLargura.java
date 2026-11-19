package algoritmos;

import grafo.Edge;
import grafo.Grafos;
import grafo.IGraph;

import java.io.PrintStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Busca em Largura - BFS(G, s) (CLRS / slides). Representação de aula: lista de adjacência.
 * Funciona em grafos dirigidos e não dirigidos; os pesos são ignorados.
 * Tempo: O(V + E) com LA; O(V^2) com MA.
 */
public final class BuscaEmLargura {

    private BuscaEmLargura() {}

    public static final int INFINITO = Integer.MAX_VALUE;

    public static Resultado executar(IGraph g, int s) {
        int n = g.numVertices();
        Cor[] cor = new Cor[n];
        int[] d = new int[n];
        int[] pi = new int[n];
        List<Integer> ordem = new ArrayList<>();

        for (int u = 0; u < n; u++) {          // 1-4
            cor[u] = Cor.BRANCO;
            d[u] = INFINITO;
            pi[u] = -1;
        }
        cor[s] = Cor.CINZA;                    // 5
        d[s] = 0;                              // 6
        pi[s] = -1;                            // 7
        ArrayDeque<Integer> q = new ArrayDeque<>();  // 8
        q.addLast(s);                          // 9 ENQUEUE
        while (!q.isEmpty()) {                 // 10
            int u = q.pollFirst();             // 11 DEQUEUE
            ordem.add(u);
            for (Edge e : g.adj(u)) {          // 12
                int v = e.getV().getId();
                if (cor[v] == Cor.BRANCO) {    // 13
                    cor[v] = Cor.CINZA;        // 14
                    d[v] = d[u] + 1;           // 15
                    pi[v] = u;                 // 16
                    q.addLast(v);              // 17
                }
            }
            cor[u] = Cor.PRETO;                // 18
        }
        return new Resultado(s, cor, d, pi, ordem);
    }

    public static final class Resultado {
        public final int origem;
        public final Cor[] cor;
        public final int[] d;
        public final int[] pi;
        public final List<Integer> ordemVisita;

        Resultado(int origem, Cor[] cor, int[] d, int[] pi, List<Integer> ordemVisita) {
            this.origem = origem;
            this.cor = cor;
            this.d = d;
            this.pi = pi;
            this.ordemVisita = ordemVisita;
        }

        public void imprimir(IGraph g, PrintStream out, int maxLinhas) {
            out.println("Origem s = " + Grafos.rotulo(g, origem));
            StringBuilder sb = new StringBuilder("Ordem de descoberta/remoção da fila: ");
            for (int i = 0; i < ordemVisita.size() && i < maxLinhas; i++) sb.append(Grafos.rotulo(g, ordemVisita.get(i))).append(' ');
            if (ordemVisita.size() > maxLinhas) sb.append("...");
            out.println(sb);
            out.printf("%8s | %5s | %6s | %-6s | %s%n", "vértice", "d", "pi", "cor", "caminho mínimo (nº de arestas)");
            int lim = Math.min(maxLinhas, g.numVertices());
            for (int v = 0; v < lim; v++) {
                List<Integer> c = Caminhos.caminho(pi, origem, v);
                out.printf("%8s | %5s | %6s | %-6s | %s%n", Grafos.rotulo(g, v),
                        d[v] == INFINITO ? "INF" : String.valueOf(d[v]), Grafos.rotulo(g, pi[v]), cor[v],
                        Caminhos.formatar(g, c));
            }
            if (lim < g.numVertices()) out.println("... (" + (g.numVertices() - lim) + " vértices omitidos)");
            long alcancados = Arrays.stream(d).filter(x -> x != INFINITO).count();
            out.println("Vértices alcançados a partir de s: " + alcancados + " de " + g.numVertices());
            out.println("Arestas da árvore de busca em largura (pi[v], v): " + Caminhos.arestasArvore(g, pi, maxLinhas));
        }
    }
}
