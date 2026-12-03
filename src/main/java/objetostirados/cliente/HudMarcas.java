package objetostirados.cliente;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import objetostirados.ObjetosTirados;

import java.util.List;

/**
 * HUD: hasta 3 flechas pegadas al borde superior y centradas, con metros y tiempo debajo.
 * Cada ranura mide lo que ocupe su texto más ancho (p. ej. "1000m" o "10:00"), así que las
 * marcas quedan juntas pero nunca se tocan ni se solapan, por grandes que sean los números.
 */
public final class HudMarcas {
    public static final Identifier FLECHA = Identifier.of(ObjetosTirados.MOD_ID, "textures/gui/flecha.png");

    private static final int MAX_FLECHAS = 3;
    private static final float ESCALA_FLECHA = 1.0f;
    private static final float ESCALA_MAS = 1.25f;
    private static final float ESCALA_TEXTO = 1.0f;
    /** Radio de la flecha girada (la diagonal de su dibujo), para que no choque con la vecina al rotar. */
    private static final float RADIO_FLECHA = 9.2f * ESCALA_FLECHA;
    /** Separación libre entre ranuras contiguas, en píxeles del GUI. */
    private static final float HUECO = 3f;
    private static final int Y_CENTRO_FLECHA = 11;
    private static final int Y_METROS = 22;
    private static final int Y_TIEMPO = 31;

    private HudMarcas() {
    }

    public static void dibujar(DrawContext ctx, RenderTickCounter contador) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden || mc.player == null || mc.world == null) return;

        List<MarcaCliente> orden = DatosCliente.ordenHud;
        if (orden.isEmpty()) return;

        int n = Math.min(MAX_FLECHAS, orden.size());
        boolean hayMas = orden.size() > MAX_FLECHAS;
        int ranuras = n + (hayMas ? 1 : 0);

        TextRenderer tr = mc.textRenderer;
        Vec3d jugador = mc.player.getPos();
        float yawCamara = mc.gameRenderer.getCamera().getYaw();

        // Textos y anchos de cada ranura
        String[] metros = new String[n];
        String[] tiempos = new String[n];
        int[] coloresTiempo = new int[n];
        double[] dists = new double[n];
        float[] anchos = new float[ranuras];
        float total = 0f;
        for (int i = 0; i < n; i++) {
            MarcaCliente m = orden.get(i);
            dists[i] = Colores.distancia(m, jugador);
            metros[i] = Formato.metros(dists[i]);
            float ancho = Math.max(2f * RADIO_FLECHA, tr.getWidth(metros[i]) * ESCALA_TEXTO);
            if (!m.infinito()) {
                coloresTiempo[i] = Colores.tiempo(m);
                // Se reserva el ancho del tiempo aunque parpadee, para que nada se mueva
                tiempos[i] = Formato.tiempo(m.restoTicks());
                ancho = Math.max(ancho, tr.getWidth(tiempos[i]) * ESCALA_TEXTO);
            }
            anchos[i] = ancho;
        }
        if (hayMas) {
            anchos[ranuras - 1] = tr.getWidth("+") * ESCALA_MAS;
        }
        for (int i = 0; i < ranuras; i++) total += anchos[i];
        total += HUECO * (ranuras - 1);

        float cursor = ctx.getScaledWindowWidth() / 2f - total / 2f;
        for (int i = 0; i < n; i++) {
            MarcaCliente m = orden.get(i);
            float x = cursor + anchos[i] / 2f;

            dibujarFlecha(ctx, x, Y_CENTRO_FLECHA, ESCALA_FLECHA, Colores.angulo(m, jugador, yawCamara),
                    Colores.llegada(m, dists[i]));
            dibujarTextoCentrado(ctx, tr, metros[i], x, Y_METROS, Colores.BLANCO);
            if (tiempos[i] != null && coloresTiempo[i] != 0) { // 0 = fase oculta del parpadeo
                dibujarTextoCentrado(ctx, tr, tiempos[i], x, Y_TIEMPO, coloresTiempo[i]);
            }
            cursor += anchos[i] + HUECO;
        }

        if (hayMas) {
            float x = cursor + anchos[ranuras - 1] / 2f;
            MatrixStack pila = ctx.getMatrices();
            pila.push();
            pila.translate(x, Y_CENTRO_FLECHA - 5, 0);
            pila.scale(ESCALA_MAS, ESCALA_MAS, 1f);
            dibujarTextoCentrado(ctx, tr, "+", 0, 0, Colores.BLANCO);
            pila.pop();
        }
    }

    /** Flecha de 16x16 (apunta hacia arriba, sin borde), girada y teñida con el color de llegada. */
    public static void dibujarFlecha(DrawContext ctx, float cx, float cy, float escala, float anguloGrados, int rgb) {
        MatrixStack pila = ctx.getMatrices();
        pila.push();
        pila.translate(cx, cy, 0);
        pila.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(anguloGrados));
        pila.scale(escala, escala, 1f);

        float r = ((rgb >> 16) & 0xFF) / 255f;
        float g = ((rgb >> 8) & 0xFF) / 255f;
        float b = (rgb & 0xFF) / 255f;
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(r, g, b, 1f);
        ctx.drawTexture(FLECHA, -8, -8, 0f, 0f, 16, 16, 16, 16);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        pila.pop();
    }

    /** Texto sin borde ni sombra, reducido y centrado. */
    public static void dibujarTextoCentrado(DrawContext ctx, TextRenderer tr, String texto, float x, int y, int rgb) {
        MatrixStack pila = ctx.getMatrices();
        pila.push();
        pila.translate(x, y, 0);
        pila.scale(ESCALA_TEXTO, ESCALA_TEXTO, 1f);
        int ancho = tr.getWidth(texto);
        ctx.drawText(tr, texto, Math.round(-ancho / 2f), 0, rgb | 0xFF000000, false);
        pila.pop();
    }
}
