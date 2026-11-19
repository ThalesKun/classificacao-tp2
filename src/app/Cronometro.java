package app;

import java.util.Locale;
import java.util.function.Supplier;

/** Medição de tempo de execução com System.nanoTime(). */
public final class Cronometro {

    private Cronometro() {}

    /** Evita que o JIT descarte execuções cujo resultado não é usado. */
    public static volatile int sumidouro;

    public static final class Medicao<T> {
        public final T resultado;
        public final long primeiraNs;     // 1ª execução (inclui carga de classes / JIT frio)
        public final int repeticoes;
        public final double mediaNs, minNs, maxNs, desvioNs;

        Medicao(T r, long primeira, int rep, double media, double min, double max, double desvio) {
            resultado = r;
            primeiraNs = primeira;
            repeticoes = rep;
            mediaNs = media;
            minNs = min;
            maxNs = max;
            desvioNs = desvio;
        }

        public String texto() {
            StringBuilder sb = new StringBuilder();
            sb.append("1ª execução: ").append(formatar(primeiraNs)).append(" (inclui aquecimento da JVM)");
            if (repeticoes > 0) {
                sb.append(String.format(Locale.ROOT, "%n  Média de %d execuções após aquecimento: %s (desvio %s, mín %s, máx %s)",
                        repeticoes, formatar(mediaNs), formatar(desvioNs), formatar(minNs), formatar(maxNs)));
            }
            return sb.toString();
        }
    }

    /** Executa uma vez (resultado exibido) e depois repete até 'maxRepeticoes' ou ~'orcamentoMs'. */
    public static <T> Medicao<T> medir(Supplier<T> tarefa, int maxRepeticoes, long orcamentoMs) {
        long t0 = System.nanoTime();
        T r = tarefa.get();
        long primeira = System.nanoTime() - t0;
        sumidouro += System.identityHashCode(r);

        long limite = System.nanoTime() + orcamentoMs * 1_000_000L;
        // aquecimento: até 3 execuções dentro do orçamento
        for (int i = 0; i < 3 && System.nanoTime() < limite; i++) sumidouro += System.identityHashCode(tarefa.get());

        double soma = 0, soma2 = 0, min = Double.MAX_VALUE, max = 0;
        int n = 0;
        long limiteMedicao = System.nanoTime() + orcamentoMs * 1_000_000L;
        while (n < maxRepeticoes && (n < 1 || System.nanoTime() < limiteMedicao)) {
            long a = System.nanoTime();
            Object x = tarefa.get();
            long dt = System.nanoTime() - a;
            sumidouro += System.identityHashCode(x);
            soma += dt;
            soma2 += (double) dt * dt;
            min = Math.min(min, dt);
            max = Math.max(max, dt);
            n++;
        }
        double media = soma / n;
        double desvio = n > 1 ? Math.sqrt(Math.max(0, (soma2 - n * media * media) / (n - 1))) : 0;
        return new Medicao<>(r, primeira, n, media, min, max, desvio);
    }

    public static String formatar(double ns) {
        if (ns < 1_000) return String.format(Locale.ROOT, "%.0f ns", ns);
        if (ns < 1_000_000) return String.format(Locale.ROOT, "%.3f µs", ns / 1e3);
        if (ns < 1_000_000_000) return String.format(Locale.ROOT, "%.3f ms", ns / 1e6);
        return String.format(Locale.ROOT, "%.3f s", ns / 1e9);
    }
}
