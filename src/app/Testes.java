package app;

import algoritmos.ArvoreGeradora;
import algoritmos.BellmanFord;
import algoritmos.BuscaEmLargura;
import algoritmos.BuscaEmProfundidade;
import algoritmos.CaminhosMinimos;
import algoritmos.Dijkstra;
import algoritmos.FloydWarshall;
import algoritmos.FordFulkerson;
import algoritmos.Kruskal;
import algoritmos.OrdenacaoTopologica;
import algoritmos.Prim;
import grafo.ArquivoGr;
import grafo.Edge;
import grafo.GraphType;
import grafo.Grafos;
import grafo.IGraph;
import grafo.Representacao;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/**
 * Testes automáticos de corretude: compara as saídas com os valores conhecidos das figuras do
 * CLRS/slides e verifica que LA e MA (e algoritmos diferentes para o mesmo problema) concordam
 * nos grafos dos arquivos .gr.
 */
public final class Testes {

    private static int ok, falhas;

    private Testes() {}

    /** @return número de falhas */
    public static int executar(Path dirDados) {
        ok = 0;
        falhas = 0;
        System.out.println("=== Testes automáticos ===");
        modelo();
        for (Representacao rep : Representacao.values()) exemplos(rep);
        try {
            arquivos(dirDados);
        } catch (IOException e) {
            falha("leitura dos arquivos .gr: " + e.getMessage());
        }
        System.out.println("=== " + ok + " verificações OK, " + falhas + " falha(s) ===");
        return falhas;
    }

    private static void verifica(boolean cond, String desc) {
        if (cond) {
            ok++;
            System.out.println("  [OK]    " + desc);
        } else {
            falha(desc);
        }
    }

    private static void falha(String desc) {
        falhas++;
        System.out.println("  [FALHA] " + desc);
    }

    private static boolean lancou(Runnable r, Class<? extends Throwable> tipo) {
        try {
            r.run();
            return false;
        } catch (Throwable t) {
            return tipo.isInstance(t);
        }
    }

    // ------------------------------------------------------------------ modelo

    private static void modelo() {
        System.out.println("-- Classes do modelo (IGraph / LA / MA)");
        for (Representacao rep : Representacao.values()) {
            verifica(lancou(() -> rep.criar(-1, GraphType.DIRECTED), IllegalArgumentException.class),
                    rep + ": construtor com numVertices < 0 lança IllegalArgumentException");
            IGraph g = rep.criar(3, GraphType.UNDIRECTED);
            verifica(lancou(() -> g.addEdge(0, 3), IndexOutOfBoundsException.class),
                    rep + ": vértice inválido lança IndexOutOfBoundsException");
            g.addEdge(0, 1, 5);
            g.addEdge(1, 2);
            verifica(g.getEdge(1, 0) != null && g.getEdge(1, 0).getWeight() == 5 && g.numEdges() == 2,
                    rep + ": não-dirigido -> (u,v) == (v,u); |E| conta cada aresta uma vez");
            verifica(g.getEdge(2, 1).getWeight() == Edge.DEFAULT_WEIGHT, rep + ": addEdge(u,v) usa peso padrão 1");
            g.addEdge(1, 0, 9);
            verifica(g.numEdges() == 2 && g.getEdge(0, 1).getWeight() == 9 && g.getEdge(1, 0).getWeight() == 9,
                    rep + ": reinserir aresta existente substitui o peso (grafo simples)");
            IGraph d = rep.criar(2, GraphType.DIRECTED);
            d.addEdge(0, 1, 3);
            verifica(d.getEdge(1, 0) == null && d.adj(1).isEmpty() && d.adj(0).size() == 1,
                    rep + ": dirigido -> (u,v) != (v,u)");
        }
    }

    // ---------------------------------------------------------------- exemplos

