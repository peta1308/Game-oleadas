package org.example.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

import javax.swing.ImageIcon;

import java.awt.Image;

public class TrophyManager {

    /* ---------- archivo de persistencia ---------- */
    private static final Path FILE = Paths.get("stats.txt");

    /* ---------- stats ---------- */
    private int maxRonda = 0;
    private int enemigosTotales = 0;

    /* ---------- trofeos ---------- */
    private final Set<String> trofeosDesbloqueados = new HashSet<>();

    /* ---------- popup ---------- */
    private final Map<String, Image> iconoTrofeos = new HashMap<>();

    private Image iconoUltimoTrofeo = null;

    private String ultimoTrofeo = null;
    private long tiempoTrofeoMs = 0;
    private static final int DURACION_POPUP = 2000; // 2 segundos
    private static final int DURACION_ENTRADA = 300; // 0.3 segundos para entrada
    private static final int DURACION_SALIDA = 300; // 0.3 segundos para salida

    /* ============================================================= */
    public TrophyManager() {
        cargar();
    }

    /* ---------------- registrar stats ---------------- */
    public void registrarRonda(int ronda) {
        if (ronda > maxRonda) {
            maxRonda = ronda;
            comprobarTrofeosRonda();
            guardar();
        }
    }

    public void registrarEnemigosEliminados(int cantidad) {
        if (cantidad <= 0)
            return;
        enemigosTotales += cantidad;
        comprobarTrofeosEnemigos();
        guardar();
    }

    /* ---------------- comprobar trofeos ---------------- */
    private void comprobarTrofeosRonda() {
        concederSiCorresponde("ronda_5", 5, "¡Principiante! Llegaste a la ronda 5");
        concederSiCorresponde("ronda_20", 20, "¡Sobreviviente! Ronda 20");
        concederSiCorresponde("ronda_50", 50, "¡Veterano! Ronda 50");
        concederSiCorresponde("ronda_200", 200, "¡Leyenda! Ronda 200");
    }

    private void comprobarTrofeosEnemigos() {
        concederSiCorresponde("kills_100", 100, "¡Cazador! 100 enemigos abatidos");
        concederSiCorresponde("kills_500", 500, "¡Asesino nato! 500 enemigos");
        concederSiCorresponde("kills_1000", 1000, "¡Exterminador! 1000 enemigos");
        concederSiCorresponde("kills_10000", 10000, "¡Sin Chamba! 10000 enemigos");
        concederSiCorresponde("kills_50000", 50000, "Purificador! 50000 enemigos");
    }

    /* ---------------- conceder trofeo ---------------- */
    private void concederSiCorresponde(String id, int umbral, String mensaje) {
        if (trofeosDesbloqueados.contains(id))
            return;

        boolean desbloquear = id.startsWith("ronda_")
                ? maxRonda >= umbral
                : enemigosTotales >= umbral;

        if (desbloquear) {
            trofeosDesbloqueados.add(id);

            /* -------- datos para popup -------- */
            ultimoTrofeo = mensaje;
            tiempoTrofeoMs = System.currentTimeMillis();
            iconoUltimoTrofeo = iconoTrofeos.get(id);

        }
    }

    /* ============================================================= */
    /* PERSISTENCIA */
    /* ============================================================= */
    /* ---------- detalles trofeos ---------- */
    private final Map<String, String> trophyTitles = new HashMap<>();

    {
        trophyTitles.put("ronda_5", "¡Principiante! Llegaste a la ronda 5");
        trophyTitles.put("ronda_20", "¡Sobreviviente! Ronda 20");
        trophyTitles.put("ronda_50", "¡Veterano! Ronda 50");
        trophyTitles.put("ronda_200", "¡Leyenda! Ronda 200");
        trophyTitles.put("kills_100", "¡Cazador! 100 enemigos abatidos");
        trophyTitles.put("kills_500", "¡Asesino nato! 500 enemigos");
        trophyTitles.put("kills_1000", "¡Exterminador! 1000 enemigos");
        trophyTitles.put("kills_10000", "¡Sin Chamba! 10000 enemigos");
        trophyTitles.put("kills_50000", "Purificador! 50000 enemigos");
        trophyTitles.put("inmortal", "¡Inmortal! Ronda 10: Cero curaciones");
        trophyTitles.put("creper", "¿Are you creper?");
        trophyTitles.put("de_un_hilo", "¡De un hilo! con 10 de vida pasa la ronda");
        
    }

