package algoritmos;

import grafo.GraphType;
import grafo.Grafos;
import grafo.IGraph;

import java.io.PrintStream;
import java.util.List;

/**
 * ORDENAÇÃO-TOPOLÓGICA(G) (CLRS / slides):
 * 1. chamar DFS(G) para calcular o tempo de término v.f de cada vértice;
 * 2. à medida que cada vértice termina, inseri-lo à frente de uma lista encadeada;
 * 3. retornar a lista.
 * Só é definida para grafos dirigidos acíclicos (GAD). Tempo: Theta(V + E) com LA.
 */
public final class OrdenacaoTopologica {

    private OrdenacaoTopologica() {}

    public static Resultado executar(IGraph g) {
        if (g.type() != GraphType.DIRECTED) {
            throw new IllegalArgumentException("Ordenação topológica exige grafo DIRIGIDO acíclico (GAD)");
        }
        BuscaEmProfundidade.Resultado dfs = BuscaEmProfundidade.executar(g);
        // Aresta de retorno em dígrafo <=> existe ciclo => não há ordenação topológica.
        return new Resultado(dfs.listaTermino, !dfs.temArestaDeRetorno(), dfs);
    }

    public static final class Resultado {
        public final List<Integer> ordem;
        public final boolean aciclico;
        public final BuscaEmProfundidade.Resultado dfs;

        Resultado(List<Integer> ordem, boolean aciclico, BuscaEmProfundidade.Resultado dfs) {
            this.ordem = ordem;
            this.aciclico = aciclico;
            this.dfs = dfs;
        }

        public void imprimir(IGraph g, PrintStream out, int maxLinhas) {
            if (!aciclico) {
                out.println("O grafo possui CICLO (a DFS encontrou aresta de retorno): não existe ordenação topológica.");
                return;
            }
            StringBuilder sb = new StringBuilder();
            int k = 0;
            for (int v : ordem) {
                if (k++ == maxLinhas) { sb.append(" ..."); break; }
                sb.append(Grafos.rotulo(g, v)).append("(f=").append(dfs.f[v]).append(")  ");
            }
            out.println("Ordem topológica (decrescente de f): " + sb.toString().trim());
        }
    }
}
