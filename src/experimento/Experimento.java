package experimento;

import algoritmos.BellmanFord;
import algoritmos.CaminhosMinimos;
import algoritmos.Dijkstra;
import grafo.ArquivoGr;
import grafo.GraphType;
import grafo.IGraph;
import grafo.Representacao;

import java.io.IOException;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.BiFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Experimento do TP2: tempo de execução de Bellman-Ford e Dijkstra (caminhos mínimos de origem única)
 * com o grafo representado por Lista de Adjacência (LA, fator A1) e Matriz de Adjacência (MA, fator A2),
 * para os 15 grafos (|V| x densidade) do GTgraph-random.
 *
 * Procedimento por arquivo:
 *  1. lê o .gr e constrói o grafo nas duas representações (mede a memória ocupada por cada uma);
 *  2. confere que LA e MA (e BF e Dijkstra) produzem as mesmas distâncias;
 *  3. executa 'aquecimento' rodadas descartadas (JIT da JVM);
 *  4. executa 'execucoes' rodadas medidas (>= 10). Em cada rodada as combinações
 *     algoritmo x representação são executadas em ordem aleatória (semente fixa), para não
 *     favorecer sistematicamente nenhuma delas;
 *  5. grava uma linha por execução em tempos.csv.
 *
 * Saídas (pasta --saida): tempos.csv, memoria.csv, grafos.csv, ambiente.txt.
 */
public final class Experimento {

    public enum Alg {
        BF("Bellman-Ford", BellmanFord::executar),
        DIJKSTRA("Dijkstra", Dijkstra::executar);

        final String nome;
        final BiFunction<IGraph, Integer, CaminhosMinimos> f;

        Alg(String nome, BiFunction<IGraph, Integer, CaminhosMinimos> f) {
            this.nome = nome;
            this.f = f;
        }

        static Alg parse(String s) {
            String t = s.trim().toUpperCase();
            if (t.startsWith("B")) return BF;
            if (t.startsWith("D")) return DIJKSTRA;
            throw new IllegalArgumentException("Algoritmo do experimento inválido: " + s + " (use BF ou DIJKSTRA)");
        }
    }

    private static volatile double sumidouro;

    public static void main(String[] args) throws IOException {
        Path dir = Paths.get("dados");
        Path saida = Paths.get("resultados");
        int execucoes = 10, aquecimento = 3, origem = 1;
        long semente = 2026;
        List<Alg> algs = new ArrayList<>(Arrays.asList(Alg.values()));
        String filtro = null;

        for (int i = 0; i < args.length; i++) {
            String a = args[i];
            switch (a) {
                case "--dir": dir = Paths.get(args[++i]); break;
                case "--saida": saida = Paths.get(args[++i]); break;
                case "--execucoes": execucoes = Integer.parseInt(args[++i]); break;
                case "--aquecimento": aquecimento = Integer.parseInt(args[++i]); break;
                case "--origem": origem = Integer.parseInt(args[++i]); break;
                case "--semente": semente = Long.parseLong(args[++i]); break;
                case "--filtro": filtro = args[++i]; break;
                case "--algoritmos":
                    algs.clear();
                    for (String x : args[++i].split(",")) algs.add(Alg.parse(x));
                    break;
                default:
                    System.out.println("Parâmetro desconhecido: " + a);
                    System.out.println("Uso: experimento [--dir dados] [--saida resultados] [--execucoes 10] [--aquecimento 3]"
                            + " [--origem 1] [--semente 2026] [--algoritmos BF,DIJKSTRA] [--filtro sample100]");
                    return;
            }
        }
        if (execucoes < 10) System.out.println("AVISO: o enunciado pede pelo menos 10 execuções por configuração.");
        executar(dir, saida, execucoes, aquecimento, origem - 1, semente, algs, filtro, System.out);
    }