    private void cargar() {
        // Cargar iconos
        String[] ids = { "ronda_5", "ronda_20", "ronda_50", "ronda_200", "kills_100", "kills_500", "kills_1000",
                "kills_10000", "kills_50000", "inmortal", "creper", "de_un_hilo" };

        for (String id : ids) {
            try {
                java.net.URL url = getClass().getResource("/trophys/" + id + ".png");
                if (url != null) {
                    Image img = new ImageIcon(url).getImage();
                    iconoTrofeos.put(id, img);
                }
            } catch (Exception e) {
                System.err.println("Error cargando icono de trofeo " + id + ": " + e.getMessage());
            }
        }

        // Cargar persistencia
        if (!Files.exists(FILE))
            return;

        try {
            List<String> lines = Files.readAllLines(FILE, StandardCharsets.UTF_8);
            for (String line : lines) {
                if (line.startsWith("maxRonda=")) {
                    try {
                        maxRonda = Integer.parseInt(line.split("=")[1]);
                    } catch (Exception ignored) {
                    }
                } else if (line.startsWith("killsTotal=")) {
                    try {
                        enemigosTotales = Integer.parseInt(line.split("=")[1]);
                    } catch (Exception ignored) {
                    }
                } else if (line.startsWith("trofeo=")) {
                    String t = line.split("=")[1];
                    trofeosDesbloqueados.add(t);
                }
            }
        } catch (IOException e) {
            System.err.println("Error leyendo stats.txt: " + e.getMessage());
        }
    }

    public String getTituloTrofeo(String id) {
        return trophyTitles.getOrDefault(id, id);
    }

    public String[] getAllTrophyIds() {
        return new String[] { "ronda_5", "ronda_20", "ronda_50", "ronda_200", "kills_100", "kills_500", "kills_1000",
                "kills_10000", "kills_50000", "creper", "inmortal", "de_un_hilo" };
    }

    private void guardar() {
        try {
            List<String> out = new ArrayList<>();
            out.add("maxRonda=" + maxRonda);
            out.add("killsTotal=" + enemigosTotales);
            for (String id : trofeosDesbloqueados)
                out.add("trofeo=" + id);

            Files.write(FILE, out, StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            System.err.println("Error guardando stats.txt: " + e.getMessage());
        }
    }

    /* ============================================================= */
    /* GETTERS PARA RENDER */
    /* ============================================================= */
    public String getUltimoTrofeo() {
        return ultimoTrofeo;
    }

    /** ¿Debe mostrarse el popup todavía? */
    public boolean debeMostrarPopup() {
        return ultimoTrofeo != null && System.currentTimeMillis() - tiempoTrofeoMs < DURACION_POPUP;
    }

    /* stats opcionales */
    public int getMaxRonda() {
        return maxRonda;
    }

    public int getTotalKills() {
        return enemigosTotales;
    }

    public void desbloquearTrofeo(String id) {
        // Desbloqueo manual para trofeos especiales
        String titulo = trophyTitles.get(id);
        if (titulo == null)
            titulo = "Trofeo desbloqueado";
        concederSiCorresponde(id, 0, titulo); // Umbral 0 porque ya validamos fuera
    }

    public Set<String> getTrofeosDesbloqueados() {
        return trofeosDesbloqueados;
    }

    public Image getIconoUltimoTrofeo() {
        return iconoUltimoTrofeo;
    }

    /* ============================================================= */
    /* MÉTODOS PARA ANIMACIÓN DEL POPUP */
    /* ============================================================= */

    /**
     * Retorna el tiempo transcurrido desde que se mostró el popup en milisegundos
     */
    public long getTiempoTranscurrido() {
        if (ultimoTrofeo == null)
            return 0;
        return System.currentTimeMillis() - tiempoTrofeoMs;
    }

    /** Retorna el progreso de la animación (0.0 a 1.0) */
    public double getProgresoAnimacion() {
        long tiempo = getTiempoTranscurrido();
        if (tiempo >= DURACION_POPUP)
            return 1.0;
        return (double) tiempo / DURACION_POPUP;
    }

    /** Retorna la fase actual de la animación: "entrada", "idle", o "salida" */
    public String getFaseAnimacion() {
        long tiempo = getTiempoTranscurrido();
        if (tiempo < DURACION_ENTRADA)
            return "entrada";
        if (tiempo < DURACION_POPUP - DURACION_SALIDA)
            return "idle";
        return "salida";
    }

    /** Retorna el progreso de la fase actual (0.0 a 1.0) */
    public double getProgresoFase() {
        long tiempo = getTiempoTranscurrido();
        String fase = getFaseAnimacion();

        if (fase.equals("entrada")) {
            return (double) tiempo / DURACION_ENTRADA;
        } else if (fase.equals("salida")) {
            long tiempoSalida = tiempo - (DURACION_POPUP - DURACION_SALIDA);
            return (double) tiempoSalida / DURACION_SALIDA;
        }
        return 1.0; // idle siempre al 100%
    }

}
