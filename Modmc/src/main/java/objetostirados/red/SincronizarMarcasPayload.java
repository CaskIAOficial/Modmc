package objetostirados.red;

import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import objetostirados.ObjetosTirados;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Servidor -> cliente: lista completa de objetos marcados. */
public record SincronizarMarcasPayload(boolean manual, List<Item> items) implements CustomPayload {

    public static final CustomPayload.Id<SincronizarMarcasPayload> ID =
            new CustomPayload.Id<>(Identifier.of(ObjetosTirados.MOD_ID, "sincronizar_marcas"));

    public static final PacketCodec<RegistryByteBuf, SincronizarMarcasPayload> CODEC =
            PacketCodec.<RegistryByteBuf, SincronizarMarcasPayload>of(
                    (valor, buf) -> valor.escribir(buf),
                    SincronizarMarcasPayload::leer);

    public record Item(UUID uuid, ItemStack stack, Identifier dimension, double x, double y, double z,
                       int restoTicks, boolean pausado, long creada) {
    }

    private void escribir(RegistryByteBuf buf) {
        buf.writeBoolean(manual);
        buf.writeVarInt(items.size());
        for (Item it : items) {
            buf.writeUuid(it.uuid());
            ItemStack.PACKET_CODEC.encode(buf, it.stack());
            buf.writeIdentifier(it.dimension());
            buf.writeDouble(it.x());
            buf.writeDouble(it.y());
            buf.writeDouble(it.z());
            buf.writeInt(it.restoTicks());
            buf.writeBoolean(it.pausado());
            buf.writeLong(it.creada());
        }
    }

    private static SincronizarMarcasPayload leer(RegistryByteBuf buf) {
        boolean manual = buf.readBoolean();
        int n = buf.readVarInt();
        List<Item> items = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            UUID uuid = buf.readUuid();
            ItemStack stack = ItemStack.PACKET_CODEC.decode(buf);
            Identifier dim = buf.readIdentifier();
            double x = buf.readDouble();
            double y = buf.readDouble();
            double z = buf.readDouble();
            int resto = buf.readInt();
            boolean pausado = buf.readBoolean();
            long creada = buf.readLong();
            items.add(new Item(uuid, stack, dim, x, y, z, resto, pausado, creada));
        }
        return new SincronizarMarcasPayload(manual, items);
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
