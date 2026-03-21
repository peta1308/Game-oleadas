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
    private boolean ondaActiva = true;
    private float radioOnda = 0f;
    private static final float MAX_RADIO_ONDA = 2900f; // más grande para que se vea desde lejos
    private static final float VELOCIDAD_ONDA = 1f;
    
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
    
        // Animación sprite
        frameTimer++;
        if (frameTimer >= frameDelay) {
            frameTimer = 0;
            if (spritesCaja != null && spritesCaja.length > 0)
                frameActual = (frameActual + 1) % spritesCaja.length;
        }

        // Onda de aparición - solo una vez
        if (ondaActiva) {
            radioOnda += VELOCIDAD_ONDA;
            if (radioOnda >= MAX_RADIO_ONDA) {
                ondaActiva = false; // se apaga para siempre
            }
        }
    }

    public void dibujar(Graphics2D g2d) {
        if (abierta) return;

        int cx = x + ancho / 2;
        int cy = y + alto / 2;

        if (ondaActiva) {
            float alphaDesfasado = 1.0f - (radioOnda / MAX_RADIO_ONDA);
            int alpha = (int)(alphaDesfasado * 255); // más visible al inicio
            if (alpha > 0) {
                g2d.setColor(new Color(255, 215, 0, alpha));
                g2d.setStroke(new BasicStroke(5f)); // más gruesa para verse desde lejos
                g2d.drawOval(
                    (int)(cx - radioOnda),
                    (int)(cy - radioOnda),
                    (int)(radioOnda * 2),
                    (int)(radioOnda * 2)
                );
            }
        }

        // Efecto de brillo exterior existente
        float pulse = (float)(Math.sin(System.currentTimeMillis() * 0.005) * 5);
        g2d.setColor(new Color(255, 215, 0, 100));
        g2d.fillOval(x - (int)pulse/2, y - (int)pulse/2, ancho + (int)pulse, alto + (int)pulse);

        // Sprite o fallback
        if (spritesCaja != null && spritesCaja[frameActual] != null) {
            g2d.drawImage(spritesCaja[frameActual], x, y, ancho, alto, null);
        } else {
            g2d.setColor(Color.MAGENTA);
            g2d.fillRect(x, y, ancho, alto);
            g2d.setColor(Color.WHITE);
            g2d.drawString("?", x + 15, y + 25);
        }

        // Resetear stroke para no afectar otros dibujos
        g2d.setStroke(new BasicStroke(1f));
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

        if (jugador.getMonedas() < 50) {
            gameLoop.render.mostrarMensaje("¡Necesitas 50 monedas!", 1500); // ← gameLoop no gameloop
            return;
        }
        abierta = true;
        jugador.restarMonedas(50);

        if (gameLoop.render.getParticleSystem() != null) {
            gameLoop.render.getParticleSystem().addParticles(25, x + ancho/2, y + alto/2, 2.0, 80, 800, 8, Color.cyan);
        }

        // 1% probabilidad: pistola → nivel 4 + agujero negro
        if (random.nextInt(100) < 100) {
            Arma[] inventario = jugador.getInventario();
            for (Arma arma : inventario) {
                if (arma != null && arma.getTipo().equalsIgnoreCase("pistola")) {
                    arma.setNivel(4);
                    arma.setDisparaAgujeroNegro(true);
                    arma.aumentarDanio(50);
                    gameLoop.render.mostrarMensaje(" PISTOLA AGUJERO NEGRO NIVEL 4 ", 3000);
                    return;
                }
            }
        }

        int suerte = random.nextInt(100);

        if (suerte < 60) {
            String[] armasRaras = {"lanzallamas", "nova", "escopeta"};
            String tipo = armasRaras[random.nextInt(armasRaras.length)];
            Arma nueva = new Arma(tipo);
            int nivelAleatorio = 1 + random.nextInt(4);
            nueva.setNivel(nivelAleatorio);
            if (!jugador.agregarArma(nueva)) {
                jugador.obtenerMoneda(500);
                gameLoop.render.mostrarMensaje("¡CAJA: +500 MONEDAS!", 2000);
            } else {
                gameLoop.render.mostrarMensaje("¡CAJA: " + tipo.toUpperCase() + " NIVEL " + nivelAleatorio + "!", 2000); // ← nivel correcto
            }
        } else if (suerte < 80) {
            int botin = 300 + random.nextInt(701);
            jugador.obtenerMoneda(botin);
            gameLoop.render.mostrarMensaje("¡BOTÍN DE CAJA: +" + botin + " MONEDAS!", 2000);
        } else {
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

    public int getX(){return x;}
    public int getY(){return y;}
}