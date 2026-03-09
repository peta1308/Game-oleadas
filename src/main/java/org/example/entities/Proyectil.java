package org.example.entities;

import org.example.entities.weapons.Arma;
import org.example.entities.enemies.Enemigo;
import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;
import java.util.Random;

public class Proyectil {

    // Posición en double para movimiento suave
    private double x, y;
    private double vx, vy;
    private int ancho = 5, alto = 5;
    public int spriteAncho = 120;
    public int spriteAlto = 120;

    // velocidad en píxeles/segundo
    private double velocidad = 1000.0;
    private int danio;

    private boolean esAgujeroNegro = false;
    private boolean esExplosivo = false;

    private int radioAtraccion = 150;
    private int radioExplosion = 200;

    private Arma arma;
    private String tipo = "";

    // Sprites lanzallamas compartidos
    private static BufferedImage[] sharedSpritesUp;
    private static BufferedImage[] sharedSpritesDown;
    private static BufferedImage[] sharedSpritesLeft;
    private static BufferedImage[] sharedSpritesRight;

    private BufferedImage[] spritesLanzallamasActual;
    private int frameLanzallamas = 0;
    // animación basada en tiempo (segundos)
    private double lanzFrameAcc = 0.0;
    private final double lanzFrameInterval = 0.08;

    private long tiempoCreacion;
    private long tiempoVidaMaxima = 5000;

    private BufferedImage[] spritesSuperNova;
    private BufferedImage[] spritesExplo;
    private int frameActual = 0;
    private Timer novaTimer;
    private int tiempoEntreFramesSupernova = 100;
    private int tiempoEntreFramesExplosion = 50;

    private boolean dañoActivo = true;

    private long duracionExplosion = 1000; // ms
    private long tiempoInicioExplosion = -1;
    private boolean yaExplotado = false;
    private boolean mostrandoExplosion = false;

    public final Random random = new Random();

    public Proyectil(int x, int y, int objetivoX, int objetivoY, Arma arma, String tipo) {
        this.x = x;
        this.y = y;
        this.arma = arma;
        this.danio = arma != null ? arma.getDanio() : 1;
        this.tipo = tipo != null ? tipo : "";

        if ("granada".equalsIgnoreCase(this.tipo)) {
            this.esExplosivo = true;
            this.velocidad = 250.0; // Más lenta
            this.radioExplosion = 150;
            this.duracionExplosion = 500;
            // Cargar sprites de explosión si no están cargados
            if (spritesExplo == null) {
                // Reusamos sprites de nova por ahora o cargamos unos específicos si existieran
                cargarSprites("estrella", 11, "nnova", true);
            }
        }

        double dx = objetivoX - x;
        double dy = objetivoY - y;
        double distancia = Math.hypot(dx, dy);
        if (distancia == 0) {
            dx = 1;
            dy = 0;
            distancia = 1;
        }

        double nx = dx / distancia;
        double ny = dy / distancia;
        this.vx = nx * velocidad;
        this.vy = ny * velocidad;

        String direccion;
        if (Math.abs(vx) > Math.abs(vy))
            direccion = vx > 0 ? "right" : "left";
        else
            direccion = vy > 0 ? "down" : "up";

        if ("lanzallamas".equalsIgnoreCase(this.tipo)) {
            cargarSpritesLanzallamas("proyectil", 3);
            asignarSpritesDireccion(direccion);
        }

        this.tiempoCreacion = System.currentTimeMillis();
    }

    public Proyectil(int x, int y, int objetivoX, int objetivoY, Arma arma, boolean esAgujeroNegro, String tipo) {
        this(x, y, objetivoX, objetivoY, arma, tipo);
        this.esAgujeroNegro = esAgujeroNegro;
        if (esAgujeroNegro) {
            this.tiempoVidaMaxima = 3000;
        }
    }

