package org.example.entities;

import org.example.entities.collectibles.PowerUp;
import org.example.entities.weapons.Arma;
import org.example.core.GameLoop;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Random;

/**
 * Clase CajaMisteriosa: Una entidad coleccionable especial que otorga recompensas aleatorias
 * de alto valor (Armas raras, grandes sumas de monedas o Power-Ups).
 */
public class CajaMisteriosa extends Entidad {

    private int ancho = 40, alto = 40;
    private BufferedImage[] spritesCaja;
    private int frameActual = 0;
    private int frameTimer = 0;
    private final int frameDelay = 15;
    
    private boolean abierta = false;
    private final long tiempoCreacion;
    private static final long DURACION_VIDA_MS = 15_000; // Dura 15 segundos en el mapa
    
    private final Random random = new Random();

    public CajaMisteriosa(int x, int y) {
        super(x, y);
        this.tiempoCreacion = System.currentTimeMillis();
        cargarSprites("powerups/caja", "box", 4);
    }

    private void cargarSprites(String rutaBase, String nombreAnim, int cantidad) {
        spritesCaja = new BufferedImage[cantidad];
        for (int i = 0; i < cantidad; i++) {
            try {
                String path = rutaBase + "/" + nombreAnim + (i + 1) + ".png";
                var resource = getClass().getClassLoader().getResource(path);
                if (resource != null) {
                    spritesCaja[i] = ImageIO.read(resource);
                }
            } catch (IOException e) {
                System.err.println("Error cargando sprite de CajaMisteriosa: " + e.getMessage());
            }
        }
    }

    public void actualizar(double deltaTime) {
        // Animación de levitación o brillo
        frameTimer++;
        if (frameTimer >= frameDelay) {
            frameTimer = 0;
            if (spritesCaja != null && spritesCaja.length > 0) {
                frameActual = (frameActual + 1) % spritesCaja.length;
            }
        }
    }

    public void dibujar(Graphics2D g2d) {
        if (abierta) return;

        // Efecto de brillo exterior
        float pulse = (float) (Math.sin(System.currentTimeMillis() * 0.005) * 5);
        g2d.setColor(new Color(255, 215, 0, 100));
        g2d.fillOval(x - (int)pulse/2, y - (int)pulse/2, ancho + (int)pulse, alto + (int)pulse);

        if (spritesCaja != null && spritesCaja[frameActual] != null) {
            g2d.drawImage(spritesCaja[frameActual], x, y, ancho, alto, null);
        } else {
            g2d.setColor(Color.MAGENTA);
            g2d.fillRect(x, y, ancho, alto);
            g2d.setColor(Color.WHITE);
            g2d.drawString("?", x + 15, y + 25);
        }
    }

    public boolean colisionaCon(Jugador jugador) {
        return !abierta && 
               x < jugador.getX() + jugador.getAncho() &&
               x + ancho > jugador.getX() &&
               y < jugador.getY() + jugador.getAlto() &&
               y + alto > jugador.getY();
    }

    /**
     * Lógica de apertura: Otorga una recompensa aleatoria al jugador.
     */
    public void abrir(Jugador jugador, GameLoop gameLoop) {
        if (abierta) return;
        abierta = true;

        // Efecto de partículas al abrir
        if (gameLoop.render.getParticleSystem() != null) {
            gameLoop.render.getParticleSystem().addParticles(25, x + ancho/2, y + alto/2, 2.0, 80, 800, 8, Color.YELLOW);
        }

        int suerte = random.nextInt(100);

        if (suerte < 20) {
            // 20% Probabilidad: Arma de alto nivel
            String[] armasRaras = {"lanzallamas", "nova", "escopeta"};
            String tipo = armasRaras[random.nextInt(armasRaras.length)];
            Arma nueva = new Arma(tipo);
            nueva.setNivel(2);
            if (!jugador.agregarArma(nueva)) {
                // Si el inventario está lleno, damos monedas compensatorias
                jugador.obtenerMoneda(500);
                gameLoop.render.mostrarMensaje("¡CAJA: +500 MONEDAS!", 2000);
            } else {
                gameLoop.render.mostrarMensaje("¡CAJA: " + tipo.toUpperCase() + " NIVEL 2!", 2000);
            }
        } else if (suerte < 60) {
            // 40% Probabilidad: Gran cantidad de monedas
            int botin = 300 + random.nextInt(701);
            jugador.obtenerMoneda(botin);
            gameLoop.render.mostrarMensaje("¡BOTÍN DE CAJA: +" + botin + " MONEDAS!", 2000);
        } else {
            // 40% Probabilidad: PowerUp instantáneo
            String[] tipos = {"cabum", "Maxvida", "sale"};
            String tipoPower = tipos[random.nextInt(tipos.length)];
            gameLoop.powerUps.add(new PowerUp(x, y, tipoPower));
            gameLoop.render.mostrarMensaje("¡CAJA: POWER-UP GENERADO!", 2000);
        }
    }

    public boolean estaExpirada() {
        return !abierta && (System.currentTimeMillis() - tiempoCreacion >= DURACION_VIDA_MS);
    }

    public boolean isAbierta() {
        return abierta;
    }
}