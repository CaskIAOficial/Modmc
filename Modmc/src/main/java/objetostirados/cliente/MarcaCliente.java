package objetostirados.cliente;

import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.UUID;

/** Un objeto marcado, tal como lo conoce el cliente. */
public final class MarcaCliente {
    public final UUID uuid;
    public final ItemStack stack;
    public final Identifier dimension;
    public final double x, y, z;
    /** Ticks que quedaban en el momento de la sincronización; -1 = duración infinita. */
    public final int restoBase;
    public final boolean pausado;
    public final long creada;
    public final long tickSync;
    /** Id del tipo de objeto (para agrupar en el modo «variados»). */
    public final String tipo;

    // Se rellenan en DatosCliente.recalcular()
    public double dist;
    public boolean otraDimension;
    public int posOrden;

    public MarcaCliente(UUID uuid, ItemStack stack, Identifier dimension, double x, double y, double z,
                        int restoBase, boolean pausado, long creada, long tickSync) {
        this.uuid = uuid;
        this.stack = stack;
        this.dimension = dimension;
        this.x = x;
        this.y = y;
        this.z = z;
        this.restoBase = restoBase;
        this.pausado = pausado;
        this.creada = creada;
        this.tickSync = tickSync;
        this.tipo = Registries.ITEM.getId(stack.getItem()).toString();
    }

    public boolean infinito() {
        return restoBase < 0;
    }

    /** Ticks que le quedan ahora. Entre sincronizaciones se resta el tiempo transcurrido, salvo pausado o infinito. */
    public int restoTicks() {
        if (restoBase < 0) return -1;
        if (pausado) return restoBase;
        long transcurrido = DatosCliente.tickActual - tickSync;
        return (int) Math.max(0L, restoBase - transcurrido);
    }

    /** Clave para ordenar por urgencia: el que antes desaparece, primero; los infinitos, al final. */
    public long urgenciaClave() {
        return infinito() ? Long.MAX_VALUE : restoTicks();
    }
}
