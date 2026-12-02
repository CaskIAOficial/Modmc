package objetostirados.red;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import objetostirados.ObjetosTirados;

import java.util.UUID;

/** Cliente -> servidor: dejar de marcar un objeto (no borra nada del mundo). */
public record EliminarMarcaPayload(UUID uuid) implements CustomPayload {

    public static final CustomPayload.Id<EliminarMarcaPayload> ID =
            new CustomPayload.Id<>(Identifier.of(ObjetosTirados.MOD_ID, "eliminar_marca"));

    public static final PacketCodec<RegistryByteBuf, EliminarMarcaPayload> CODEC =
            PacketCodec.<RegistryByteBuf, EliminarMarcaPayload>of(
                    (valor, buf) -> buf.writeUuid(valor.uuid()),
                    buf -> new EliminarMarcaPayload(buf.readUuid()));

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
