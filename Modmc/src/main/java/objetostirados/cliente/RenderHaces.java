package objetostirados.cliente;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Haz de luz sobre cada objeto seleccionado: solo la columna (como el faro, sin la estructura),
 * translúcida, sin borde y visible a través de los bloques (prueba de profundidad desactivada).
 */
public final class RenderHaces {
    private static final float ALTURA = 300f;

    private RenderHaces() {
    }

    public static void dibujar(WorldRenderContext contexto) {
        List<MarcaCliente> haces = DatosCliente.haces;
        if (haces.isEmpty()) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        MatrixStack pila = contexto.matrixStack();
        if (pila == null || mc.player == null) return;

        Vec3d camara = contexto.camera().getPos();
        Vec3d jugador = mc.player.getPos();

        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);

        pila.push();
        pila.translate(-camara.x, -camara.y, -camara.z);
        Matrix4f matriz = pila.peek().getPositionMatrix();

        for (MarcaCliente m : haces) {
            int rgb = Colores.llegada(m, Colores.distancia(m, jugador));
            int r = (rgb >> 16) & 0xFF;
            int g = (rgb >> 8) & 0xFF;
            int b = rgb & 0xFF;
            // Núcleo más opaco y halo exterior más transparente
            columna(buffer, matriz, (float) m.x, (float) m.y, (float) m.z, 0.12f, r, g, b, 200);
            columna(buffer, matriz, (float) m.x, (float) m.y, (float) m.z, 0.25f, r, g, b, 70);
        }
        pila.pop();

        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest(); // visible a través de los bloques
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);

        BufferRenderer.drawWithGlobalProgram(buffer.end());

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    private static void columna(BufferBuilder b, Matrix4f mat, float x, float y, float z, float radio,
                                int r, int g, int bl, int a) {
        float x0 = x - radio, x1 = x + radio;
        float z0 = z - radio, z1 = z + radio;
        float y0 = y, y1 = y + ALTURA;
        cara(b, mat, x0, z0, x1, z0, y0, y1, r, g, bl, a);
        cara(b, mat, x1, z0, x1, z1, y0, y1, r, g, bl, a);
        cara(b, mat, x1, z1, x0, z1, y0, y1, r, g, bl, a);
        cara(b, mat, x0, z1, x0, z0, y0, y1, r, g, bl, a);
    }

    private static void cara(BufferBuilder b, Matrix4f mat, float ax, float az, float bx, float bz,
                             float y0, float y1, int r, int g, int bl, int a) {
        b.vertex(mat, ax, y0, az).color(r, g, bl, a);
        b.vertex(mat, bx, y0, bz).color(r, g, bl, a);
        b.vertex(mat, bx, y1, bz).color(r, g, bl, a);
        b.vertex(mat, ax, y1, az).color(r, g, bl, a);
    }
}
