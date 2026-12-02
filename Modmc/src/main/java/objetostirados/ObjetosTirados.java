package objetostirados;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import objetostirados.red.EliminarMarcaPayload;
import objetostirados.red.OrdenAutomaticoPayload;
import objetostirados.red.ReordenarPayload;
import objetostirados.red.SincronizarMarcasPayload;

public class ObjetosTirados implements ModInitializer {
    public static final String MOD_ID = "objetostirados";

    @Override
    public void onInitialize() {
        Config.cargar();

        PayloadTypeRegistry.playS2C().register(SincronizarMarcasPayload.ID, SincronizarMarcasPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(EliminarMarcaPayload.ID, EliminarMarcaPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ReordenarPayload.ID, ReordenarPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(OrdenAutomaticoPayload.ID, OrdenAutomaticoPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(EliminarMarcaPayload.ID,
                (payload, contexto) -> ServidorMarcas.eliminar(payload.uuid()));
        ServerPlayNetworking.registerGlobalReceiver(ReordenarPayload.ID,
                (payload, contexto) -> ServidorMarcas.reordenar(payload.orden()));
        ServerPlayNetworking.registerGlobalReceiver(OrdenAutomaticoPayload.ID,
                (payload, contexto) -> ServidorMarcas.ordenAutomatico());

        ServidorMarcas.iniciar();
    }
}
