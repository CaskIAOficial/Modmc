package objetostirados.cliente;

import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import objetostirados.Config;

/** Los dos sistemas de color (llegada y tiempo restante) y utilidades de distancia y ángulo. */
public final class Colores {
    public static final int BLANCO = 0xFFFFFF;
    public static final int AZUL = 0x4AA3FF;
    public static final int ROJO = 0xFF4040;
    public static final int AMARILLO = 0xFFD83A;
    public static final int GRIS = 0xAAAAAA;

    private Colores() {
    }

    public static double distancia(MarcaCliente m, Vec3d p) {
        double dx = m.x - p.x;
        double dy = m.y - p.y;
        double dz = m.z - p.z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Color de «llegas o no llegas»: blanco, azul (muy justo) o rojo (no llegas). */
    public static int llegada(MarcaCliente m, double distancia) {
        Config cfg = Config.get();
        if (!cfg.calculoLlegada || m.pausado || m.infinito()) {
            return BLANCO;
        }
        double restante = m.restoTicks() / 20.0;
        double tiempoLlegada = distancia / DatosCliente.velocidad;
        if (tiempoLlegada > restante) {
            return ROJO;
        }
        if (restante - tiempoLlegada < cfg.margenJustoSegundos) {
            return AZUL;
        }
        return BLANCO;
    }

    /**
     * Color del tiempo restante. Devuelve 0 cuando el parpadeo rojo toca estar oculto.
     * Más de 2 min: blanco; 2 min o menos: amarillo; menos de 60 s: rojo parpadeando; pausado: gris.
     */
    public static int tiempo(MarcaCliente m) {
        if (m.pausado) return GRIS;
        double segundos = m.restoTicks() / 20.0;
        if (segundos > 120.0) return BLANCO;
        if (segundos >= 60.0) return AMARILLO;
        boolean visible = (Util.getMeasuringTimeMs() / 500L) % 2L == 0L;
        return visible ? ROJO : 0;
    }

    /** Ángulo (grados) para girar una flecha que apunta hacia arriba: dirección al objeto menos dirección de la cámara. */
    public static float angulo(MarcaCliente m, Vec3d p, float yawCamara) {
        double dx = m.x - p.x;
        double dz = m.z - p.z;
        float yawObjetivo = (float) Math.toDegrees(Math.atan2(-dx, dz));
        return MathHelper.wrapDegrees(yawObjetivo - yawCamara);
    }
}
