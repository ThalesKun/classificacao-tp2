package grafo;

/** Aresta (u, v) com peso (modelo UML). Aresta não ponderada tem peso padrão 1. */
public class Edge {

    public static final double DEFAULT_WEIGHT = 1.0;

    private final Vertex u;
    private final Vertex v;
    private final double weight;

    public Edge(Vertex u, Vertex v) {
        this(u, v, DEFAULT_WEIGHT);
    }

    public Edge(Vertex u, Vertex v, double weight) {
        this.u = u;
        this.v = v;
        this.weight = weight;
    }

    public Vertex getU() {
        return u;
    }

    public Vertex getV() {
        return v;
    }

    public double getWeight() {
        return weight;
    }

    @Override
    public String toString() {
        return "(" + u + ", " + v + ", w=" + fmt(weight) + ")";
    }

    /** Formata o peso sem casas decimais quando for inteiro. */
    public static String fmt(double x) {
        if (Double.isInfinite(x)) return x > 0 ? "INF" : "-INF";
        if (x == Math.rint(x) && Math.abs(x) < 1e15) return String.valueOf((long) x);
        return String.format(java.util.Locale.ROOT, "%.3f", x);
    }
}
