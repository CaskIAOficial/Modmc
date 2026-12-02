package objetostirados.cliente;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import objetostirados.Config;
import objetostirados.red.EliminarMarcaPayload;
import objetostirados.red.OrdenAutomaticoPayload;
import objetostirados.red.ReordenarPayload;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Pantalla de lista (F6): todos los objetos marcados, con scroll, eliminar y reordenar arrastrando. */
public class ListaScreen extends Screen {
    private static final int ANCHO = 340;
    private static final int ALTO_FILA = 22;

    private double scroll = 0;
    private int arrastrando = -1;
    private int destino = -1;
    private boolean arrastreMovido = false;

    private int xIzq;
    private int yLista0;
    private int yLista1;

    public ListaScreen() {
        super(Text.literal("Objetos marcados"));
    }

    @Override
    protected void init() {
        xIzq = (width - ANCHO) / 2;
        yLista0 = 38;
        yLista1 = height - 64;

        int anchoBoton = 104;
        int y = height - 26;
        int x0 = width / 2 - (anchoBoton * 3 + 8) / 2;

        addDrawableChild(ButtonWidget.builder(Text.literal("Orden automático"), b -> {
            ClientPlayNetworking.send(new OrdenAutomaticoPayload());
            DatosCliente.aplicarOrdenAutomatico();
        }).dimensions(x0, y, anchoBoton, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Ajustes"), b -> client.setScreen(new AjustesScreen(this)))
                .dimensions(x0 + anchoBoton + 4, y, anchoBoton, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Cerrar"), b -> close())
                .dimensions(x0 + 2 * (anchoBoton + 4), y, anchoBoton, 20).build());
    }

    @Override
    public boolean shouldPause() {
        return false; // el tiempo sigue corriendo
    }

    // ------------------------------------------------------------------ dibujo

    @Override
    public void render(DrawContext ctx, int ratonX, int ratonY, float delta) {
        super.render(ctx, ratonX, ratonY, delta); // fondo y botones

        List<MarcaCliente> filas = DatosCliente.ordenCompleta;
        int alturaLista = yLista1 - yLista0;
        double maxScroll = Math.max(0, filas.size() * ALTO_FILA - alturaLista);
        scroll = MathHelper.clamp(scroll, 0, maxScroll);

        ctx.drawCenteredTextWithShadow(textRenderer, "Objetos marcados (" + filas.size() + ")", width / 2, 10, 0xFFFFFF);
        String modo = DatosCliente.manual
                ? "Orden manual"
                : "Orden automático: " + (Config.get().ordenFlechas == Config.OrdenFlechas.URGENCIA ? "por urgencia" : "por distancia");
        ctx.drawCenteredTextWithShadow(textRenderer, modo, width / 2, 22, Colores.GRIS);

        if (filas.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, "No hay objetos marcados.", width / 2, yLista0 + 20, Colores.GRIS);
        } else if (client.player != null) {
            Vec3d jugador = client.player.getPos();
            float yaw = client.gameRenderer.getCamera().getYaw();

            ctx.enableScissor(xIzq, yLista0, xIzq + ANCHO, yLista1);
            int primera = Math.max(0, (int) (scroll / ALTO_FILA));
            int ultima = Math.min(filas.size() - 1, (int) ((scroll + alturaLista) / ALTO_FILA));
            // Solo se dibujan las filas visibles
            for (int i = primera; i <= ultima; i++) {
                int y = yLista0 + i * ALTO_FILA - (int) scroll;
                boolean encima = ratonX >= xIzq && ratonX < xIzq + ANCHO && ratonY >= y && ratonY < y + ALTO_FILA
                        && ratonY >= yLista0 && ratonY < yLista1;
                dibujarFila(ctx, filas.get(i), y, encima, i == arrastrando, ratonX, jugador, yaw);
            }
            if (arrastrando >= 0 && arrastreMovido && destino >= 0) {
                int yLinea = yLista0 + (destino > arrastrando ? destino + 1 : destino) * ALTO_FILA - (int) scroll;
                ctx.fill(xIzq, yLinea - 1, xIzq + ANCHO, yLinea + 1, 0xFFFFFFFF);
            }
            ctx.disableScissor();
        }

        dibujarLeyenda(ctx);
    }

    private void dibujarFila(DrawContext ctx, MarcaCliente m, int y, boolean encima, boolean arrastrada,
                             int ratonX, Vec3d jugador, float yaw) {
        int x = xIzq;
        ctx.fill(x, y, x + ANCHO, y + ALTO_FILA - 2, arrastrada ? 0xAA555555 : (encima ? 0x77444444 : 0x66000000));

        boolean gris = m.pausado || m.otraDimension;
        double dist = m.otraDimension ? 0 : Colores.distancia(m, jugador);
        int colorLlegada = gris ? Colores.GRIS : Colores.llegada(m, dist);

        // Asa de arrastre
        ctx.drawText(textRenderer, "≡", x + 4, y + 7, 0xFF000000 | Colores.GRIS, false);
        // Icono
        ctx.drawItem(m.stack, x + 16, y + 2);
        // Nombre (en el color de llegada) y cantidad
        String nombre = textRenderer.trimToWidth(m.stack.getName().getString(), 100);
        ctx.drawText(textRenderer, nombre, x + 38, y + 7, 0xFF000000 | colorLlegada, false);
        ctx.drawText(textRenderer, "x" + m.stack.getCount(), x + 144, y + 7, 0xFF000000 | Colores.BLANCO, false);

        // Flecha con el mismo color
        if (!m.otraDimension) {
            HudMarcas.dibujarFlecha(ctx, x + 190, y + 10, 0.75f, Colores.angulo(m, jugador, yaw), colorLlegada);
            ctx.drawText(textRenderer, Formato.metros(dist), x + 202, y + 7, 0xFF000000 | Colores.BLANCO, false);
        } else {
            ctx.drawText(textRenderer, "—", x + 202, y + 7, 0xFF000000 | Colores.GRIS, false);
        }

        // Tiempo restante
        String tiempo;
        int colorTiempo;
        if (m.otraDimension) {
            tiempo = "otra dimensión";
            colorTiempo = Colores.GRIS;
        } else if (m.infinito()) {
            tiempo = "";
            colorTiempo = Colores.BLANCO;
        } else if (m.pausado) {
            tiempo = Formato.tiempo(m.restoTicks()) + " pausado";
            colorTiempo = Colores.GRIS;
        } else {
            tiempo = Formato.tiempo(m.restoTicks());
            colorTiempo = Colores.tiempo(m);
        }
        if (colorTiempo != 0 && !tiempo.isEmpty()) {
            ctx.drawText(textRenderer, tiempo, x + 248, y + 7, 0xFF000000 | colorTiempo, false);
        }

        // Botón de eliminar
        int bx = x + ANCHO - 18;
        boolean sobreX = ratonX >= bx && ratonX < bx + 14 && encima;
        ctx.fill(bx, y + 3, bx + 14, y + 17, sobreX ? 0xFFAA3333 : 0xFF662222);
        ctx.drawText(textRenderer, "X", bx + 4, y + 6, 0xFFFFFFFF, false);
    }

    private void dibujarLeyenda(DrawContext ctx) {
        int y = height - 50;
        int[] colores = {Colores.BLANCO, Colores.AZUL, Colores.ROJO};
        String[] textos = {"Blanco: llegas de sobra", "Azul: llegas muy justo", "Rojo: no llegas"};
        int x = xIzq;
        for (int i = 0; i < 3; i++) {
            ctx.fill(x, y, x + 8, y + 8, 0xFF000000 | colores[i]);
            ctx.drawText(textRenderer, textos[i], x + 12, y, 0xFF000000 | colores[i], false);
            x += 12 + textRenderer.getWidth(textos[i]) + 12;
        }
    }

    // ------------------------------------------------------------------ ratón

    private int filaEn(double ratonY) {
        return (int) Math.floor((ratonY - yLista0 + scroll) / ALTO_FILA);
    }

    @Override
    public boolean mouseClicked(double ratonX, double ratonY, int boton) {
        if (super.mouseClicked(ratonX, ratonY, boton)) return true;
        List<MarcaCliente> filas = DatosCliente.ordenCompleta;
        if (boton == 0 && ratonY >= yLista0 && ratonY < yLista1 && ratonX >= xIzq && ratonX < xIzq + ANCHO) {
            int idx = filaEn(ratonY);
            if (idx >= 0 && idx < filas.size()) {
                int bx = xIzq + ANCHO - 18;
                if (ratonX >= bx && ratonX < bx + 14) {
                    // Eliminar: deja de marcarse, no borra nada del mundo
                    ClientPlayNetworking.send(new EliminarMarcaPayload(filas.get(idx).uuid));
                    MarcaCliente quitada = filas.get(idx);
                    List<MarcaCliente> nueva = new ArrayList<>(DatosCliente.lista);
                    nueva.remove(quitada);
                    DatosCliente.lista = nueva;
                    DatosCliente.recalcular();
                } else {
                    arrastrando = idx;
                    destino = idx;
                    arrastreMovido = false;
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double ratonX, double ratonY, int boton, double dx, double dy) {
        if (arrastrando >= 0) {
            int total = DatosCliente.ordenCompleta.size();
            destino = MathHelper.clamp(filaEn(ratonY), 0, Math.max(0, total - 1));
            if (destino != arrastrando) arrastreMovido = true;
            // Desplazamiento automático cerca de los bordes
            if (ratonY < yLista0 + 6) scroll -= 4;
            if (ratonY > yLista1 - 6) scroll += 4;
            return true;
        }
        return super.mouseDragged(ratonX, ratonY, boton, dx, dy);
    }

    @Override
    public boolean mouseReleased(double ratonX, double ratonY, int boton) {
        if (arrastrando >= 0 && boton == 0) {
            if (arrastreMovido && destino >= 0 && destino != arrastrando) {
                List<MarcaCliente> nueva = new ArrayList<>(DatosCliente.ordenCompleta);
                if (arrastrando < nueva.size()) {
                    MarcaCliente m = nueva.remove(arrastrando);
                    nueva.add(Math.min(destino, nueva.size()), m);
                    List<UUID> ids = new ArrayList<>(nueva.size());
                    for (MarcaCliente x : nueva) ids.add(x.uuid);
                    ClientPlayNetworking.send(new ReordenarPayload(ids));
                    DatosCliente.aplicarOrdenManual(nueva); // la lista pasa a modo manual
                }
            }
            arrastrando = -1;
            destino = -1;
            arrastreMovido = false;
            return true;
        }
        return super.mouseReleased(ratonX, ratonY, boton);
    }

    @Override
    public boolean mouseScrolled(double ratonX, double ratonY, double horizontal, double vertical) {
        scroll -= vertical * ALTO_FILA * 2;
        return true;
    }

    @Override
    public boolean keyPressed(int teclaCodigo, int escaneo, int modificadores) {
        if (ObjetosTiradosCliente.TECLA_LISTA.matchesKey(teclaCodigo, escaneo)) {
            close();
            return true;
        }
        return super.keyPressed(teclaCodigo, escaneo, modificadores);
    }
}
