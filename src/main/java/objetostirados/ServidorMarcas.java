package objetostirados;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import objetostirados.mixin.ItemEntityAccessor;
import objetostirados.red.SincronizarMarcasPayload;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Lógica del servidor: detecta los objetos, los rastrea, cuenta el tiempo y los sincroniza con el cliente. */
public final class ServidorMarcas {
    /** Edad especial de un ItemEntity que nunca desaparece. */
    private static final int EDAD_INFINITA = -32768;
    private static final int TICKS_DESPAWN = 6000;
    /** Tope de seguridad por paquete (el límite de un paquete personalizado es 1 MiB). */
    private static final int MAX_ENTRADAS_PAQUETE = 9000;

    private static MinecraftServer servidor;
    private static MarcasEstado estado;
    /** Bandera: los objetos que aparezcan ahora los causa el jugador (picar un bloque, matar un mob). */
    private static boolean contexto;
    private static boolean sucio;
    private static int ticks;

    private ServidorMarcas() {
    }

    // ------------------------------------------------------------------ registro de eventos

    public static void iniciar() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            servidor = s;
            estado = s.getOverworld().getPersistentStateManager().getOrCreate(MarcasEstado.TIPO, MarcasEstado.NOMBRE);
            for (MarcaEntrada m : estado.entradas.values()) {
                m.pausado = true; // se reanudan cuando su ItemEntity vuelva a cargarse
            }
            contexto = false;
            sucio = true;
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
            servidor = null;
            estado = null;
            contexto = false;
        });

        // Picar o romper un bloque: bandera de contexto
        PlayerBlockBreakEvents.BEFORE.register((mundo, jugador, pos, bloque, entidadBloque) -> {
            if (!mundo.isClient) {
                contexto = true;
            }
            return true;
        });
        PlayerBlockBreakEvents.AFTER.register((mundo, jugador, pos, bloque, entidadBloque) -> contexto = false);
        PlayerBlockBreakEvents.CANCELED.register((mundo, jugador, pos, bloque, entidadBloque) -> contexto = false);

        // Matar a un mob: bandera de contexto
        ServerLivingEntityEvents.ALLOW_DEATH.register((entidad, fuente, dano) -> {
            Entity atacante = fuente.getAttacker();
            if (atacante instanceof ServerPlayerEntity && atacante != entidad) {
                contexto = true;
            }
            return true;
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entidad, fuente) -> contexto = false);

        ServerEntityEvents.ENTITY_LOAD.register((entidad, mundo) -> {
            if (estado == null || !(entidad instanceof ItemEntity item)) return;
            MarcaEntrada m = estado.entradas.get(item.getUuid());
            if (m != null) {
                // Una entidad guardada vuelve a cargarse: se reanuda su entrada
                actualizarDesde(m, item, mundo);
                m.edadAnterior = Integer.MIN_VALUE;
                estado.markDirty();
                sucio = true;
            } else if (contexto) {
                registrarSiActivo(mundo, item);
            }
        });

        ServerEntityEvents.ENTITY_UNLOAD.register((entidad, mundo) -> {
            if (estado == null || !(entidad instanceof ItemEntity item)) return;
            MarcaEntrada m = estado.entradas.get(item.getUuid());
            if (m == null) return;
            Entity.RemovalReason motivo = item.getRemovalReason();
            if (motivo == Entity.RemovalReason.DISCARDED || motivo == Entity.RemovalReason.KILLED) {
                // Recogido, desaparecido por despawn, fusionado, destruido...
                eliminar(item.getUuid());
            } else if (motivo != null) {
                // El chunk se descarga: se conserva el último tiempo conocido
                m.pausado = true;
                estado.markDirty();
                sucio = true;
            }
        });

        ServerTickEvents.END_WORLD_TICK.register(mundo -> {
            if (estado != null && mundo.getTime() % 20 == 0) {
                actualizarMundo(mundo);
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(s -> {
            contexto = false; // por seguridad, la bandera no sobrevive al tick
            ticks++;
            if (estado == null) return;
            if (sucio || (ticks % 20 == 0 && !estado.entradas.isEmpty())) {
                enviarSincronizacion();
                sucio = false;
            }
        });

        ServerPlayConnectionEvents.JOIN.register((manejador, emisor, s) -> sucio = true);
    }

    // ------------------------------------------------------------------ registro de objetos

    private static int edadDe(ItemEntity e) {
        return ((ItemEntityAccessor) (Object) e).objetostirados$getItemAge();
    }

    private static int restoDe(int edad) {
        if (edad == EDAD_INFINITA) return -1;
        return Math.max(0, TICKS_DESPAWN - edad);
    }

    public static boolean estaMarcado(ItemEntity e) {
        return estado != null && estado.entradas.containsKey(e.getUuid());
    }

    /** Marca el objeto si su tipo está activado en la configuración. */
    public static void registrarSiActivo(ServerWorld mundo, ItemEntity e) {
        if (estado == null) return;
        ItemStack st = e.getStack();
        if (st.isEmpty()) return;
        String id = Registries.ITEM.getId(st.getItem()).toString();
        if (!Config.get().activo(id)) return;
        crearEntrada(mundo, e);
    }

    /** Tras una fusión: el objeto superviviente pasa a estar marcado y toma la cantidad total. */
    public static void trasFusion(ServerWorld mundo, ItemEntity superviviente) {
        if (estado == null) return;
        MarcaEntrada m = estado.entradas.get(superviviente.getUuid());
        if (m == null) {
            crearEntrada(mundo, superviviente);
        } else {
            actualizarDesde(m, superviviente, mundo);
            estado.markDirty();
            sucio = true;
        }
    }

    private static void crearEntrada(ServerWorld mundo, ItemEntity e) {
        if (estado.entradas.containsKey(e.getUuid())) return;
        MarcaEntrada m = new MarcaEntrada(e.getUuid(), e.getStack().copy(),
                mundo.getRegistryKey().getValue(), e.getX(), e.getY(), e.getZ(),
                restoDe(edadDe(e)), false, ++estado.contador);
        estado.entradas.put(m.uuid, m);
        if (estado.manual) {
            estado.ordenManual.add(m.uuid); // en modo manual los nuevos van al final
        }
        estado.markDirty();
        sucio = true;
    }

    private static void actualizarDesde(MarcaEntrada m, ItemEntity e, ServerWorld mundo) {
        m.dimension = mundo.getRegistryKey().getValue();
        m.x = e.getX();
        m.y = e.getY();
        m.z = e.getZ();
        ItemStack st = e.getStack();
        if (!st.isEmpty()) {
            m.stack = st.copy();
        }
        m.restoTicks = restoDe(edadDe(e));
        m.pausado = false;
        m.faltas = 0;
    }

    // ------------------------------------------------------------------ actualización cada segundo

    private static void actualizarMundo(ServerWorld mundo) {
        Identifier dim = mundo.getRegistryKey().getValue();
        List<UUID> aBorrar = null;
        boolean cambio = false;

        for (MarcaEntrada m : estado.entradas.values()) {
            if (!m.dimension.equals(dim)) continue;

            Entity e = mundo.getEntity(m.uuid);
            if (e instanceof ItemEntity item && !item.isRemoved()) {
                int edad = edadDe(item);
                boolean infinito = edad == EDAD_INFINITA;
                // Si la edad no avanza en un segundo entero, su chunk no se está procesando
                boolean avanza = infinito || m.edadAnterior == Integer.MIN_VALUE || edad != m.edadAnterior;
                actualizarDesde(m, item, mundo);
                m.pausado = !avanza;
                m.edadAnterior = edad;
                cambio = true;
            } else {
                int cx = MathHelper.floor(m.x) >> 4;
                int cz = MathHelper.floor(m.z) >> 4;
                if (!mundo.getChunkManager().isChunkLoaded(cx, cz)) {
                    // Chunk no cargado: se conserva el último tiempo conocido
                    if (!m.pausado) {
                        m.pausado = true;
                        cambio = true;
                    }
                    m.faltas = 0;
                } else {
                    // Chunk cargado y el objeto no está: se recogió o desapareció.
                    // Solo se borra si falta en 2 comprobaciones seguidas (las entidades aparecen un tick después).
                    m.faltas++;
                    if (m.faltas >= 2) {
                        if (aBorrar == null) aBorrar = new ArrayList<>();
                        aBorrar.add(m.uuid);
                    }
                }
            }
        }

        if (aBorrar != null) {
            for (UUID u : aBorrar) {
                eliminar(u);
            }
        }
        if (cambio) {
            estado.markDirty();
        }
    }

    // ------------------------------------------------------------------ operaciones (también desde el cliente)

    public static void eliminar(UUID uuid) {
        if (estado == null) return;
        if (estado.entradas.remove(uuid) != null) {
            estado.ordenManual.remove(uuid);
            estado.markDirty();
            sucio = true;
        }
    }

    public static void reordenar(List<UUID> orden) {
        if (estado == null) return;
        Set<UUID> nuevo = new LinkedHashSet<>();
        for (UUID u : orden) {
            if (estado.entradas.containsKey(u)) nuevo.add(u);
        }
        for (UUID u : estado.entradas.keySet()) {
            nuevo.add(u); // los que faltaban, al final
        }
        estado.ordenManual.clear();
        estado.ordenManual.addAll(nuevo);
        estado.manual = true;
        estado.markDirty();
        sucio = true;
    }

    public static void ordenAutomatico() {
        if (estado == null) return;
        estado.manual = false;
        estado.ordenManual.clear();
        estado.markDirty();
        sucio = true;
    }

    // ------------------------------------------------------------------ sincronización

    private static void enviarSincronizacion() {
        if (servidor == null || estado == null) return;

        List<MarcaEntrada> ordenadas = new ArrayList<>();
        if (estado.manual) {
            for (UUID u : estado.ordenManual) {
                MarcaEntrada m = estado.entradas.get(u);
                if (m != null) ordenadas.add(m);
            }
            if (ordenadas.size() < estado.entradas.size()) {
                Set<UUID> ya = new LinkedHashSet<>(estado.ordenManual);
                for (MarcaEntrada m : estado.entradas.values()) {
                    if (!ya.contains(m.uuid)) ordenadas.add(m);
                }
            }
        } else {
            ordenadas.addAll(estado.entradas.values());
        }

        List<SincronizarMarcasPayload.Item> items = new ArrayList<>(Math.min(ordenadas.size(), MAX_ENTRADAS_PAQUETE));
        for (MarcaEntrada m : ordenadas) {
            if (items.size() >= MAX_ENTRADAS_PAQUETE) break;
            items.add(new SincronizarMarcasPayload.Item(m.uuid, m.stack, m.dimension, m.x, m.y, m.z,
                    m.restoTicks, m.pausado, m.creada));
        }
        SincronizarMarcasPayload payload = new SincronizarMarcasPayload(estado.manual, items);
        for (ServerPlayerEntity jugador : servidor.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(jugador, payload);
        }
    }
}
