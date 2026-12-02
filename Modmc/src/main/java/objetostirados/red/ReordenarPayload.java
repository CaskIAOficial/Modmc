package objetostirados.red;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import objetostirados.ObjetosTirados;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Cliente -> servidor: nuevo orden manual (la lista pasa a modo manual). */
public record ReordenarPayload(List<UUID> orden) implements CustomPayload {

    public static final CustomPayload.Id<ReordenarPayload> ID =
            new CustomPayload.Id<>(Identifier.of(ObjetosTirados.MOD_ID, "reordenar"));

    public static final PacketCodec<RegistryByteBuf, ReordenarPayload> CODEC =
            PacketCodec.<RegistryByteBuf, ReordenarPayload>of(
                    (valor, buf) -> {
                        buf.writeVarInt(valor.orden().size());
                        for (UUID u : valor.orden()) {
                            buf.writeUuid(u);
                        }
                    },
                    buf -> {
                        int n = buf.readVarInt();
                        List<UUID> lista = new ArrayList<>(n);
                        for (int i = 0; i < n; i++) {
                            lista.add(buf.readUuid());
                        }
                        return new ReordenarPayload(lista);
                    });

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