    private static void exemplos(Representacao rep) {
        System.out.println("-- Exemplos dos slides em " + rep.descricao());

        IGraph g = Exemplos.bfs(rep);
        BuscaEmLargura.Resultado b = BuscaEmLargura.executar(g, Grafos.indice(g, "s"));
        verifica(Arrays.equals(b.d, new int[]{1, 0, 2, 3, 2, 1, 2, 3}), "BFS: distâncias r..y = 1 0 2 3 2 1 2 3");

        g = Exemplos.dfs(rep);
        BuscaEmProfundidade.Resultado df = BuscaEmProfundidade.executar(g);
        verifica(Arrays.equals(df.d, new int[]{1, 2, 9, 4, 3, 10}) && Arrays.equals(df.f, new int[]{8, 7, 12, 5, 6, 11}),
                "DFS: d/f = u 1/8, v 2/7, w 9/12, x 4/5, y 3/6, z 10/11");
        verifica(Arrays.equals(df.contagem, new int[]{4, 2, 1, 1}), "DFS: arestas T=4 B=2 F=1 C=1");

        g = Exemplos.ordenacaoTopologica(rep);
        OrdenacaoTopologica.Resultado ot = OrdenacaoTopologica.executar(g);
        verifica(ot.aciclico && ordemValida(g, ot.ordem), "Ordenação topológica: toda aresta (u,v) tem u antes de v");
        verifica(!OrdenacaoTopologica.executar(Exemplos.dfs(rep)).aciclico, "Ordenação topológica: detecta ciclo");

        g = Exemplos.agm(rep);
        ArvoreGeradora k = Kruskal.executar(g);
        ArvoreGeradora p = Prim.executar(g, Grafos.indice(g, "a"));
        verifica(k.pesoTotal == 37 && k.arestas.size() == 8, "Kruskal: AGM com 8 arestas e peso 37");
        verifica(p.pesoTotal == 37 && p.arestas.size() == 8, "Prim: AGM com 8 arestas e peso 37");

        g = Exemplos.bellmanFord(rep);
        CaminhosMinimos bf = BellmanFord.executar(g, Grafos.indice(g, "s"));
        verifica(bf.semCicloNegativo && Arrays.equals(bf.d, new double[]{0, 2, 4, 7, -2}),
                "Bellman-Ford: VERDADE e d(s,t,x,y,z) = 0 2 4 7 -2");
        g = Exemplos.bellmanFordCicloNegativo(rep);
        verifica(!BellmanFord.executar(g, 0).semCicloNegativo, "Bellman-Ford: retorna FALSO com ciclo negativo");

        g = Exemplos.dijkstra(rep);
        CaminhosMinimos dj = Dijkstra.executar(g, Grafos.indice(g, "s"));
        verifica(Arrays.equals(dj.d, new double[]{0, 8, 9, 5, 7}), "Dijkstra: d(s,t,x,y,z) = 0 8 9 5 7");
        verifica(lancou(() -> Dijkstra.executar(Exemplos.bellmanFord(rep), 0), IllegalArgumentException.class),
                "Dijkstra: rejeita peso negativo");

        g = Exemplos.floydWarshall(rep);
        FloydWarshall.Resultado fw = FloydWarshall.executar(g);
        double[][] esperado = {
                {0, 1, -3, 2, -4}, {3, 0, -4, 1, -1}, {7, 4, 0, 5, 3}, {2, -1, -5, 0, -2}, {8, 5, 1, 6, 0}};
        verifica(Arrays.deepEquals(fw.d, esperado), "Floyd-Warshall: matriz D igual à do CLRS");
        verifica(fw.caminho(g, 0, 1).equals("1 -> 5 -> 4 -> 3 -> 2"), "Floyd-Warshall: IMPRIME-CAMINHO(1,2) = 1 5 4 3 2");

        g = Exemplos.fluxo(rep);
        int s = Grafos.indice(g, "s"), t = Grafos.indice(g, "t");
        FordFulkerson.Resultado ff = FordFulkerson.executar(g, s, t, FordFulkerson.Busca.LARGURA);
        FordFulkerson.Resultado ff2 = FordFulkerson.executar(g, s, t, FordFulkerson.Busca.PROFUNDIDADE);
        verifica(ff.fluxoMaximo == 23 && ff2.fluxoMaximo == 23, "Ford-Fulkerson: fluxo máximo = 23 (BFS e DFS)");
        verifica(ff.capacidadeCorte() == 23, "Ford-Fulkerson: capacidade do corte mínimo = fluxo máximo");
        IGraph anti = Exemplos.montar(rep, GraphType.DIRECTED, new String[]{"s", "a", "b", "t"},
                new Object[][]{{"s", "a", 10}, {"a", "b", 5}, {"b", "a", 7}, {"s", "b", 4}, {"a", "t", 6}, {"b", "t", 9}});
        verifica(FordFulkerson.executar(anti, 0, 3).fluxoMaximo == 14, "Ford-Fulkerson: rede com arestas antiparalelas (fluxo 14)");
    }

    private static boolean ordemValida(IGraph g, List<Integer> ordem) {
        int[] pos = new int[g.numVertices()];
        for (int i = 0; i < ordem.size(); i++) pos[ordem.get(i)] = i;
        for (Edge e : g.edges()) if (pos[e.getU().getId()] >= pos[e.getV().getId()]) return false;
        return ordem.size() == g.numVertices();
    }

