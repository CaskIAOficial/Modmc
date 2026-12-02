package objetostirados;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;

import java.util.UUID;

/** Un objeto marcado (lado servidor). Una entrada por ItemEntity. */
public final class MarcaEntrada {
    public final UUID uuid;
    public ItemStack stack;
    public Identifier dimension;
    public double x, y, z;
    /** Ticks que le quedan; -1 = duración infinita. */
    public int restoTicks;
    public boolean pausado;
    public final long creada;

    // Solo en memoria (no se guardan)
    public int edadAnterior = Integer.MIN_VALUE;
    public int faltas = 0;

    public MarcaEntrada(UUID uuid, ItemStack stack, Identifier dimension, double x, double y, double z,
                        int restoTicks, boolean pausado, long creada) {
        this.uuid = uuid;
        this.stack = stack;
        this.dimension = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
        this.restoTicks = restoTicks;
        this.pausado = pausado;
        this.creada = creada;
    }

    public NbtCompound aNbt(RegistryWrapper.WrapperLookup registros) {
        NbtCompound n = new NbtCompound();
        n.putUuid("uuid", uuid);
        n.put("stack", stack.encode(registros));
        n.putString("dim", dimension.toString());
        n.putDouble("x", x);
        n.putDouble("y", y);
        n.putDouble("z", z);
        n.putInt("resto", restoTicks);
        n.putBoolean("pausado", pausado);
        n.putLong("creada", creada);
        return n;
    }

    /** Devuelve null si los datos guardados no son válidos. Las entradas cargadas empiezan «pausadas». */
    public static MarcaEntrada desdeNbt(NbtCompound n, RegistryWrapper.WrapperLookup registros) {
        if (!n.contains("stack") || !n.containsUuid("uuid")) return null;
        ItemStack stack = ItemStack.fromNbt(registros, n.get("stack")).orElse(ItemStack.EMPTY);
        if (stack.isEmpty()) return null;
        Identifier dim = Identifier.tryParse(n.getString("dim"));
        if (dim == null) return null;
        return new MarcaEntrada(n.getUuid("uuid"), stack, dim,
                n.getDouble("x"), n.getDouble("y"), n.getDouble("z"),
                n.getInt("resto"), true, n.getLong("creada"));
    }
}
