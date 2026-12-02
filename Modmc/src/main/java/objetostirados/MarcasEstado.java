package objetostirados;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.world.PersistentState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Lista de objetos marcados, guardada junto con el mundo (data/objetostirados_marcas.dat). */
public final class MarcasEstado extends PersistentState {
    public static final String NOMBRE = "objetostirados_marcas";

    public static final PersistentState.Type<MarcasEstado> TIPO =
            new PersistentState.Type<>(MarcasEstado::new, MarcasEstado::leer, null);

    public final Map<UUID, MarcaEntrada> entradas = new LinkedHashMap<>();
    public final List<UUID> ordenManual = new ArrayList<>();
    public boolean manual = false;
    public long contador = 0;

    public MarcasEstado() {
    }

    public static MarcasEstado leer(NbtCompound nbt, RegistryWrapper.WrapperLookup registros) {
        MarcasEstado s = new MarcasEstado();
        s.manual = nbt.getBoolean("manual");
        s.contador = nbt.getLong("contador");
        NbtList lista = nbt.getList("entradas", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < lista.size(); i++) {
            MarcaEntrada m = MarcaEntrada.desdeNbt(lista.getCompound(i), registros);
            if (m != null) {
                s.entradas.put(m.uuid, m);
            }
        }
        NbtList orden = nbt.getList("orden", NbtElement.STRING_TYPE);
        for (int i = 0; i < orden.size(); i++) {
            try {
                UUID u = UUID.fromString(orden.getString(i));
                if (s.entradas.containsKey(u)) s.ordenManual.add(u);
            } catch (IllegalArgumentException ignorada) {
                // UUID corrupto: se ignora
            }
        }
        return s;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registros) {
        nbt.putBoolean("manual", manual);
        nbt.putLong("contador", contador);
        NbtList lista = new NbtList();
        for (MarcaEntrada m : entradas.values()) {
            lista.add(m.aNbt(registros));
        }
        nbt.put("entradas", lista);
        NbtList orden = new NbtList();
        for (UUID u : ordenManual) {
            orden.add(NbtString.of(u.toString()));
        }
        nbt.put("orden", orden);
        return nbt;
    }
}
