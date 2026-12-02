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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Catálogo visual en cuadrícula, como un inventario de Minecraft. */
public final class CatalogoScreen extends Screen {
    private static final int COLUMNAS = 9;
    private static final int FILAS = 6;
    private static final int POR_PAGINA = COLUMNAS * FILAS;
    private static final int TAM_CASILLA = 20;
    private final Screen padre;
    private TextFieldWidget busqueda;
    private int pagina;
    private String filtro = "";
    private String mensaje = "";
    private List<String> resultados = List.of();
    private int inicioX;
    private int inicioY;

    public CatalogoScreen(Screen padre) {
        super(Text.literal("Catálogo de objetos"));
        this.padre = padre;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        inicioX = cx - (COLUMNAS * TAM_CASILLA) / 2;
        inicioY = 62;

        busqueda = new TextFieldWidget(textRenderer, cx - 120, 34, 190, 20, Text.literal("Buscar objeto"));
        busqueda.setMaxLength(100);
        busqueda.setText(filtro);
        addDrawableChild(busqueda);
        addDrawableChild(ButtonWidget.builder(Text.literal("Buscar"), b -> {
            filtro = busqueda.getText();
            pagina = 0;
            actualizarResultados();
            clearAndInit();
        }).dimensions(cx + 72, 34, 48, 20).build());

        actualizarResultados();
        addDrawableChild(ButtonWidget.builder(Text.literal("Anterior"), b -> {
            if (pagina > 0) pagina--;
            clearAndInit();
        }).dimensions(cx - 145, inicioY + FILAS * TAM_CASILLA + 8, 90, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Siguiente"), b -> {
            if ((pagina + 1) * POR_PAGINA < resultados.size()) pagina++;
            clearAndInit();
        }).dimensions(cx + 55, inicioY + FILAS * TAM_CASILLA + 8, 90, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Volver"), b -> close())
                .dimensions(cx - 50, inicioY + FILAS * TAM_CASILLA + 32, 100, 20).build());
    }

    private void actualizarResultados() {
        String q = filtro.toLowerCase(Locale.ROOT).trim();
        List<String> ids = new ArrayList<>();
        for (Identifier id : Registries.ITEM.getIds()) {
            Item item = Registries.ITEM.get(id);
            if (item == Items.AIR) continue;
            String idTexto = id.toString();
            String nombre = item.getName().getString();
            if (q.isEmpty() || idTexto.toLowerCase(Locale.ROOT).contains(q)
                    || nombre.toLowerCase(Locale.ROOT).contains(q)) ids.add(idTexto);
        }
        ids.sort(Comparator.comparing((String id) -> nombreDe(id).toLowerCase(Locale.ROOT))
                .thenComparing(String::compareTo));
        resultados = ids;
        int maxPagina = Math.max(0, (resultados.size() - 1) / POR_PAGINA);
        pagina = Math.min(pagina, maxPagina);
    }

    private String nombreDe(String id) {
        Identifier ident = Identifier.tryParse(id);
        if (ident != null && Registries.ITEM.containsId(ident)) {
            Item item = Registries.ITEM.get(ident);
            if (item != Items.AIR) return item.getName().getString() + " (" + id + ")";
        }
        return id;
    }

    private void alternar(String id) {
        Config cfg = Config.get();
        if (cfg.activo(id)) {
            cfg.quitar(id);
            mensaje = "Quitado: " + nombreDe(id);
        } else if (cfg.activar(id)) {
            mensaje = "Añadido: " + nombreDe(id);
        } else {
            mensaje = "Ya hay " + Config.MAX_TIPOS + " tipos activos. Quita uno primero.";
        }
        Config.guardar();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= inicioX && mouseX < inicioX + COLUMNAS * TAM_CASILLA
                && mouseY >= inicioY && mouseY < inicioY + FILAS * TAM_CASILLA) {
            int columna = (int) (mouseX - inicioX) / TAM_CASILLA;
            int fila = (int) (mouseY - inicioY) / TAM_CASILLA;
            int indice = pagina * POR_PAGINA + fila * COLUMNAS + columna;
            if (indice >= 0 && indice < resultados.size()) {
                alternar(resultados.get(indice));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int cx = width / 2;
        ctx.drawCenteredTextWithShadow(textRenderer, "Catálogo de objetos", cx, 10, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer,
                "Resultados: " + resultados.size() + " | Página " + (pagina + 1) + "/"
                        + Math.max(1, (resultados.size() + POR_PAGINA - 1) / POR_PAGINA)
                        + " | Activos: " + Config.get().listaActivos().size() + "/" + Config.MAX_TIPOS,
                cx, 20, 0xAAAAAA);

        int inicio = pagina * POR_PAGINA;
        for (int i = 0; i < POR_PAGINA && inicio + i < resultados.size(); i++) {
            int x = inicioX + (i % COLUMNAS) * TAM_CASILLA;
            int y = inicioY + (i / COLUMNAS) * TAM_CASILLA;
            String id = resultados.get(inicio + i);
            Identifier ident = Identifier.tryParse(id);
            if (ident == null || !Registries.ITEM.containsId(ident)) continue;
            Item item = Registries.ITEM.get(ident);
            boolean activo = Config.get().activo(id);
            int fondo = activo ? 0xFF526B43 : 0xFF8B8B8B;
            ctx.fill(x, y, x + TAM_CASILLA - 1, y + TAM_CASILLA - 1, fondo);
            ctx.fill(x + 1, y + 1, x + TAM_CASILLA - 2, y + TAM_CASILLA - 2, 0xFF373737);
            ctx.drawItem(new ItemStack(item), x + 2, y + 2);
            if (activo) ctx.drawBorder(x, y, TAM_CASILLA - 1, TAM_CASILLA - 1, 0xFF8CFF68);
            if (mouseX >= x && mouseX < x + TAM_CASILLA && mouseY >= y && mouseY < y + TAM_CASILLA) {
                ctx.drawTooltip(textRenderer, Text.literal(nombreDe(id)), mouseX, mouseY);
            }
        }
        if (!mensaje.isEmpty()) ctx.drawCenteredTextWithShadow(textRenderer, mensaje, cx, height - 12, 0xFFD83A);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(padre);
    }
}