    public static void cargarSpritesLanzallamas(String rutaBase, int cantidadPorDir) {
        if (sharedSpritesUp == null) {
            sharedSpritesUp = cargarSpritesDireccion(rutaBase, "par", cantidadPorDir);
            sharedSpritesDown = cargarSpritesDireccion(rutaBase, "pab", cantidadPorDir);
            sharedSpritesLeft = cargarSpritesDireccion(rutaBase, "pz", cantidadPorDir);
            sharedSpritesRight = cargarSpritesDireccion(rutaBase, "pd", cantidadPorDir);
        }
    }

    private static BufferedImage[] cargarSpritesDireccion(String base, String dir, int cantidad) {
        BufferedImage[] sprites = new BufferedImage[cantidad];
        for (int i = 0; i < cantidad; i++) {
            try {
                java.net.URL url = Proyectil.class.getClassLoader().getResource(base + "/" + dir + (i + 1) + ".png");
                if (url != null)
                    sprites[i] = ImageIO.read(url);
                else
                    System.out.println("❌ Sprite no encontrado: " + base + "/" + dir + (i + 1));
            } catch (IOException | IllegalArgumentException e) {
                System.out.println("❌ No se pudo cargar sprite lanzallamas_" + dir + (i + 1) + " -> " + e.getMessage());
            }
        }
        return sprites;
    }

    public void asignarSpritesDireccion(String direccion) {
        if (direccion == null)
            return;
        switch (direccion.toLowerCase()) {
            case "up" -> spritesLanzallamasActual = sharedSpritesUp;
            case "down" -> spritesLanzallamasActual = sharedSpritesDown;
            case "left" -> spritesLanzallamasActual = sharedSpritesLeft;
            case "right" -> spritesLanzallamasActual = sharedSpritesRight;
            default -> spritesLanzallamasActual = sharedSpritesRight;
        }
    }

    public boolean colisionaCon(Enemigo e) {
        return (int) x < e.getX() + e.getAncho() &&
                (int) x + this.ancho > e.getX() &&
                (int) y < e.getY() + e.getAlto() &&
                (int) y + this.alto > e.getY();
    }

    public boolean verificarImpacto(List<Enemigo> enemigos, Jugador jugador) {
        if (yaExplotado)
            return false; // El daño se maneja en update si ya explotó

        // Para granada, si impacta, se activa la explosión
        if (esExplosivo) {
            for (Enemigo e : enemigos) {
                if (colisionaCon(e)) {
                    activarExplosion();
                    return false; // No eliminar todavía, esperar animación
                }
            }
            return false;
        }

        for (Enemigo e : enemigos) {
            if (colisionaCon(e)) {
                if ("lanzallamas".equalsIgnoreCase(tipo)) {
                    e.recibirDanio(arma != null ? arma.getDanioImpacto() : danio);
                    if (arma != null)
                        e.aplicarQuemadura(arma.getDuracionQuemaduraMs(), arma.getDanioQuemadura());
                } else {
                    e.recibirDanio(danio);
                }
                return true;
            }
        }
        return false;
    }

    private void activarExplosion() {
        if (yaExplotado)
            return;
        vx = 0;
        vy = 0;
        yaExplotado = true;
        mostrandoExplosion = true;
        tiempoInicioExplosion = System.currentTimeMillis();
        dañoActivo = true;
        estrellaAnimacion(true);
    }

