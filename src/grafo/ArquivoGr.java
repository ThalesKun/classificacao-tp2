package grafo;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Leitor dos arquivos .gr (formato DIMACS gerado pelo GTgraph-random):
 * <pre>
 *   c comentário
 *   p sp &lt;numVertices&gt; &lt;numArestas&gt;
 *   a &lt;u&gt; &lt;v&gt; &lt;peso&gt;      (vértices numerados a partir de 1)
 * </pre>
 *
 * IMPORTANTE: o GTgraph-random sorteia arestas COM reposição, então os arquivos contêm
 * arestas paralelas repetidas (ex.: sample500-249500.gr tem 91.700 pares (u,v) repetidos).
 * A matriz de adjacência só comporta uma aresta por par (u, v). Para que LA e MA representem
 * exatamente o MESMO grafo (requisito para comparar as duas no experimento), as arestas
 * paralelas são fundidas mantendo a de MENOR peso (a única relevante para caminhos mínimos).
 * O número de arestas efetivo e a densidade efetiva ficam disponíveis para o relatório.
 */
public final class ArquivoGr {

    private final String nome;
    private final int numVertices;
    private final int arestasDeclaradas;   // valor da linha "p sp n m"
    private final int arestasLidas;        // linhas "a" encontradas
    private final int autolacos;
    private final int[] origem;            // arestas efetivas (0-indexadas), após fusão
    private final int[] destino;
    private final double[] peso;
    private final GraphType tipoFusao;     // tipo usado para fundir pares

    private ArquivoGr(String nome, int n, int declaradas, int lidas, int autolacos,
                      int[] o, int[] d, double[] w, GraphType tipoFusao) {
        this.nome = nome;
        this.numVertices = n;
        this.arestasDeclaradas = declaradas;
        this.arestasLidas = lidas;
        this.autolacos = autolacos;
        this.origem = o;
        this.destino = d;
        this.peso = w;
        this.tipoFusao = tipoFusao;
    }

    /** Lê o arquivo considerando grafo dirigido (caso padrão do trabalho). */
    public static ArquivoGr ler(Path arquivo) throws IOException {
        return ler(arquivo, GraphType.DIRECTED);
    }

    /**
     * Lê o arquivo. Se tipo = UNDIRECTED, (u,v) e (v,u) são considerados a mesma aresta
     * (útil para rodar Kruskal/Prim sobre os arquivos de teste).
     */
    public static ArquivoGr ler(Path arquivo, GraphType tipo) throws IOException {
        int n = -1, declaradas = -1, lidas = 0, autolacos = 0;
        Map<Long, Double> menorPeso = new LinkedHashMap<>();
        try (BufferedReader br = Files.newBufferedReader(arquivo, StandardCharsets.UTF_8)) {
            String linha;
            int nl = 0;
            while ((linha = br.readLine()) != null) {
                nl++;
                linha = linha.trim();
                if (linha.isEmpty() || linha.charAt(0) == 'c') continue;
                String[] t = linha.split("\\s+");
                if (t[0].equals("p")) {
                    n = Integer.parseInt(t[t.length - 2]);
                    declaradas = Integer.parseInt(t[t.length - 1]);
                } else if (t[0].equals("a")) {
                    if (n < 0) throw new IOException(arquivo + ":" + nl + ": linha 'a' antes da linha 'p'");
                    if (t.length < 3) throw new IOException(arquivo + ":" + nl + ": aresta mal formada: " + linha);
                    int u = Integer.parseInt(t[1]) - 1;
                    int v = Integer.parseInt(t[2]) - 1;
                    double w = t.length >= 4 ? Double.parseDouble(t[3]) : Edge.DEFAULT_WEIGHT;
                    if (u < 0 || u >= n || v < 0 || v >= n) {
                        throw new IOException(arquivo + ":" + nl + ": vértice fora do intervalo 1.." + n + ": " + linha);
                    }
                    lidas++;
                    if (u == v) autolacos++;
                    int a = u, b = v;
                    if (tipo == GraphType.UNDIRECTED && a > b) { int x = a; a = b; b = x; }
                    long chave = (long) a * n + b;
                    Double atual = menorPeso.get(chave);
                    if (atual == null || w < atual) menorPeso.put(chave, w);
                }
            }
        }
        if (n < 0) throw new IOException(arquivo + ": linha 'p sp n m' não encontrada");

        int m = menorPeso.size();
        int[] o = new int[m], d = new int[m];
        double[] w = new double[m];
        int i = 0;
        for (Map.Entry<Long, Double> e : menorPeso.entrySet()) {
            o[i] = (int) (e.getKey() / n);
            d[i] = (int) (e.getKey() % n);
            w[i] = e.getValue();
            i++;
        }
        return new ArquivoGr(arquivo.getFileName().toString(), n, declaradas, lidas, autolacos, o, d, w, tipo);
    }

    /** Constrói o grafo na representação pedida. Os rótulos dos vértices seguem a numeração do arquivo (1..n). */
    public IGraph construir(Representacao rep) {
        IGraph g = rep.criar(numVertices, tipoFusao);
        for (Vertex x : g.vertices()) x.setLabel(String.valueOf(x.getId() + 1));
        for (int i = 0; i < origem.length; i++) {
            g.addEdge(origem[i], destino[i], peso[i]);
        }
        return g;
    }

    public String nome() { return nome; }
    public int numVertices() { return numVertices; }
    public int arestasDeclaradas() { return arestasDeclaradas; }
    public int arestasLidas() { return arestasLidas; }
    public int arestasEfetivas() { return origem.length; }
    public int arestasParalelasDescartadas() { return arestasLidas - origem.length; }
    public int autolacos() { return autolacos; }
    public GraphType tipo() { return tipoFusao; }

    /** D = |E| / (|V|(|V|-1)) com o número de arestas declarado no arquivo. */
    public double densidadeNominal() {
        return Grafos.densidade(numVertices, arestasDeclaradas, GraphType.DIRECTED);
    }

    /** D com o número de arestas efetivamente distintas. */
    public double densidadeEfetiva() {
        return Grafos.densidade(numVertices, arestasEfetivas(), tipoFusao);
    }

    public String resumo() {
        return String.format(java.util.Locale.ROOT,
                "%s: |V|=%d, |E| declarado=%d (D=%.2f), linhas 'a'=%d, paralelas fundidas=%d, autolaços=%d, |E| efetivo=%d (D efetiva=%.4f)",
                nome, numVertices, arestasDeclaradas, densidadeNominal(), arestasLidas,
                arestasParalelasDescartadas(), autolacos, arestasEfetivas(), densidadeEfetiva());
    }
}
