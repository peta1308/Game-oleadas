package org.example.util;

import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;
import java.util.HashMap;
import java.util.Map;

public class SkinRegistry {

    public static class SkinData {
        public String name;
        public String idlePath;
        public String walkPath;
        public String walkLeftPath; // Can be null if we just flip walkPath
        public String damagePath;

        // Prefijos de archivo dentro de la carpeta
        public String idlePrefix;
        public String walkPrefix;
        public String walkLeftPrefix;
        public String damagePrefix;

        public int idleFrames;
        public int walkFrames;
        public int damageFrames;

        public SkinData(String name,
                String idlePath, String idlePrefix, int idleFrames,
                String walkPath, String walkPrefix, int walkFrames,
                String walkLeftPath, String walkLeftPrefix,
                String damagePath, String damagePrefix, int damageFrames) {
            this.name = name;
            this.idlePath = idlePath;
            this.idlePrefix = idlePrefix;
            this.idleFrames = idleFrames;
            this.walkPath = walkPath;
            this.walkPrefix = walkPrefix;
            this.walkFrames = walkFrames;
            this.walkLeftPath = walkLeftPath;
            this.walkLeftPrefix = walkLeftPrefix;
            this.damagePath = damagePath;
            this.damagePrefix = damagePrefix;
            this.damageFrames = damageFrames;
        }
    }

    private static final Map<String, SkinData> skins = new HashMap<>();

    static {
        // Registrar skins disponibles
        registrarSkin(new SkinData("Patricio", "patricioqui", "patricioq", 8, "patriciowalk", "patricw", 4,
                "patriciowz", "patricwz", "patriciodamagee", "patricd", 5));

        // Setup temporal para Steve (usando placeholder o mismos de patricio si no
        // existen para evitar crash,
        // pero idealmente apuntando a sus carpetas reales. Si fallan, el loader debe
        // manejarlo).
        registrarSkin(new SkinData("Steve",
                "steve", "steve", 1, // Carpeta 'steve', Prefijo 'steve', busca 'steve1.png'
                "steve", "steve", 1, // Usamos lo mismo para caminar
                null, null,
                "steve", "steve", 1)); // Usamos lo mismo para daño
    }

    public static void registrarSkin(SkinData data) {
        skins.put(data.name.toLowerCase(), data);
    }

    public static SkinData getSkinData(String name) {
        return skins.getOrDefault(name.toLowerCase(), skins.get("patricio"));
    }

    public static String[] getAvailableSkins() {
        return skins.keySet().toArray(new String[0]);
    }

    // Método utilitario para cargar sprites
    public static BufferedImage[] cargarSprites(String folder, String prefix, int count) {
        if (folder == null || prefix == null || count <= 0)
            return new BufferedImage[0];

        BufferedImage[] sprites = new BufferedImage[count];
        boolean error = false;

        for (int i = 0; i < count; i++) {
            try {
                String path = "/" + folder + "/" + prefix + (i + 1) + ".png";
                java.net.URL url = SkinRegistry.class.getResource(path);
                if (url != null) {
                    sprites[i] = ImageIO.read(url);
                } else {
                    // System.err.println("Sprite no encontrado: " + path);
                    error = true;
                }
            } catch (IOException e) {
                error = true;
            }
        }

        // Fallback: Si no se encontró nada, retornar array vacío o null seguro
        // Para evitar crash, mejor devolver array de 1 con imagen vacia si todo falla,
        // o null y que Jugador maneje.
        if (error && (sprites[0] == null)) {
            return new BufferedImage[0];
        }

        return sprites;
    }
}
