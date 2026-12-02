package objetostirados.cliente;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import objetostirados.Config;

import java.util.List;
import java.util.Locale;

/** Pantalla de ajustes: tipos activos (hasta 6), orden de flechas, modo y número de haces, margen y cálculo de llegada. */
public class AjustesScreen extends Screen {
    private final Screen padre;
    private TextFieldWidget campo;
    private String textoCampo = "";
    private String mensaje = "";

    private int yFilaMaxHaces;
    private int yFilaMargen;

    public AjustesScreen(Screen padre) {
        super(Text.literal("Alerta de objetos tirados: ajustes"));
        this.padre = padre;
    }

    @Override
    protected void init() {
        if (campo != null) {
            textoCampo = campo.getText();
        }
        Config cfg = Config.get();
        int cx = width / 2;

        // Tipos activos: 2 columnas x 3 filas (máximo 6)
        List<String> activos = cfg.listaActivos();
        int anchoCol = 150;
        for (int i = 0; i < activos.size() && i < Config.MAX_TIPOS; i++) {
            final String id = activos.get(i);
            int columna = i % 2;
            int fila = i / 2;
            int x = cx - anchoCol - 4 + columna * (anchoCol + 8);
            int y = 40 + fila * 22;
            String etiqueta = textRenderer.trimToWidth(nombreDe(id), anchoCol - 62) + "  [quitar]";
            addDrawableChild(ButtonWidget.builder(Text.literal(etiqueta), b -> {
                cfg.quitar(id);
                Config.guardar();
                mensaje = "";
                clearAndInit();
            }).dimensions(x, y, anchoCol, 20).build());
        }

        // Añadir por id o con el objeto que llevas en la mano
        int yAnadir = 110;
        campo = new TextFieldWidget(textRenderer, cx - 142, yAnadir, 140, 20, Text.literal("id del objeto"));
        campo.setMaxLength(64);
        campo.setText(textoCampo);
        addDrawableChild(campo);
        addDrawableChild(ButtonWidget.builder(Text.literal("Añadir"), b -> anadir(campo.getText()))
                .dimensions(cx + 2, yAnadir, 60, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("En mano"), b -> {
            if (client != null && client.player != null) {
                ItemStack mano = client.player.getMainHandStack();
                if (mano.isEmpty()) {
                    mensaje = "No llevas ningún objeto en la mano.";
                } else {
                    anadir(Registries.ITEM.getId(mano.getItem()).toString());
                }
            }
        }).dimensions(cx + 66, yAnadir, 76, 20).build());

        // Opciones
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
            cfg.validar();
            Config.guardar();
            DatosCliente.recalcular();
        }).dimensions(cx - 110, y, 20, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
            cfg.maxHaces += Screen.hasShiftDown() ? 5 : 1;
            cfg.validar();
            Config.guardar();
            DatosCliente.recalcular();
        }).dimensions(cx + 90, y, 20, 20).build());

        y += 22;
        yFilaMargen = y;
        addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> {
            cfg.margenJustoSegundos -= 5;
            cfg.validar();
            Config.guardar();
        }).dimensions(cx - 110, y, 20, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
            cfg.margenJustoSegundos += 5;
            cfg.validar();
            Config.guardar();
        }).dimensions(cx + 90, y, 20, 20).build());

        y += 22;
        addDrawableChild(ButtonWidget.builder(textoCalculo(cfg), b -> {
            cfg.calculoLlegada = !cfg.calculoLlegada;
            Config.guardar();
            b.setMessage(textoCalculo(cfg));
        }).dimensions(cx - 110, y, 220, 20).build());

        y += 28;
        addDrawableChild(ButtonWidget.builder(Text.literal("Hecho"), b -> close())
                .dimensions(cx - 50, y, 100, 20).build());
    }

    private void anadir(String bruto) {
        String s = bruto == null ? "" : bruto.trim().toLowerCase(Locale.ROOT);
        if (s.isEmpty()) {
            mensaje = "Escribe un id, por ejemplo minecraft:piston";
            return;
        }
        if (!s.contains(":")) {
            s = "minecraft:" + s;
        }
        Identifier id = Identifier.tryParse(s);
        Item item = (id != null && Registries.ITEM.containsId(id)) ? Registries.ITEM.get(id) : Items.AIR;
        if (id == null || item == Items.AIR) {
            mensaje = "No existe ese objeto: " + s;
            return;
        }
        Config cfg = Config.get();
        if (!cfg.activar(id.toString())) {
            mensaje = "Ya hay " + Config.MAX_TIPOS + " tipos activos. Quita uno primero.";
            return;
        }
        Config.guardar();
        textoCampo = "";
        mensaje = "Añadido: " + nombreDe(id.toString());
        clearAndInit();
    }

    private String nombreDe(String id) {
        Identifier ident = Identifier.tryParse(id);
        if (ident != null && Registries.ITEM.containsId(ident)) {
            Item item = Registries.ITEM.get(ident);
            if (item != Items.AIR) {
                return item.getName().getString();
            }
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
        super.render(ctx, ratonX, ratonY, delta); // fondo y widgets
        Config cfg = Config.get();
        int cx = width / 2;

        ctx.drawCenteredTextWithShadow(textRenderer, "Alerta de objetos tirados: ajustes", cx, 10, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer,
                "Objetos que activan el aviso (" + cfg.listaActivos().size() + "/" + Config.MAX_TIPOS + ")",
                cx, 26, Colores.GRIS);
        ctx.drawCenteredTextWithShadow(textRenderer, "Añadir objeto (id) o el de tu mano", cx, 98, Colores.GRIS);

        ctx.drawCenteredTextWithShadow(textRenderer, "Máximo de haces de luz: " + cfg.maxHaces,
                cx, yFilaMaxHaces + 6, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "«Llegas muy justo» si sobran menos de " + cfg.margenJustoSegundos + " s",
                cx, yFilaMargen + 6, 0xFFFFFF);

        if (!mensaje.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, mensaje, cx, height - 14, 0xFFD83A);
        }
    }

    @Override
    public void close() {
        Config.guardar();
        if (client != null) {
            client.setScreen(padre);
        }
    }
}