    public static void executar(Path dir, Path saida, int execucoes, int aquecimento, int origem, long semente,
                                List<Alg> algs, String filtro, PrintStream log) throws IOException {
        List<Path> arquivos;
        try (Stream<Path> st = Files.list(dir)) {
            arquivos = st.filter(p -> p.toString().endsWith(".gr"))
                    .filter(p -> filtro == null || p.getFileName().toString().contains(filtro))
                    .sorted(Comparator.comparingLong((Path p) -> numero(p, 0)).thenComparingLong(p -> numero(p, 1)))
                    .collect(Collectors.toList());
        }
        if (arquivos.isEmpty()) throw new IOException("Nenhum arquivo .gr em " + dir.toAbsolutePath());
        Files.createDirectories(saida);
        escreverAmbiente(saida.resolve("ambiente.txt"), execucoes, aquecimento, origem, semente, algs);

        Random rnd = new Random(semente);
        aquecimentoGlobal(arquivos, algs, origem, log);
        long inicio = System.nanoTime();
        try (PrintWriter tempos = writer(saida.resolve("tempos.csv"));
             PrintWriter memoria = writer(saida.resolve("memoria.csv"));
             PrintWriter grafos = writer(saida.resolve("grafos.csv"))) {
            tempos.println("algoritmo,representacao,arquivo,V,E_nominal,E_efetivo,densidade_nominal,densidade_efetiva,execucao,ordem_na_rodada,tempo_ns,tempo_ms");
            memoria.println("arquivo,V,E_efetivo,densidade_nominal,representacao,memoria_bytes,memoria_MB");
            grafos.println("arquivo,V,E_nominal,linhas_a,E_efetivo,paralelas_fundidas,autolacos,densidade_nominal,densidade_efetiva");

            for (int ia = 0; ia < arquivos.size(); ia++) {
                Path arq = arquivos.get(ia);
                ArquivoGr gr = ArquivoGr.ler(arq, GraphType.DIRECTED);
                log.printf(Locale.ROOT, "%n[%d/%d] %s%n", ia + 1, arquivos.size(), gr.resumo());
                grafos.printf(Locale.ROOT, "%s,%d,%d,%d,%d,%d,%d,%.4f,%.6f%n", gr.nome(), gr.numVertices(), gr.arestasDeclaradas(),
                        gr.arestasLidas(), gr.arestasEfetivas(), gr.arestasParalelasDescartadas(), gr.autolacos(),
                        gr.densidadeNominal(), gr.densidadeEfetiva());

                // 1. construção + memória
                Map<Representacao, IGraph> g = new EnumMap<>(Representacao.class);
                for (Representacao rep : Representacao.values()) {
                    long antes = memoriaUsada();
                    IGraph x = gr.construir(rep);
                    long depois = memoriaUsada();
                    g.put(rep, x);
                    long bytes = Math.max(0, depois - antes);
                    memoria.printf(Locale.ROOT, "%s,%d,%d,%.4f,%s,%d,%.4f%n", gr.nome(), gr.numVertices(), gr.arestasEfetivas(),
                            gr.densidadeNominal(), rep, bytes, bytes / 1048576.0);
                    log.printf(Locale.ROOT, "  memória do grafo em %s: %.3f MB%n", rep, bytes / 1048576.0);
                }

                // 2. conferência de corretude: todas as combinações devem dar as mesmas distâncias
                double[] ref = null;
                for (Alg a : Alg.values()) {
                    for (Representacao rep : Representacao.values()) {
                        double[] d = a.f.apply(g.get(rep), origem).d;
                        if (ref == null) ref = d;
                        else if (!Arrays.equals(ref, d)) {
                            throw new IllegalStateException("Resultados divergentes em " + gr.nome() + " (" + a + "/" + rep + ")");
                        }
                    }
                }
                log.println("  conferência: BF e Dijkstra, em LA e MA, produziram distâncias idênticas.");

                // 3-4. aquecimento + execuções medidas
                List<Object[]> combos = new ArrayList<>();
                for (Alg a : algs) for (Representacao rep : Representacao.values()) combos.add(new Object[]{a, rep});
                for (int w = 0; w < aquecimento; w++) {
                    for (Object[] c : combos) sumidouro += ((Alg) c[0]).f.apply(g.get((Representacao) c[1]), origem).checksum();
                }
                for (int r = 1; r <= execucoes; r++) {
                    List<Object[]> ordem = new ArrayList<>(combos);
                    Collections.shuffle(ordem, rnd);
                    for (int k = 0; k < ordem.size(); k++) {
                        Alg a = (Alg) ordem.get(k)[0];
                        Representacao rep = (Representacao) ordem.get(k)[1];
                        IGraph x = g.get(rep);
                        long t0 = System.nanoTime();
                        CaminhosMinimos res = a.f.apply(x, origem);
                        long dt = System.nanoTime() - t0;
                        sumidouro += res.d[res.d.length - 1];
                        tempos.printf(Locale.ROOT, "%s,%s,%s,%d,%d,%d,%.4f,%.6f,%d,%d,%d,%.6f%n", a.nome, rep, gr.nome(),
                                gr.numVertices(), gr.arestasDeclaradas(), gr.arestasEfetivas(), gr.densidadeNominal(),
                                gr.densidadeEfetiva(), r, k + 1, dt, dt / 1e6);
                    }
                }
                tempos.flush();
                memoria.flush();
                grafos.flush();
                log.printf(Locale.ROOT, "  %d execuções x %d combinações concluídas (tempo total decorrido: %.1f s)%n",
                        execucoes, combos.size(), (System.nanoTime() - inicio) / 1e9);
            }
        }
        log.println("\nExperimento concluído. Resultados em " + saida.toAbsolutePath());
        log.println("Para gerar boxplots e testes de hipótese: python analise/analisar_resultados.py " + saida);
    }

