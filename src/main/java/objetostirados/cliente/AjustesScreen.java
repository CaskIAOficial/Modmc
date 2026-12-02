package objetostirados.cliente;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import objetostirados.Config;

import java.util.List;

/** Pantalla de ajustes del aviso de objetos tirados. */
public class AjustesScreen extends Screen {
    private final Screen padre;
    private String mensaje = "";
    private int yFilaMaxHaces;
    private int yFilaMargen;

    public AjustesScreen(Screen padre) {
        super(Text.literal("Alerta de objetos tirados: ajustes"));
        this.padre = padre;
    }

    @Override
    protected void init() {
        Config cfg = Config.get();
        int cx = width / 2;
        List<String> activos = cfg.listaActivos();
        int anchoCol = 150;
        for (int i = 0; i < activos.size() && i < Config.MAX_TIPOS; i++) {
            String id = activos.get(i);
            int x = cx - anchoCol - 4 + (i % 2) * (anchoCol + 8);
            int y = 40 + (i / 2) * 22;
            String etiqueta = textRenderer.trimToWidth(nombreDe(id), anchoCol - 62) + "  [quitar]";
            addDrawableChild(ButtonWidget.builder(Text.literal(etiqueta), b -> {
                cfg.quitar(id);
                Config.guardar();
                mensaje = "";
                clearAndInit();
            }).dimensions(x, y, anchoCol, 20).build());
        }

        int yAnadir = 110;
        addDrawableChild(ButtonWidget.builder(Text.literal("Objetos totales / catálogo"), b -> {
            if (client != null) client.setScreen(new CatalogoScreen(this));
        }).dimensions(cx - 142, yAnadir, 170, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Objeto en mano"), b -> {
            if (client == null || client.player == null) return;
            ItemStack mano = client.player.getMainHandStack();
            if (mano.isEmpty()) {
                mensaje = "No llevas ningún objeto en la mano.";
                return;
            }
            String id = Registries.ITEM.getId(mano.getItem()).toString();
            if (cfg.activar(id)) {
                Config.guardar();
                mensaje = "Añadido: " + nombreDe(id);
                clearAndInit();
            } else {
                mensaje = "Ya hay " + Config.MAX_TIPOS + " tipos activos. Quita uno primero.";
            }
        }).dimensions(cx + 32, yAnadir, 110, 20).build());

        int y = 140;
        addDrawableChild(ButtonWidget.builder(textoOrden(cfg), b -> {
            cfg.ordenFlechas = cfg.ordenFlechas == Config.OrdenFlechas.DISTANCIA
                    ? Config.OrdenFlechas.URGENCIA : Config.OrdenFlechas.DISTANCIA;
            Config.guardar();
            DatosCliente.recalcular();
            b.setMessage(textoOrden(cfg));
        }).dimensions(cx - 110, y, 220, 20).build());

        y += 22;
        addDrawableChild(ButtonWidget.builder(textoModo(cfg), b -> {
            Config.ModoHaces[] valores = Config.ModoHaces.values();
            cfg.modoHaces = valores[(cfg.modoHaces.ordinal() + 1) % valores.length];
            Config.guardar();
            DatosCliente.recalcular();
            b.setMessage(textoModo(cfg));
        }).dimensions(cx - 110, y, 220, 20).build());

        y += 22;
        yFilaMaxHaces = y;
        addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> {
            cfg.maxHaces -= Screen.hasShiftDown() ? 5 : 1;
            cfg.validar(); Config.guardar(); DatosCliente.recalcular();
        }).dimensions(cx - 110, y, 20, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
            cfg.maxHaces += Screen.hasShiftDown() ? 5 : 1;
            cfg.validar(); Config.guardar(); DatosCliente.recalcular();
        }).dimensions(cx + 90, y, 20, 20).build());

        y += 22;
        yFilaMargen = y;
        addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> {
            cfg.margenJustoSegundos -= 5; cfg.validar(); Config.guardar();
        }).dimensions(cx - 110, y, 20, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
            cfg.margenJustoSegundos += 5; cfg.validar(); Config.guardar();
        }).dimensions(cx + 90, y, 20, 20).build());

        y += 22;
        addDrawableChild(ButtonWidget.builder(textoCalculo(cfg), b -> {
            cfg.calculoLlegada = !cfg.calculoLlegada;
            Config.guardar(); b.setMessage(textoCalculo(cfg));
        }).dimensions(cx - 110, y, 220, 20).build());

        y += 28;
        addDrawableChild(ButtonWidget.builder(Text.literal("Hecho"), b -> close())
                .dimensions(cx - 50, y, 100, 20).build());
    }

    private String nombreDe(String id) {
        var ident = net.minecraft.util.Identifier.tryParse(id);
        if (ident != null && Registries.ITEM.containsId(ident)) {
            return Registries.ITEM.get(ident).getName().getString();
        }
        return id;
    }

    private static Text textoOrden(Config cfg) {
        return Text.literal("Orden de las flechas: "
                + (cfg.ordenFlechas == Config.OrdenFlechas.DISTANCIA ? "por distancia" : "por urgencia"));
    }

    private static Text textoModo(Config cfg) {
        String modo = switch (cfg.modoHaces) {
            case VARIADOS -> "variados";
            case URGENCIA -> "por urgencia";
            case DISTANCIA -> "por distancia";
        };
        return Text.literal("Elección de los haces: " + modo);
    }

    private static Text textoCalculo(Config cfg) {
        return Text.literal("Cálculo de llegada: " + (cfg.calculoLlegada ? "activado" : "desactivado"));
    }

    @Override
    public void render(DrawContext ctx, int ratonX, int ratonY, float delta) {
        super.render(ctx, ratonX, ratonY, delta);
        Config cfg = Config.get();
        int cx = width / 2;
        ctx.drawCenteredTextWithShadow(textRenderer, "Alerta de objetos tirados: ajustes", cx, 10, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer,
                "Objetos que activan el aviso (" + cfg.listaActivos().size() + "/" + Config.MAX_TIPOS + ")",
                cx, 26, Colores.GRIS);
        ctx.drawCenteredTextWithShadow(textRenderer, "Añade objetos desde el catálogo o desde tu mano", cx, 98, Colores.GRIS);
        ctx.drawCenteredTextWithShadow(textRenderer, "Máximo de haces de luz: " + cfg.maxHaces,
                cx, yFilaMaxHaces + 6, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "«Llegas muy justo» si sobran menos de " + cfg.margenJustoSegundos + " s",
                cx, yFilaMargen + 6, 0xFFFFFF);
        if (!mensaje.isEmpty()) ctx.drawCenteredTextWithShadow(textRenderer, mensaje, cx, height - 14, 0xFFD83A);
    }

    @Override
    public void close() {
        Config.guardar();
        if (client != null) client.setScreen(padre);
    }
}
