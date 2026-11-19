package algoritmos;

import grafo.Grafos;
import grafo.IGraph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Funções auxiliares para reconstruir/imprimir caminhos a partir do vetor de predecessores pi. */
final class Caminhos {

    private Caminhos() {}

    /** Caminho s ~> v seguindo pi (null se v não é alcançável a partir de s). */
    static List<Integer> caminho(int[] pi, int s, int v) {
        List<Integer> c = new ArrayList<>();
        int x = v, passos = 0;
        while (x != -1 && x != s) {
            c.add(x);
            x = pi[x];
            if (++passos > pi.length) return null;   // proteção contra ciclo (ex.: ciclo negativo)
        }
        if (x != s) return null;
        c.add(s);
        Collections.reverse(c);
        return c;
    }

    static String formatar(IGraph g, List<Integer> c) {
        if (c == null) return "(sem caminho)";
        StringBuilder sb = new StringBuilder();
        int lim = 20;
        for (int i = 0; i < c.size(); i++) {
            if (i == lim && c.size() > lim + 1) {
                sb.append(" -> ... -> ").append(Grafos.rotulo(g, c.get(c.size() - 1)));
                break;
            }
            if (i > 0) sb.append(" -> ");
            sb.append(Grafos.rotulo(g, c.get(i)));
        }
        return sb.toString();
    }

    static String arestasArvore(IGraph g, int[] pi, int max) {
        StringBuilder sb = new StringBuilder();
        int k = 0;
        for (int v = 0; v < pi.length; v++) {
            if (pi[v] >= 0) {
                if (k == max) { sb.append(" ..."); break; }
                sb.append('(').append(Grafos.rotulo(g, pi[v])).append(',').append(Grafos.rotulo(g, v)).append(") ");
                k++;
            }
        }
        return k == 0 ? "(nenhuma)" : sb.toString().trim();
    }
}
