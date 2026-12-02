package objetostirados.cliente;

public final class Formato {
    private Formato() {
    }

    /** Tiempo en minutos y segundos, por ejemplo 4:32. */
    public static String tiempo(int ticks) {
        int s = Math.max(0, (ticks + 19) / 20);
        int seg = s % 60;
        return (s / 60) + ":" + (seg < 10 ? "0" : "") + seg;
    }

    /** Metros pegados a la unidad, sin espacio ni separador de miles: 100m, 1000m. */
    public static String metros(double distancia) {
        return Math.round(distancia) + "m";
    }
}