    /** Todos os tempos 1..2|V| usados uma vez, d < f, e cada aresta de árvore aninhada no intervalo do pai. */
    private static boolean dfsValida(IGraph g, BuscaEmProfundidade.Resultado r) {
        int n = g.numVertices();
        boolean[] usado = new boolean[2 * n + 1];
        for (int v = 0; v < n; v++) {
            if (r.d[v] < 1 || r.f[v] > 2 * n || r.d[v] >= r.f[v] || usado[r.d[v]] || usado[r.f[v]]) return false;
            usado[r.d[v]] = usado[r.f[v]] = true;
            int p = r.pi[v];
            if (p >= 0 && !(r.d[p] < r.d[v] && r.f[v] < r.f[p])) return false;
            if (p >= 0 && g.getEdge(p, v) == null) return false;
        }
        // nenhuma aresta (u,v) termina com v BRANCO: para toda aresta, v foi descoberto antes de u terminar
        for (Edge e : g.edges()) if (r.d[e.getV().getId()] > r.f[e.getU().getId()]) return false;
        return true;
    }

    // ---------------------------------------------------------------- arquivos

    private static void arquivos(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) {
            System.out.println("-- Pasta " + dir + " não encontrada: testes com arquivos .gr ignorados");
            return;
        }
        String[] nomes = {"sample100-1980.gr", "sample100-9900.gr", "sample200-7960.gr"};
        for (String nome : nomes) {
            Path arq = dir.resolve(nome);
            if (!Files.exists(arq)) continue;
            System.out.println("-- Arquivo " + nome);
            ArquivoGr gr = ArquivoGr.ler(arq);
            verifica(gr.arestasLidas() == gr.arestasDeclaradas(), "leitura: " + gr.arestasLidas() + " linhas 'a' = |E| declarado");
            IGraph la = gr.construir(Representacao.LA), ma = gr.construir(Representacao.MA);
            verifica(la.numEdges() == gr.arestasEfetivas() && ma.numEdges() == gr.arestasEfetivas(),
                    "LA e MA com o mesmo |E| efetivo = " + gr.arestasEfetivas() + " (" + gr.arestasParalelasDescartadas() + " paralelas fundidas)");

            CaminhosMinimos bfLa = BellmanFord.executar(la, 0), bfMa = BellmanFord.executar(ma, 0);
            CaminhosMinimos djLa = Dijkstra.executar(la, 0), djMa = Dijkstra.executar(ma, 0);
            verifica(Arrays.equals(bfLa.d, bfMa.d) && Arrays.equals(djLa.d, djMa.d) && Arrays.equals(bfLa.d, djLa.d),
                    "Bellman-Ford x Dijkstra, LA x MA: distâncias idênticas");
            verifica(Arrays.equals(BellmanFord.executar(la, 0, true).d, bfLa.d), "Bellman-Ford com parada antecipada: mesmo resultado");
            FloydWarshall.Resultado fw = FloydWarshall.executar(ma);
            verifica(Arrays.equals(fw.d[0], djLa.d), "Floyd-Warshall (linha da origem) = Dijkstra");
            verifica(Arrays.equals(BuscaEmLargura.executar(la, 0).d, BuscaEmLargura.executar(ma, 0).d), "BFS: LA = MA");
            // A ordem dos vizinhos difere (LA: ordem do arquivo; MA: ordem dos índices), então os carimbos
            // d/f podem diferir; verifica-se a validade da DFS (estrutura de parênteses) em ambas.
            verifica(dfsValida(la, BuscaEmProfundidade.executar(la)) && dfsValida(ma, BuscaEmProfundidade.executar(ma)),
                    "DFS: carimbos d/f válidos (estrutura de parênteses) em LA e MA");

            FordFulkerson.Resultado f1 = FordFulkerson.executar(ma, 0, ma.numVertices() - 1, FordFulkerson.Busca.LARGURA);
            FordFulkerson.Resultado f2 = FordFulkerson.executar(la, 0, la.numVertices() - 1, FordFulkerson.Busca.PROFUNDIDADE);
            verifica(f1.fluxoMaximo == f2.fluxoMaximo && f1.fluxoMaximo == f1.capacidadeCorte(),
                    "Ford-Fulkerson: BFS = DFS = corte mínimo = " + Edge.fmt(f1.fluxoMaximo));

            ArquivoGr und = ArquivoGr.ler(arq, GraphType.UNDIRECTED);
            IGraph ula = und.construir(Representacao.LA), uma = und.construir(Representacao.MA);
            ArvoreGeradora k = Kruskal.executar(ula), p = Prim.executar(uma, 0);
            verifica(k.pesoTotal == p.pesoTotal && k.ehArvore() && p.ehArvore(),
                    "AGM (não-dirigido): Kruskal(LA) = Prim(MA) = " + Edge.fmt(k.pesoTotal));
        }
    }
}
