package br.com.jhonata.gameturbo;

/** Regras puras, sem Android: testáveis com javac. */
public final class Logic {
    private Logic() {}
    public static final int SENS_MAX = 200; // escala do slider do jogo; conferir na versão instalada
    public static final String[] SENS_NAMES = {"Geral", "Red Dot", "Mira 2x", "Mira 4x", "AWM", "Olhadinha"};
    public static final String[] STYLES = {"CAPA RÁPIDO", "CAPA PRECISO", "EQUILIBRADO"};
    public static final String[] MODES = {"Equilibrado", "Desempenho", "Competitivo", "Economia"};
    public static final String[] FF_PACKAGES = {"com.dts.freefireth", "com.dts.freefiremax"};

    public static int[] sensitivity(int style) {
        switch (style) {
            case 0: return new int[]{190, 180, 170, 160, 100, 140};
            case 1: return new int[]{150, 140, 130, 120, 70, 110};
            default: return new int[]{170, 160, 150, 140, 85, 125};
        }
    }
    public static int fireButtonPercent(int style) { return style == 0 ? 55 : style == 1 ? 45 : 50; }
    public static String advice(int style) {
        if (style == 0) return "Sensibilidade alta para subir a mira rápido. Botão de tiro médio-grande, com espaço livre acima para arrastar.";
        if (style == 1) return "Sensibilidade moderada para controlar a subida. Botão menor e um pouco mais alto; puxe curto e firme.";
        return "Meio-termo. Ajuste de 5 em 5 e teste 10 disparos antes de mudar de novo.";
    }
    public static boolean isFreeFire(String pkg) {
        for (String p : FF_PACKAGES) if (p.equals(pkg)) return true;
        return false;
    }
    /** Tag "v12" vira 12; qualquer outro formato vira -1. */
    public static int versionFromTag(String tag) {
        return tag != null && tag.matches("v\\d{1,9}") ? Integer.parseInt(tag.substring(1)) : -1;
    }
    public static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
    /** 0..100 a partir do desvio padrão relativo; -1 sem amostras suficientes. */
    public static int stability(float[] s, int n) {
        if (n < 3) return -1;
        double m = 0, v = 0;
        for (int i = 0; i < n; i++) m += s[i];
        m /= n;
        if (m <= 0) return -1;
        for (int i = 0; i < n; i++) v += (s[i] - m) * (s[i] - m);
        return clamp((int) Math.round(100 - Math.sqrt(v / n) / m * 100), 0, 100);
    }
    public static String heat(float celsius) {
        if (Float.isNaN(celsius)) return "Temperatura indisponível";
        if (celsius >= 45) return "Superaquecimento: pause, tire a capa e o carregador";
        if (celsius >= 40) return "Aquecendo: reduza brilho e gráficos";
        return "Temperatura normal";
    }
    /** Pontos do treino: acerto perto do centro vale mais. */
    public static int score(float dist, float radius) {
        if (radius <= 0 || dist > radius) return 0;
        return 50 + Math.round(50 * (1 - dist / radius));
    }
}
