package algoritmos;

import grafo.Edge;
import grafo.Grafos;
import grafo.IGraph;

import java.io.PrintStream;
import java.util.Arrays;

/**
 * Resultado dos algoritmos de caminhos mínimos de origem única (Bellman-Ford e Dijkstra):
 * estimativas v.d e predecessores v.pi. Também contém INICIALIZA-ORIGEM-ÚNICA e RELAXA.
 */
public final class CaminhosMinimos {

    public final String algoritmo;
    public final int origem;
    public final double[] d;
    public final int[] pi;
    /** Bellman-Ford: FALSO se existe ciclo de peso negativo alcançável a partir de s. */
    public final boolean semCicloNegativo;

    CaminhosMinimos(String algoritmo, int origem, double[] d, int[] pi, boolean semCicloNegativo) {
        this.algoritmo = algoritmo;
        this.origem = origem;
        this.d = d;
        this.pi = pi;
        this.semCicloNegativo = semCicloNegativo;
    }

    /** INICIALIZA-ORIGEM-ÚNICA(G, s): v.d = INF, v.pi = NIL; s.d = 0. */
    static void inicializaOrigemUnica(double[] d, int[] pi, int s) {
        Arrays.fill(d, Double.POSITIVE_INFINITY);
        Arrays.fill(pi, -1);
        d[s] = 0;
    }

    /** RELAXA(u, v, w). Devolve true se v.d diminuiu. */
    static boolean relaxa(double[] d, int[] pi, int u, int v, double w) {
        if (d[v] > d[u] + w) {
            d[v] = d[u] + w;
            pi[v] = u;
            return true;
        }
        return false;
    }

    /** Soma das distâncias finitas: usada para conferir que LA e MA produzem o mesmo resultado. */
    public double checksum() {
        double s = 0;
        for (double x : d) if (!Double.isInfinite(x)) s += x;
        return s;
    }

    public void imprimir(IGraph g, PrintStream out, int maxLinhas) {
        out.println("Origem s = " + Grafos.rotulo(g, origem));
        if (!semCicloNegativo) {
            out.println("BELLMAN-FORD retornou FALSO: existe ciclo de peso negativo alcançável a partir de s.");
            out.println("Os pesos de caminhos mínimos não são bem definidos (valores abaixo são apenas as estimativas finais).");
        } else if (algoritmo.startsWith("Bellman")) {
            out.println("BELLMAN-FORD retornou VERDADE (nenhum ciclo negativo alcançável a partir de s).");
        }
        out.printf("%8s | %8s | %6s | %s%n", "vértice", "d", "pi", "caminho mínimo s ~> v");
        int lim = Math.min(maxLinhas, g.numVertices());
        for (int v = 0; v < lim; v++) {
            String c = semCicloNegativo ? Caminhos.formatar(g, Caminhos.caminho(pi, origem, v)) : "-";
            out.printf("%8s | %8s | %6s | %s%n", Grafos.rotulo(g, v), Edge.fmt(d[v]), Grafos.rotulo(g, pi[v]), c);
        }
        if (lim < g.numVertices()) out.println("... (" + (g.numVertices() - lim) + " vértices omitidos)");
        long alc = Arrays.stream(d).filter(x -> !Double.isInfinite(x)).count();
        out.println("Vértices alcançáveis a partir de s: " + alc + " de " + g.numVertices()
                + " | soma das distâncias = " + Edge.fmt(checksum()));
    }
}
