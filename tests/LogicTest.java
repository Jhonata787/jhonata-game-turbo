import br.com.jhonata.gameturbo.Logic;
public class LogicTest {
    static int n;
    static void check(boolean ok, String what) { n++; if (!ok) throw new AssertionError(what); System.out.println("OK " + what); }
    public static void main(String[] a) {
        for (int s = 0; s < 3; s++) {
            int[] v = Logic.sensitivity(s);
            boolean in = v.length == Logic.SENS_NAMES.length;
            for (int x : v) in &= x >= 0 && x <= Logic.SENS_MAX;
            check(in, "sensibilidade dentro da escala, estilo " + s);
        }
        check(Logic.isFreeFire("com.dts.freefireth") && !Logic.isFreeFire("x.y"), "detecção do Free Fire");
        check(Logic.stability(new float[]{60, 60, 60}, 3) == 100, "estabilidade constante");
        check(Logic.stability(new float[]{60}, 1) == -1, "estabilidade sem amostras");
        check(Logic.stability(new float[]{10, 60, 10}, 3) < 50, "estabilidade oscilando");
        check(Logic.heat(Float.NaN).contains("indisponível"), "temperatura ausente");
        check(Logic.heat(46).startsWith("Super"), "alerta de calor");
        check(Logic.score(0, 10) == 100 && Logic.score(11, 10) == 0 && Logic.score(10, 10) == 50, "pontuação");
        check(Logic.versionFromTag("v12") == 12 && Logic.versionFromTag("1.2") == -1 && Logic.versionFromTag(null) == -1, "versão pela tag");
        System.out.println(n + " testes passaram");
    }
}
