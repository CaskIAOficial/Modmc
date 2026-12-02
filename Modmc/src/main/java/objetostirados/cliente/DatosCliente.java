package objetostirados.cliente;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import objetostirados.Config;
import objetostirados.red.SincronizarMarcasPayload;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Estado del cliente: última lista recibida, velocidad del jugador y selección de haces. */
public final class DatosCliente {
    public static final double VELOCIDAD_REFERENCIA = 5.6;
    private static final int TICKS_HISTORIAL = 100; // 5 segundos

    /** Contador de ticks del mundo cliente (no avanza con el juego en pausa). */
    public static long tickActual = 0;

    /** Última lista recibida, en el orden del servidor. */
    public static List<MarcaCliente> lista = new ArrayList<>();
    public static boolean manual = false;

    /** Todas las entradas en el orden activo (para F6). */
    public static List<MarcaCliente> ordenCompleta = new ArrayList<>();
    /** Solo las de la dimensión del jugador, en el orden activo (para el HUD). */
    public static List<MarcaCliente> ordenHud = new ArrayList<>();
    /** Entradas a las que se les dibuja haz y brillo. */
    public static List<MarcaCliente> haces = new ArrayList<>();
    private static Map<UUID, MarcaCliente> hazPorUuid = new HashMap<>();

    public static double velocidad = VELOCIDAD_REFERENCIA;
    private static final ArrayDeque<Vec3d> posiciones = new ArrayDeque<>();

    private DatosCliente() {
    }

    // ------------------------------------------------------------------ entrada de datos

    public static void recibir(SincronizarMarcasPayload p) {
        List<MarcaCliente> nueva = new ArrayList<>(p.items().size());
        for (SincronizarMarcasPayload.Item it : p.items()) {
            nueva.add(new MarcaCliente(it.uuid(), it.stack(), it.dimension(), it.x(), it.y(), it.z(),
                    it.restoTicks(), it.pausado(), it.creada(), tickActual));
        }
        lista = nueva;
        manual = p.manual();
        recalcular();
    }

    public static void limpiar() {
        lista = new ArrayList<>();
        ordenCompleta = new ArrayList<>();
        ordenHud = new ArrayList<>();
        haces = new ArrayList<>();
        hazPorUuid = new HashMap<>();
        posiciones.clear();
        manual = false;
        velocidad = VELOCIDAD_REFERENCIA;
    }

    /** Aplica ya en local un orden manual (el servidor lo confirma en la siguiente sincronización). */
    public static void aplicarOrdenManual(List<MarcaCliente> nuevoOrden) {
        lista = new ArrayList<>(nuevoOrden);
        manual = true;
        recalcular();
    }

    public static void aplicarOrdenAutomatico() {
        manual = false;
        recalcular();
    }

    // ------------------------------------------------------------------ cada tick