    public void mover(List<Enemigo> enemigos, double deltaTime) {
        long tiempoActual = System.currentTimeMillis();

        if (esAgujeroNegro) {
            if ((Math.abs(vx) > 0.0001) || (Math.abs(vy) > 0.0001)) {
                x += vx * deltaTime;
                y += vy * deltaTime;
                for (Enemigo e : enemigos) {
                    if (colisionaCon(e)) {
                        vx = 0;
                        vy = 0;
                        estrellaAnimacion(false);
                        break;
                    }
                }
                return;
            }

            if (!yaExplotado && (tiempoActual - tiempoCreacion) < tiempoVidaMaxima) {
                for (Enemigo e : enemigos) {
                    if (!e.isActivo())
                        continue;
                    double dx = x - e.getX();
                    double dy = y - e.getY();
                    double distancia = Math.hypot(dx, dy);
                    if (distancia < radioAtraccion && distancia > 0.001) {
                        double fuerzaBase = 800;
                        double fuerza = fuerzaBase * (1.0 - distancia / radioAtraccion);
                        double ax = (dx / distancia) * fuerza * deltaTime;
                        double ay = (dy / distancia) * fuerza * deltaTime;
                        e.moverPor(ax, ay);
                    }
                }
            } else if (!yaExplotado) {
                yaExplotado = true;
                tiempoInicioExplosion = tiempoActual;
                frameActual = 0;
                if (novaTimer != null)
                    novaTimer.stop();
                estrellaAnimacion(true);
                mostrandoExplosion = true;
                dañoActivo = true;
            }

            if (yaExplotado && dañoActivo) {
                aplicarDanioExplosion(enemigos, tiempoActual);
            }
            return;
        }

        if (esExplosivo) {
            // Lógica Granada
            if (!yaExplotado) {
                x += vx * deltaTime;
                y += vy * deltaTime;

                // Explotar por tiempo si no impactó
                if (tiempoActual - tiempoCreacion > 1500) { // 1.5s fuse
                    activarExplosion();
                }
            } else {
                if (dañoActivo)
                    aplicarDanioExplosion(enemigos, tiempoActual);
            }
            return;
        }

        // Proyectil normal
        x += vx * deltaTime;
        y += vy * deltaTime;

        if ("lanzallamas".equalsIgnoreCase(tipo) && spritesLanzallamasActual != null
                && spritesLanzallamasActual.length > 0) {
            lanzFrameAcc += deltaTime;
            if (lanzFrameAcc >= lanzFrameInterval) {
                lanzFrameAcc -= lanzFrameInterval;
                frameLanzallamas = (frameLanzallamas + 1) % spritesLanzallamasActual.length;
            }
        }
    }

    private void aplicarDanioExplosion(List<Enemigo> enemigos, long tiempoActual) {
        if (tiempoInicioExplosion != -1 && (tiempoActual - tiempoInicioExplosion) < duracionExplosion) {
            for (Enemigo e : enemigos) {
                if (!e.isActivo())
                    continue;
                double dx = x - e.getX();
                double dy = y - e.getY();
                double distancia = Math.hypot(dx, dy);
                if (distancia < radioExplosion) {
                    double factor = 1.0 - (distancia / radioExplosion);
                    int dañoAplicado = Math.max(1, (int) Math.round(danio * factor));
                    e.recibirDanio(dañoAplicado);
                }
            }
        } else {
            dañoActivo = false;
            mostrandoExplosion = false;
            if (novaTimer != null)
                novaTimer.stop();
        }
    }

