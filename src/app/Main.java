package app;

import experimento.Experimento;
import grafo.ArquivoGr;
import grafo.GraphType;
import grafo.Grafos;
import grafo.IGraph;
import grafo.Representacao;

import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Programa principal do TP2 (Grafos - ACD - Engenharia de Computação - UNIPAMPA Bagé).
 *
 * Uso:
 *   java -cp out app.Main                         -> menu interativo
 *   java -cp out app.Main exemplos                -> executa todos os exemplos dos slides
 *   java -cp out app.Main testes                  -> testes automáticos de corretude
 *   java -cp out app.Main executar ALG arq.gr [LA|MA] [origem] [destino]
 *   java -cp out app.Main experimento [--dir dados] [--execucoes 10] [--aquecimento 3]
 *                                     [--saida resultados] [--algoritmos BF,DIJKSTRA] [--origem 1]
 */
public final class Main {

    private static final PrintStream out = System.out;
    private static Scanner in;
    /** null = representação usada em aula; LA ou MA = forçada pelo usuário. */
    private static Representacao repExemplos = null;
    private static Path dirDados = Paths.get("dados");

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.ROOT);
        // A DFS é recursiva (como nos slides): roda numa thread com pilha grande.
        Thread t = new Thread(null, () -> {
            try {
                int status = rodar(args);
                if (status != 0) System.exit(status);
            } catch (Exception e) {
                e.printStackTrace();
                System.exit(1);
            }
        }, "tp2", 512L * 1024 * 1024);
        t.start();
        t.join();
    }

    private static int rodar(String[] args) throws Exception {
        if (args.length == 0) {
            menu();
            return 0;
        }
        String cmd = args[0].toLowerCase();
        switch (cmd) {
            case "exemplos":
                for (Algoritmo a : Algoritmo.values()) executarExemplo(a);
                return 0;
            case "testes":
                return Testes.executar(dirDados) == 0 ? 0 : 1;
            case "executar":
                if (args.length < 3) {
                    out.println("Uso: executar ALG arquivo.gr [LA|MA] [origem] [destino]");
                    return 2;
                }
                Algoritmo a = Algoritmo.parse(args[1]);
                Representacao rep = args.length > 3 ? Representacao.parse(args[3]) : a.representacaoAula;
                executarArquivo(a, Paths.get(args[2]), rep, args.length > 4 ? args[4] : null, args.length > 5 ? args[5] : null);
                return 0;
            case "experimento":
                Experimento.main(Arrays.copyOfRange(args, 1, args.length));
                return 0;
            default:
                out.println("Comando desconhecido: " + args[0]);
                out.println("Comandos: (nenhum) | exemplos | testes | executar | experimento");
                return 2;
        }
    }

    // ------------------------------------------------------------------ menu

    private static void menu() {
        in = new Scanner(System.in);
        while (true) {
            out.println();
            out.println("================================================================");
            out.println(" TP2 - Grafos | Algoritmos e Classificação de Dados | UNIPAMPA");
            out.println("================================================================");
            out.println(" Exemplos dos slides (grafo de entrada + resultado + tempo):");
            Algoritmo[] algs = Algoritmo.values();
            for (int i = 0; i < algs.length; i++) {
                out.printf("  %2d) %-58s [aula: %s]%n", i + 1, algs[i].nome, algs[i].representacaoAula);
            }
            out.println("  10) Executar TODOS os exemplos");
            out.println(" Arquivos .gr (GTgraph-random):");
            out.println("  11) Executar um algoritmo sobre um arquivo .gr (LA ou MA)");
            out.println("  12) Comparar LA x MA (Bellman-Ford e Dijkstra) em um arquivo .gr");
            out.println("  13) Executar o EXPERIMENTO completo (gera CSV para os boxplots)");
            out.println(" Outros:");
            out.println("  14) Testes automáticos de corretude");
            out.println("  15) Exportar os grafos de exemplo para Graphviz (.dot)");
            out.println("   R) Representação usada nos exemplos: " + (repExemplos == null ? "a mesma da aula" : repExemplos.descricao()));
            out.println("   D) Pasta dos arquivos .gr: " + dirDados.toAbsolutePath());
            out.println("   0) Sair");
            String op = ler("Opção: ").trim().toUpperCase();
            try {
                if (op.equals("0")) return;
                else if (op.equals("R")) alternarRepresentacao();
                else if (op.equals("D")) dirDados = Paths.get(ler("Nova pasta: ").trim());
                else {
                    int k = Integer.parseInt(op);
                    if (k >= 1 && k <= 9) executarExemplo(algs[k - 1]);
                    else if (k == 10) for (Algoritmo a : algs) executarExemplo(a);
                    else if (k == 11) menuArquivo();
                    else if (k == 12) menuComparar();
                    else if (k == 13) menuExperimento();
                    else if (k == 14) Testes.executar(dirDados);
                    else if (k == 15) exportarDot();
                    else out.println("Opção inválida.");
                }
            } catch (NumberFormatException e) {
                out.println("Opção inválida.");
            } catch (NoSuchElementException e) {
                return;                                  // fim da entrada padrão
            } catch (Exception e) {
                out.println("ERRO: " + e.getMessage());
            }
            pausar();
        }
    }

    private static String ler(String prompt) {
        out.print(prompt);
        out.flush();
        return in.nextLine();
    }

    private static void pausar() {
        try {
            ler("\n[Enter para voltar ao menu]");
        } catch (NoSuchElementException ignored) {
            // sem entrada
        }
    }

    private static void alternarRepresentacao() {
        String r = ler("Representação nos exemplos (A = da aula, LA, MA): ").trim().toUpperCase();
        if (r.startsWith("A") || r.isEmpty()) repExemplos = null;
        else repExemplos = Representacao.parse(r);
    }

    // --------------------------------------------------------------- exemplos

    static void executarExemplo(Algoritmo a) {
        Representacao rep = repExemplos != null ? repExemplos : a.representacaoAula;
        List<Representacao> reps = new ArrayList<>();
        reps.add(rep);
        // Para os algoritmos de origem única o trabalho exige as duas representações.
        if (repExemplos == null && (a == Algoritmo.BELLMAN_FORD || a == Algoritmo.DIJKSTRA)) reps.add(Representacao.MA);

        for (Representacao r : reps) {
            IGraph g = Exemplos.para(a, r);
            int s = Exemplos.origem(a) != null ? Grafos.indice(g, Exemplos.origem(a)) : 0;
            int t = Exemplos.destino(a) != null ? Grafos.indice(g, Exemplos.destino(a)) : g.numVertices() - 1;
            executarEImprimir(a, g, s, t, 60);
        }
        if (a == Algoritmo.BELLMAN_FORD) {
            out.println("\n>>> Bellman-Ford em um grafo COM ciclo de peso negativo alcançável a partir de s:");
            IGraph g = Exemplos.bellmanFordCicloNegativo(rep);
            executarEImprimir(a, g, Grafos.indice(g, "s"), -1, 60);
        }
        if (a == Algoritmo.ORDENACAO_TOPOLOGICA) {
            out.println("\n>>> Ordenação topológica em um grafo COM ciclo (grafo do exemplo de DFS):");
            executarEImprimir(a, Exemplos.dfs(rep), 0, -1, 60);
        }
    }

    /** Mostra algoritmo, grafo de entrada, resultado e tempos de execução. */
    static void executarEImprimir(Algoritmo a, IGraph g, int s, int t, int maxLinhas) {
        out.println();
        out.println("################################################################");
        out.println("ALGORITMO: " + a.nome);
        out.println("Representação: " + Representacao.de(g).descricao()
                + (Representacao.de(g) == a.representacaoAula ? " (a usada em aula)" : ""));
        out.println("################################################################");
        out.println("---- Grafo de entrada ----");
        Grafos.imprimir(g, out, Math.min(maxLinhas, 30));
        if (a.tipoExigido != null && g.type() != a.tipoExigido) {
            out.println("ERRO: este algoritmo exige grafo " + (a.tipoExigido == GraphType.DIRECTED ? "DIRIGIDO" : "NÃO-DIRIGIDO"));
            return;
        }
        Cronometro.Medicao<Object> m;
        try {
            m = Cronometro.medir(() -> a.executar(g, s, t), 30, 1500);
        } catch (IllegalArgumentException e) {
            out.println("ERRO: " + e.getMessage());
            return;
        }
        out.println("---- Resultado ----");
        a.imprimir(m.resultado, g, out, maxLinhas);
        out.println("---- Tempo de execução (" + a.sigla + ", " + Representacao.de(g) + ") ----");
        out.println("  " + m.texto());
    }

    // ---------------------------------------------------------------- arquivos

    private static List<Path> listarArquivos() throws IOException {
        if (!Files.isDirectory(dirDados)) return new ArrayList<>();
        try (Stream<Path> st = Files.list(dirDados)) {
            return st.filter(p -> p.toString().endsWith(".gr"))
                    .sorted(Comparator.comparingLong((Path p) -> numero(p, 0)).thenComparingLong(p -> numero(p, 1)))
                    .collect(Collectors.toList());
        }
    }

    /** Extrai V (i=0) ou E (i=1) de nomes como sample100-1980.gr (para ordenar). */
    static long numero(Path p, int i) {
        String[] t = p.getFileName().toString().replaceAll("[^0-9]+", " ").trim().split(" ");
        try {
            return i < t.length ? Long.parseLong(t[i]) : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static Path escolherArquivo() throws IOException {
        List<Path> arqs = listarArquivos();
        if (arqs.isEmpty()) {
            out.println("Nenhum .gr encontrado em " + dirDados.toAbsolutePath());
        } else {
            for (int i = 0; i < arqs.size(); i++) out.printf("  %2d) %s%n", i + 1, arqs.get(i).getFileName());
        }
        String r = ler("Número do arquivo (ou caminho de um .gr): ").trim();
        try {
            return arqs.get(Integer.parseInt(r) - 1);
        } catch (NumberFormatException | IndexOutOfBoundsException e) {
            return Paths.get(r);
        }
    }

    private static Algoritmo escolherAlgoritmo() {
        Algoritmo[] algs = Algoritmo.values();
        for (int i = 0; i < algs.length; i++) out.printf("  %d) %s%n", i + 1, algs[i].nome);
        return algs[Integer.parseInt(ler("Algoritmo: ").trim()) - 1];
    }

    private static void menuArquivo() throws IOException {
        Algoritmo a = escolherAlgoritmo();
        Path arq = escolherArquivo();
        String r = ler("Representação (LA/MA) [Enter = " + a.representacaoAula + ", a da aula]: ").trim();
        Representacao rep = r.isEmpty() ? a.representacaoAula : Representacao.parse(r);
        String s = null, t = null;
        if (a.usaOrigem) s = ler("Vértice de origem [Enter = 1]: ").trim();
        if (a.usaDestino) t = ler("Vértice de destino [Enter = último]: ").trim();
        executarArquivo(a, arq, rep, s, t);
    }

    static void executarArquivo(Algoritmo a, Path arq, Representacao rep, String origem, String destino) throws IOException {
        GraphType tipo = a.tipoParaArquivo();
        long t0 = System.nanoTime();
        ArquivoGr gr = ArquivoGr.ler(arq, tipo);
        IGraph g = gr.construir(rep);
        out.println("Leitura + construção do grafo (" + rep + ", " + (tipo == GraphType.DIRECTED ? "dirigido" : "não-dirigido")
                + "): " + Cronometro.formatar(System.nanoTime() - t0));
        out.println(gr.resumo());
        int s = (origem == null || origem.isEmpty()) ? 0 : Grafos.indice(g, origem);
        int t = (destino == null || destino.isEmpty()) ? g.numVertices() - 1 : Grafos.indice(g, destino);
        executarEImprimir(a, g, s, t, 15);
    }

    private static void menuComparar() throws IOException {
        Path arq = escolherArquivo();
        String n = ler("Execuções por combinação [Enter = 10]: ").trim();
        Experimento.compararArquivo(arq, n.isEmpty() ? 10 : Integer.parseInt(n), out);
    }

    private static void menuExperimento() throws Exception {
        String n = ler("Execuções por combinação (mínimo 10) [Enter = 10]: ").trim();
        String w = ler("Execuções de aquecimento descartadas [Enter = 3]: ").trim();
        String o = ler("Pasta de saída [Enter = resultados]: ").trim();
        List<String> args = new ArrayList<>(Arrays.asList(
                "--dir", dirDados.toString(),
                "--execucoes", n.isEmpty() ? "10" : n,
                "--aquecimento", w.isEmpty() ? "3" : w,
                "--saida", o.isEmpty() ? "resultados" : o));
        Experimento.main(args.toArray(new String[0]));
    }

    private static void exportarDot() throws IOException {
        Path dir = Paths.get("dot");
        Files.createDirectories(dir);
        for (Algoritmo a : Algoritmo.values()) {
            IGraph g = Exemplos.para(a, a.representacaoAula);
            Path p = dir.resolve(a.sigla.toLowerCase() + ".dot");
            Grafos.exportarDot(g, p);
            out.println("Gerado " + p + "   (visualize com: dot -Tpng " + p + " -o " + a.sigla.toLowerCase() + ".png"
                    + " ou cole em https://dreampuf.github.io/GraphvizOnline)");
        }
        out.println("Arquivos em " + dir.toAbsolutePath() + File.separator);
    }
}