    public static void tick(ClientWorld mundo) {
        tickActual++;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            posiciones.addLast(mc.player.getPos());
            while (posiciones.size() > TICKS_HISTORIAL + 1) {
                posiciones.removeFirst();
            }
        }
        if (tickActual % 5 == 0) {
            recalcular();
        }
    }

    private static void calcularVelocidad() {
        if (posiciones.size() < 2) {
            velocidad = VELOCIDAD_REFERENCIA;
            return;
        }
        double suma = 0;
        Vec3d anterior = null;
        for (Vec3d p : posiciones) {
            if (anterior != null) {
                suma += p.distanceTo(anterior);
            }
            anterior = p;
        }
        double segundos = (posiciones.size() - 1) / 20.0;
        double v = suma / segundos;
        // Parado: se usa como referencia la velocidad de correr
        velocidad = v < 0.3 ? VELOCIDAD_REFERENCIA : v;
    }

    // ------------------------------------------------------------------ orden y selección de haces

    public static void recalcular() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) {
            ordenCompleta = new ArrayList<>();
            ordenHud = new ArrayList<>();
            haces = new ArrayList<>();
            hazPorUuid = new HashMap<>();
            return;
        }
        calcularVelocidad();

        Config cfg = Config.get();
        Vec3d jugador = mc.player.getPos();
        Identifier dimActual = mc.world.getRegistryKey().getValue();

        for (MarcaCliente m : lista) {
            m.otraDimension = !m.dimension.equals(dimActual);
            m.dist = m.otraDimension ? Double.MAX_VALUE : Colores.distancia(m, jugador);
        }

        List<MarcaCliente> todas = new ArrayList<>(lista);
        if (!manual) {
            final boolean porUrgencia = cfg.ordenFlechas == Config.OrdenFlechas.URGENCIA;
            todas.sort((a, b) -> {
                if (a.otraDimension != b.otraDimension) return a.otraDimension ? 1 : -1;
                int c = porUrgencia
                        ? Long.compare(a.urgenciaClave(), b.urgenciaClave())
                        : Double.compare(a.dist, b.dist);
                if (c != 0) return c;
                return Long.compare(a.creada, b.creada);
            });
        }
        ordenCompleta = todas;

        List<MarcaCliente> hud = new ArrayList<>();
        for (MarcaCliente m : todas) {
            if (!m.otraDimension) hud.add(m);
        }
        ordenHud = hud;

        seleccionarHaces(mc, cfg, hud, jugador);
    }

    /** Elige qué entradas llevan haz de luz (sección 17): variados, por urgencia o por distancia. */
    private static void seleccionarHaces(MinecraftClient mc, Config cfg, List<MarcaCliente> ordenActivo, Vec3d jugador) {
        int limite = Math.max(1, cfg.maxHaces);
        double alcance = mc.options.getViewDistance().getValue() * 16.0;

        // Solo dentro de la distancia de renderizado
        List<MarcaCliente> candidatas = new ArrayList<>();
        for (MarcaCliente m : ordenActivo) {
            double dx = m.x - jugador.x;
            double dz = m.z - jugador.z;
            if (Math.sqrt(dx * dx + dz * dz) <= alcance) {
                m.posOrden = candidatas.size();
                candidatas.add(m);
            }
        }

        List<MarcaCliente> elegidas = new ArrayList<>();
        switch (cfg.modoHaces) {
            case DISTANCIA -> {
                List<MarcaCliente> copia = new ArrayList<>(candidatas);
                copia.sort(Comparator.comparingDouble((MarcaCliente m) -> m.dist));
                elegidas.addAll(copia.subList(0, Math.min(limite, copia.size())));
            }
            case URGENCIA -> {
                List<MarcaCliente> copia = new ArrayList<>(candidatas);
                copia.sort(Comparator.comparingLong(MarcaCliente::urgenciaClave));
                elegidas.addAll(copia.subList(0, Math.min(limite, copia.size())));
            }
            default -> {
                // Variados: el mejor de cada tipo, luego el segundo mejor de cada tipo, hasta llegar al límite
                Map<String, ArrayDeque<MarcaCliente>> colas = new LinkedHashMap<>();
                for (MarcaCliente m : candidatas) {
                    colas.computeIfAbsent(m.tipo, k -> new ArrayDeque<>()).add(m);
                }
                while (elegidas.size() < limite && !colas.isEmpty()) {
                    List<ArrayDeque<MarcaCliente>> ronda = new ArrayList<>(colas.values());
                    ronda.sort((p, q) -> Integer.compare(p.peekFirst().posOrden, q.peekFirst().posOrden));
                    for (ArrayDeque<MarcaCliente> cola : ronda) {
                        if (elegidas.size() >= limite) break;
                        elegidas.add(cola.pollFirst());
                    }
                    colas.values().removeIf(ArrayDeque::isEmpty);
                }
            }
        }

        Map<UUID, MarcaCliente> mapa = new HashMap<>();
        for (MarcaCliente m : elegidas) {
            mapa.put(m.uuid, m);
        }
        haces = Collections.unmodifiableList(elegidas);
        hazPorUuid = mapa;
    }

    // ------------------------------------------------------------------ consultas para los mixins

    public static boolean tieneHaz(UUID uuid) {
        return hazPorUuid.containsKey(uuid);
    }

    /** Color de «llegas / no llegas» para el contorno de un objeto con haz, o null si no tiene. */
    public static Integer colorContorno(UUID uuid) {
        MarcaCliente m = hazPorUuid.get(uuid);
        if (m == null) return null;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return null;
        return Colores.llegada(m, Colores.distancia(m, mc.player.getPos()));
    }
}