    /**
     * Aquecimento da JVM antes de qualquer medição: executa todas as combinações sobre o menor arquivo
     * durante ~3 s, para que o compilador JIT já tenha otimizado o código quando o 1º arquivo for medido
     * (sem isso, as primeiras configurações medidas ficam artificialmente lentas).
     */
    private static void aquecimentoGlobal(List<Path> arquivos, List<Alg> algs, int origem, PrintStream log) throws IOException {
        log.println("Aquecimento global da JVM (JIT) com " + arquivos.get(0).getFileName() + " ...");
        ArquivoGr gr = ArquivoGr.ler(arquivos.get(0), GraphType.DIRECTED);
        Map<Representacao, IGraph> g = new EnumMap<>(Representacao.class);
        for (Representacao rep : Representacao.values()) g.put(rep, gr.construir(rep));
        long fim = System.nanoTime() + 3_000_000_000L;
        while (System.nanoTime() < fim) {
            for (Alg a : algs) for (Representacao rep : Representacao.values()) sumidouro += a.f.apply(g.get(rep), origem).checksum();
        }
    }

    /** Execução rápida de comparação LA x MA em um único arquivo (opção 12 do menu). */
    public static void compararArquivo(Path arq, int execucoes, PrintStream out) throws IOException {
        ArquivoGr gr = ArquivoGr.ler(arq, GraphType.DIRECTED);
        out.println(gr.resumo());
        Map<Representacao, IGraph> g = new EnumMap<>(Representacao.class);
        for (Representacao rep : Representacao.values()) g.put(rep, gr.construir(rep));
        out.printf("%-14s %-4s %12s %12s %12s %12s%n", "algoritmo", "rep", "média (ms)", "desvio (ms)", "mín (ms)", "máx (ms)");
        for (Alg a : Alg.values()) {
            for (Representacao rep : Representacao.values()) {
                for (int w = 0; w < 3; w++) sumidouro += a.f.apply(g.get(rep), 0).checksum();
                double[] t = new double[execucoes];
                for (int i = 0; i < execucoes; i++) {
                    long t0 = System.nanoTime();
                    CaminhosMinimos r = a.f.apply(g.get(rep), 0);
                    t[i] = (System.nanoTime() - t0) / 1e6;
                    sumidouro += r.checksum();
                }
                double m = Arrays.stream(t).average().orElse(0);
                double sd = Math.sqrt(Arrays.stream(t).map(x -> (x - m) * (x - m)).sum() / Math.max(1, execucoes - 1));
                out.printf(Locale.ROOT, "%-14s %-4s %12.3f %12.3f %12.3f %12.3f%n", a.nome, rep, m, sd,
                        Arrays.stream(t).min().orElse(0), Arrays.stream(t).max().orElse(0));
            }
        }
    }

    /** Memória de heap em uso após coleta de lixo (estimativa da ocupação de memória). */
    static long memoriaUsada() {
        Runtime rt = Runtime.getRuntime();
        long usado = Long.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            System.gc();
            try {
                Thread.sleep(30);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            usado = Math.min(usado, rt.totalMemory() - rt.freeMemory());
        }
        return usado;
    }

    static long numero(Path p, int i) {
        String[] t = p.getFileName().toString().replaceAll("[^0-9]+", " ").trim().split(" ");
        try {
            return i < t.length ? Long.parseLong(t[i]) : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static PrintWriter writer(Path p) throws IOException {
        return new PrintWriter(Files.newBufferedWriter(p, StandardCharsets.UTF_8));
    }

    private static void escreverAmbiente(Path p, int execucoes, int aquecimento, int origem, long semente, List<Alg> algs)
            throws IOException {
        try (PrintWriter w = writer(p)) {
            w.println("data: " + LocalDateTime.now());
            w.println("java: " + System.getProperty("java.version") + " (" + System.getProperty("java.vm.name") + ")");
            w.println("so: " + System.getProperty("os.name") + " " + System.getProperty("os.version") + " " + System.getProperty("os.arch"));
            w.println("processadores: " + Runtime.getRuntime().availableProcessors());
            w.println("heap maximo (MB): " + Runtime.getRuntime().maxMemory() / 1048576);
            w.println("argumentos JVM: " + ManagementFactory.getRuntimeMXBean().getInputArguments());
            w.println("execucoes medidas por combinacao: " + execucoes);
            w.println("execucoes de aquecimento descartadas: " + aquecimento);
            w.println("vertice de origem (numeracao do arquivo): " + (origem + 1));
            w.println("algoritmos: " + algs);
            w.println("semente da ordem aleatoria: " + semente);
            w.println("arestas paralelas dos .gr fundidas mantendo o menor peso (LA e MA representam o mesmo grafo)");
        }
    }
}
