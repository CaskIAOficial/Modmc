package objetostirados.cliente;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import objetostirados.red.SincronizarMarcasPayload;
import org.lwjgl.glfw.GLFW;

public class ObjetosTiradosCliente implements ClientModInitializer {
    public static KeyBinding TECLA_LISTA;

    @Override
    public void onInitializeClient() {
        TECLA_LISTA = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.objetostirados.lista", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F6, "category.objetostirados"));

        ClientPlayNetworking.registerGlobalReceiver(SincronizarMarcasPayload.ID,
                (payload, contexto) -> DatosCliente.recibir(payload));

        ClientTickEvents.END_WORLD_TICK.register(DatosCliente::tick);
        ClientTickEvents.END_CLIENT_TICK.register(cliente -> {
            while (TECLA_LISTA.wasPressed()) {
                if (cliente.player != null && cliente.currentScreen == null) {
                    cliente.setScreen(new ListaScreen());
                }
            }
        });

        HudRenderCallback.EVENT.register(HudMarcas::dibujar);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(RenderHaces::dibujar);

        ClientPlayConnectionEvents.DISCONNECT.register((manejador, cliente) -> DatosCliente.limpiar());
    }
}