    public void dibujar(Graphics g) {
        Graphics2D g2d = (Graphics2D) g;
        long tiempoActual = System.currentTimeMillis();

        if ("lanzallamas".equalsIgnoreCase(tipo)) {
            if (spritesLanzallamasActual != null && spritesLanzallamasActual.length > 0) {
                BufferedImage sprite = spritesLanzallamasActual[Math.min(frameLanzallamas,
                        spritesLanzallamasActual.length - 1)];
                g2d.drawImage(sprite, (int) Math.round(x), (int) Math.round(y), null);
            } else {
                g2d.setColor(Color.ORANGE);
                g2d.fillOval((int) Math.round(x), (int) Math.round(y), ancho, alto);
            }
            return;
        }

        if (esAgujeroNegro || (esExplosivo && yaExplotado)) {
            if (mostrandoExplosion && tiempoInicioExplosion != -1
                    && (tiempoActual - tiempoInicioExplosion) < duracionExplosion) {
                if (spritesExplo != null && spritesExplo.length > 0) {
                    if (frameActual < spritesExplo.length) {
                        BufferedImage sprite = spritesExplo[Math.min(frameActual, spritesExplo.length - 1)];
                        g2d.drawImage(sprite, (int) Math.round(x) - spriteAncho / 2,
                                (int) Math.round(y) - spriteAlto / 2, spriteAncho, spriteAlto, null);
                    }
                } else {
                    g2d.setColor(new Color(255, 100, 0, 150));
                    g2d.fillOval((int) Math.round(x) - radioExplosion, (int) Math.round(y) - radioExplosion,
                            2 * radioExplosion, 2 * radioExplosion);
                }
            } else if (esAgujeroNegro && !yaExplotado) {
                // Dibujo fase atracción agujero negro
                g2d.setColor(new Color(255, 242, 148, 100));
                g2d.fillOval((int) Math.round(x) - radioAtraccion, (int) Math.round(y) - radioAtraccion,
                        2 * radioAtraccion, 2 * radioAtraccion);
                if (spritesSuperNova != null && spritesSuperNova.length > 0) {
                    BufferedImage sprite = spritesSuperNova[Math.min(frameActual, spritesSuperNova.length - 1)];
                    g2d.drawImage(sprite, (int) Math.round(x) - spriteAncho / 2, (int) Math.round(y) - spriteAlto / 2,
                            spriteAncho, spriteAlto, null);
                } else {
                    g2d.setColor(new Color(248, 231, 106));
                    g2d.fillOval((int) Math.round(x) - 15, (int) Math.round(y) - 15, 30, 30);
                }
            }
            return;
        }

        if (esExplosivo && !yaExplotado) {
            // Dibujar granada volando
            g2d.setColor(Color.GREEN.darker());
            g2d.fillOval((int) x, (int) y, 10, 10);
            return;
        }

        // proyectil normal
        g2d.setColor(Color.YELLOW);
        g2d.fillOval((int) Math.round(x), (int) Math.round(y), ancho, alto);
    }

    public void cargarSprites(String rutaBase, int cantidad, String nombreAnimacion, boolean esExplosion) {
        BufferedImage[] sprites = new BufferedImage[cantidad];
        for (int i = 0; i < cantidad; i++) {
            try {
                java.net.URL url = getClass().getClassLoader()
                        .getResource(rutaBase + "/" + nombreAnimacion + (i + 1) + ".png");
                if (url != null)
                    sprites[i] = ImageIO.read(url);
                else
                    System.out.println("❌ No se pudo cargar: " + rutaBase + "/" + nombreAnimacion + (i + 1) + ".png");
            } catch (IOException | IllegalArgumentException e) {
                System.out.println("❌ No se pudo cargar: " + rutaBase + "/" + nombreAnimacion + (i + 1) + ".png -> "
                        + e.getMessage());
            }
        }

        if (esExplosion)
            spritesExplo = sprites;
        else
            spritesSuperNova = sprites;
    }

    public void estrellaAnimacion(boolean esExplosion) {
        BufferedImage[] sprites = esExplosion ? spritesExplo : spritesSuperNova;
        if (sprites == null || sprites.length == 0)
            return;

        frameActual = 0;
        if (novaTimer != null && novaTimer.isRunning())
            novaTimer.stop();

        final BufferedImage[] frames = sprites;
        final boolean explosion = esExplosion;
        int delay = explosion ? tiempoEntreFramesExplosion : tiempoEntreFramesSupernova;

        novaTimer = new Timer(delay, (ActionEvent e) -> {
            frameActual++;
            if (frameActual >= frames.length) {
                if (explosion) {
                    novaTimer.stop();
                    mostrandoExplosion = false;
                } else {
                    frameActual = 0;
                }
            }
        });
        novaTimer.setRepeats(true);
        novaTimer.start();
    }

    public int getX() {
        return (int) Math.round(x);
    }

    public int getY() {
        return (int) Math.round(y);
    }

    public int getDanio() {
        return danio;
    }

    public boolean estaFinalizado() {
        if (esAgujeroNegro || esExplosivo) {
            return yaExplotado && !dañoActivo;
        }
        return false;
    }

    public void setAgujeroNegro(boolean valor) {
        this.esAgujeroNegro = valor;
    }

    public boolean esAgujeroNegro() {
        return esAgujeroNegro;
    }

    public boolean esExplosivo() {
        return esExplosivo;
    }

    public void setAncho(int ancho) {
        this.ancho = ancho;
    }

    public void setAlto(int alto) {
        this.alto = alto;
    }

}
