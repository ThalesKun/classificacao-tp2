package grafo;

/** Forma de representação do grafo (Fator A do experimento). */
public enum Representacao {

    LA("Lista de Adjacência"),
    MA("Matriz de Adjacência");

    private final String descricao;

    Representacao(String descricao) {
        this.descricao = descricao;
    }

    public String descricao() {
        return descricao;
    }

    /** Cria um grafo vazio com a representação escolhida. */
    public IGraph criar(int numVertices, GraphType type) {
        return this == LA ? new AdjListGraph(numVertices, type) : new AdjMatrixGraph(numVertices, type);
    }

    public static Representacao de(IGraph g) {
        return g instanceof AdjMatrixGraph ? MA : LA;
    }

    public static Representacao parse(String s) {
        String t = s.trim().toUpperCase();
        if (t.equals("LA") || t.startsWith("L")) return LA;
        if (t.equals("MA") || t.startsWith("M")) return MA;
        throw new IllegalArgumentException("Representação inválida: " + s + " (use LA ou MA)");
    }
}
