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

/** HUD: hasta 3 flechas pegadas al borde superior y centradas, con metros y tiempo debajo. */
public final class HudMarcas {
    public static final Identifier FLECHA = Identifier.of(ObjetosTirados.MOD_ID, "textures/gui/flecha.png");

    private static final int MAX_FLECHAS = 3;
    private static final int ESPACIO = 30;
    private static final float ESCALA_FLECHA = 1.0f;
    private static final int Y_CENTRO_FLECHA = 20;
    private static final int Y_METROS = 31;
    private static final int Y_TIEMPO = 40;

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
        int centro = ctx.getScaledWindowWidth() / 2;
        Vec3d jugador = mc.player.getPos();
        float yawCamara = mc.gameRenderer.getCamera().getYaw();

        for (int i = 0; i < n; i++) {
            MarcaCliente m = orden.get(i);
            float x = centro + (i - (ranuras - 1) / 2f) * ESPACIO;
            double dist = Colores.distancia(m, jugador);

            dibujarFlecha(ctx, x, Y_CENTRO_FLECHA, ESCALA_FLECHA, Colores.angulo(m, jugador, yawCamara),
                    Colores.llegada(m, dist));
            dibujarTextoCentrado(ctx, tr, Formato.metros(dist), x, Y_METROS, Colores.BLANCO);

            if (!m.infinito()) {
                int colorTiempo = Colores.tiempo(m);
                if (colorTiempo != 0) { // 0 = fase oculta del parpadeo
                    dibujarTextoCentrado(ctx, tr, Formato.tiempo(m.restoTicks()), x, Y_TIEMPO, colorTiempo);
                }
            }
        }

        if (hayMas) {
            // Solo un «+»: sin metros, sin tiempo, sin nada más
            float x = centro + ((ranuras - 1) - (ranuras - 1) / 2f) * ESPACIO;
            MatrixStack pila = ctx.getMatrices();
            pila.push();
            pila.translate(x, Y_CENTRO_FLECHA - 5, 0);
            pila.scale(1.25f, 1.25f, 1f);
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

    /** Texto sin borde ni sombra. */
    public static void dibujarTextoCentrado(DrawContext ctx, TextRenderer tr, String texto, float x, int y, int rgb) {
        int ancho = tr.getWidth(texto);
        ctx.drawText(tr, texto, Math.round(x - ancho / 2f), y, rgb | 0xFF000000, false);
    }
}
