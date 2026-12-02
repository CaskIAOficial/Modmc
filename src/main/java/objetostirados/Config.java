package objetostirados;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Configuración compartida por servidor y cliente (misma JVM). Archivo: config/objetostirados.json */
public final class Config {
    public static final int MAX_TIPOS = 6;

    public enum OrdenFlechas { DISTANCIA, URGENCIA }

    public enum ModoHaces { VARIADOS, URGENCIA, DISTANCIA }

    /** id de objeto -> activado (true/false). Como máximo 6 en true. */
    public Map<String, Boolean> objetos = new LinkedHashMap<>();
    public OrdenFlechas ordenFlechas = OrdenFlechas.DISTANCIA;
    public ModoHaces modoHaces = ModoHaces.VARIADOS;
    public int maxHaces = 20;
    public int margenJustoSegundos = 15;
    public boolean calculoLlegada = true;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config instancia = valoresPorDefecto();

    private static Config valoresPorDefecto() {
        Config c = new Config();
        c.objetos.put("minecraft:piston", true);
        c.objetos.put("minecraft:dirt", false);
        return c;
    }

    public static Config get() {
        return instancia;
    }

    private static Path archivo() {
        return FabricLoader.getInstance().getConfigDir().resolve("objetostirados.json");
    }

    public static synchronized void cargar() {
        Path p = archivo();
        if (Files.exists(p)) {
            try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
                Config leida = GSON.fromJson(r, Config.class);
                if (leida != null) {
                    instancia = leida;
                }
            } catch (Exception e) {
                System.err.println("[objetostirados] No se pudo leer la configuración, se usan valores por defecto: " + e);
            }
        }
        instancia.validar();
        guardar();
    }

    public static synchronized void guardar() {
        Path p = archivo();
        try {
            Files.createDirectories(p.getParent());
            try (Writer w = Files.newBufferedWriter(p, StandardCharsets.UTF_8)) {
                GSON.toJson(instancia, w);
            }
        } catch (IOException e) {
            System.err.println("[objetostirados] No se pudo guardar la configuración: " + e);
        }
    }

    /** Corrige valores fuera de rango y garantiza que nunca haya más de 6 tipos activos. */
    public synchronized void validar() {
        if (objetos == null) objetos = new LinkedHashMap<>();
        if (ordenFlechas == null) ordenFlechas = OrdenFlechas.DISTANCIA;
        if (modoHaces == null) modoHaces = ModoHaces.VARIADOS;
        maxHaces = Math.max(1, Math.min(200, maxHaces));
        margenJustoSegundos = Math.max(0, Math.min(300, margenJustoSegundos));
        int activos = 0;
        for (Map.Entry<String, Boolean> e : objetos.entrySet()) {
            if (Boolean.TRUE.equals(e.getValue())) {
                activos++;
                if (activos > MAX_TIPOS) {
                    e.setValue(false);
                }
            }
        }
    }

    public synchronized boolean activo(String id) {
        return Boolean.TRUE.equals(objetos.get(id));
    }

    public synchronized List<String> listaActivos() {
        List<String> r = new ArrayList<>();
        for (Map.Entry<String, Boolean> e : objetos.entrySet()) {
            if (Boolean.TRUE.equals(e.getValue())) r.add(e.getKey());
        }
        return r;
    }

    /** Activa un tipo. Devuelve false si ya hay 6 activos (y este no lo estaba). */
    public synchronized boolean activar(String id) {
        if (activo(id)) return true;
        if (listaActivos().size() >= MAX_TIPOS) return false;
        objetos.put(id, true);
        return true;
    }

    public synchronized void quitar(String id) {
        objetos.remove(id);
    }
}
