package algoritmos;

import grafo.Edge;
import grafo.Grafos;
import grafo.IGraph;

import java.io.PrintStream;

/**
 * FLOYD-WARSHALL-COM-PREDECESSOR(W) (slides). Caminhos mínimos entre todos os pares.
 * Representação de aula: MATRIZ de adjacência (W). Grafo dirigido ponderado; admite pesos
 * negativos, desde que não haja ciclo negativo (detectado por D[i][i] < 0).
 * Tempo: Theta(V^3). Memória: Theta(V^2).
 */
public final class FloydWarshall {

    private FloydWarshall() {}

    public static final int NIL = -1;

    /** Monta a matriz W a partir do grafo: W[i][i] = 0, W[i][j] = w(i,j) ou INF. */
    public static double[][] matrizDePesos(IGraph g) {
        int n = g.numVertices();
        double[][] w = new double[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) w[i][j] = (i == j) ? 0.0 : Double.POSITIVE_INFINITY;
        }
        for (int u = 0; u < n; u++) {
            for (Edge e : g.adj(u)) {
                int v = e.getV().getId();
                w[u][v] = Math.min(w[u][v], e.getWeight());   // autolaço negativo também é registrado
            }
        }
        return w;
    }

    public static Resultado executar(IGraph g) {
        return executar(matrizDePesos(g));
    }

    public static Resultado executar(double[][] w) {
        int n = w.length;                                    // 1
        double[][] d = new double[n][n];                     // 2
        int[][] pi = new int[n][n];                          // 3
        for (int i = 0; i < n; i++) {                        // 4
            for (int j = 0; j < n; j++) {                    // 5
                d[i][j] = w[i][j];                           // 6
                if (i == j || w[i][j] == Double.POSITIVE_INFINITY) {
                    pi[i][j] = NIL;                          // 7-8
                } else {
                    pi[i][j] = i;                            // 9-10
                }
            }
        }
        for (int k = 0; k < n; k++) {                        // 11
            double[] dk = d[k];
            int[] pik = pi[k];
            for (int i = 0; i < n; i++) {                    // 12
                double dik = d[i][k];
                if (dik == Double.POSITIVE_INFINITY) continue; // D[i,k]+D[k,j] = INF não melhora nada
                double[] di = d[i];
                int[] pii = pi[i];
                for (int j = 0; j < n; j++) {                // 13
                    if (dik + dk[j] < di[j]) {               // 14
                        di[j] = dik + dk[j];                 // 15
                        pii[j] = pik[j];                     // 16
                    }
                }
            }
        }
        return new Resultado(d, pi);                         // 17
    }

    public static final class Resultado {
        public final double[][] d;
        public final int[][] pi;

        Resultado(double[][] d, int[][] pi) {
            this.d = d;
            this.pi = pi;
        }

        public boolean temCicloNegativo() {
            for (int i = 0; i < d.length; i++) if (d[i][i] < 0) return true;
            return false;
        }

        /** IMPRIME-CAMINHO(pi, i, j) dos slides. */
        public String caminho(IGraph g, int i, int j) {
            if (i == j) return Grafos.rotulo(g, i);
            if (pi[i][j] == NIL) return "não existe caminho de " + Grafos.rotulo(g, i) + " para " + Grafos.rotulo(g, j);
            StringBuilder sb = new StringBuilder();
            imprimeCaminho(g, i, j, sb, 0);
            return sb.toString();
        }

        private void imprimeCaminho(IGraph g, int i, int j, StringBuilder sb, int prof) {
            if (prof > d.length) { sb.append("..."); return; }       // proteção (ciclo negativo)
            if (i == j) {
                sb.append(Grafos.rotulo(g, i));
            } else {
                imprimeCaminho(g, i, pi[i][j], sb, prof + 1);
                sb.append(" -> ").append(Grafos.rotulo(g, j));
            }
        }

        public double checksum() {
            double s = 0;
            for (double[] l : d) for (double x : l) if (!Double.isInfinite(x)) s += x;
            return s;
        }

        public void imprimir(IGraph g, PrintStream out, int maxLinhas) {
            int n = d.length;
            if (temCicloNegativo()) out.println("ATENÇÃO: há ciclo de peso negativo (D[i][i] < 0); resultados não são bem definidos.");
            if (n <= 15) {
                out.println("Matriz D (custos mínimos entre todos os pares):");
                imprimirMatriz(g, out, true);
                out.println("Matriz PI (predecessores; NIL = sem predecessor):");
                imprimirMatriz(g, out, false);
                out.println("Caminhos mínimos a partir de " + Grafos.rotulo(g, 0) + ":");
                for (int j = 0; j < n; j++) {
                    out.println("  " + Grafos.rotulo(g, 0) + " -> " + Grafos.rotulo(g, j) + " (custo " + Edge.fmt(d[0][j]) + "): " + caminho(g, 0, j));
                }
            } else {
                out.println("Grafo grande: mostrando apenas alguns pares (origem " + Grafos.rotulo(g, 0) + ").");
                for (int j = 0; j < Math.min(n, maxLinhas); j++) {
                    out.println("  D[" + Grafos.rotulo(g, 0) + "][" + Grafos.rotulo(g, j) + "] = " + Edge.fmt(d[0][j])
                            + " : " + caminho(g, 0, j));
                }
                out.println("  ... soma de todas as distâncias finitas = " + Edge.fmt(checksum()));
            }
        }

        private void imprimirMatriz(IGraph g, PrintStream out, boolean custos) {
            int n = d.length;
            String f = "%6s";
            StringBuilder sb = new StringBuilder(String.format(f, ""));
            for (int j = 0; j < n; j++) sb.append(String.format(f, Grafos.rotulo(g, j)));
            out.println(sb);
            for (int i = 0; i < n; i++) {
                sb = new StringBuilder(String.format(f, Grafos.rotulo(g, i)));
                for (int j = 0; j < n; j++) {
                    sb.append(String.format(f, custos ? Edge.fmt(d[i][j]) : Grafos.rotulo(g, pi[i][j])));
                }
                out.println(sb);
            }
        }
    }
}
