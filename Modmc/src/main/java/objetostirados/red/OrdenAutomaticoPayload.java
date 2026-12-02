package objetostirados.red;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import objetostirados.ObjetosTirados;

/** Cliente -> servidor: volver al orden automático. */
public record OrdenAutomaticoPayload() implements CustomPayload {

    public static final CustomPayload.Id<OrdenAutomaticoPayload> ID =
            new CustomPayload.Id<>(Identifier.of(ObjetosTirados.MOD_ID, "orden_automatico"));

    public static final PacketCodec<RegistryByteBuf, OrdenAutomaticoPayload> CODEC =
            PacketCodec.<RegistryByteBuf, OrdenAutomaticoPayload>unit(new OrdenAutomaticoPayload());

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
