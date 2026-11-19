package algoritmos;

import java.util.Arrays;

/**
 * Fila de prioridade mínima indexada (heap binário de mínimo) com as operações usadas
 * por Prim e Dijkstra nos slides: INSERE, EXTRAI-MIN e DIMINUI-CHAVE, todas O(lg n).
 * Os elementos são os índices dos vértices (0..n-1).
 */
public final class FilaPrioridadeMinima {

    private final int[] heap;     // heap[i] = vértice na posição i
    private final int[] pos;      // pos[v]  = posição de v no heap (-1 se não está na fila)
    private final double[] chave; // chave[v]
    private int tamanho;

    public FilaPrioridadeMinima(int capacidade) {
        heap = new int[capacidade];
        pos = new int[capacidade];
        chave = new double[capacidade];
        Arrays.fill(pos, -1);
    }

    public boolean vazia() {
        return tamanho == 0;
    }

    public boolean contem(int v) {
        return pos[v] >= 0;
    }

    public double chave(int v) {
        return chave[v];
    }

    /** INSERE(Q, v) com a chave informada. */
    public void insere(int v, double k) {
        if (contem(v)) throw new IllegalStateException("Vértice " + v + " já está na fila");
        chave[v] = k;
        heap[tamanho] = v;
        pos[v] = tamanho;
        tamanho++;
        sobe(tamanho - 1);
    }

    /** EXTRAI-MIN(Q). */
    public int extraiMin() {
        if (tamanho == 0) throw new IllegalStateException("Fila vazia");
        int min = heap[0];
        tamanho--;
        if (tamanho > 0) {
            heap[0] = heap[tamanho];
            pos[heap[0]] = 0;
            desce(0);
        }
        pos[min] = -1;
        return min;
    }

    /** DIMINUI-CHAVE(Q, v, k). */
    public void diminuiChave(int v, double k) {
        if (!contem(v)) throw new IllegalStateException("Vértice " + v + " não está na fila");
        if (k > chave[v]) throw new IllegalArgumentException("Nova chave maior que a atual");
        chave[v] = k;
        sobe(pos[v]);
    }

    private void sobe(int i) {
        while (i > 0) {
            int p = (i - 1) / 2;
            if (chave[heap[i]] >= chave[heap[p]]) break;
            troca(i, p);
            i = p;
        }
    }

    private void desce(int i) {
        while (true) {
            int e = 2 * i + 1, d = e + 1, m = i;
            if (e < tamanho && chave[heap[e]] < chave[heap[m]]) m = e;
            if (d < tamanho && chave[heap[d]] < chave[heap[m]]) m = d;
            if (m == i) return;
            troca(i, m);
            i = m;
        }
    }

    private void troca(int i, int j) {
        int a = heap[i], b = heap[j];
        heap[i] = b;
        heap[j] = a;
        pos[b] = i;
        pos[a] = j;
    }
}
