package org.example.entities.enemies;

import org.example.entities.Jugador;
import org.example.entities.collectibles.PowerUp;
import java.awt.*;
import java.io.IOException;
import java.util.ArrayList;
import java.awt.image.BufferedImage;

import javax.imageio.ImageIO;

/**
 * Enemigo Vampiro: Drena vida del jugador cuando está en un radio cercano
 * y se cura a sí mismo proporcionalmente al daño infligido.
 */
public class EnemigoV extends Enemigo {

    private final int RANGO_SUCCION = 130;
    private final int DANO_SUCCION = 1;
    private long ultimoDrenaje = 0;
    private final int INTERVALO_DRENAJE = 1000; // ms (Ajustado a 1000ms para robar 1 HP cada segundo)
    private float auraAnim = 0;

    public EnemigoV() {
        super();
        
        // Usamos los sprites base del enemigo volador por defecto
        cargarSprites("enemiv","envdz",3,"dano", false);
        cargarSprites("enemiv","envdz",3,"dano", true);

        cargarSprites("enemiv","envwd",3,"walk", true);
        cargarSprites("enemiv","envwd",3,"walk", false);
    }

    @Override
    public void reset(int x, int y, int ronda, ArrayList<Enemigo> enemigos, ArrayList<PowerUp> powers, Jugador jugador) {
        super.reset(x, y, ronda, enemigos, powers, jugador);
        // Tiene más vida que un enemigo normal pero es ligeramente más lento
        setVida(50 + (ronda * 12));
        this.velocidad = 130 + (ronda * 3);
        setDanio(4);
        this.ultimoDrenaje = System.currentTimeMillis();
    }

    @Override
    public void seguirJugador(Jugador jugador, double deltaTime) {
        if (!activo || jugador == null) return;

        double dx = jugador.getX() - getX();
        double dy = jugador.getY() - getY();
        double distancia = Math.hypot(dx, dy);

        // Mecánica de Sifón de Vida
        if (distancia < RANGO_SUCCION) {
            long now = System.currentTimeMillis();
            if (now - ultimoDrenaje > INTERVALO_DRENAJE) {
                jugador.recibirDanio(DANO_SUCCION);
                
                // Se cura a sí mismo (sin sobrepasar un límite razonable)
                if (this.vida < 200) {
                    this.vida += 2;
                }
                
                // Efecto visual: Partículas de sangre hacia el enemigo
                if (getParticleSystem() != null) {
                    getParticleSystem().addParticles(2, jugador.getX(), jugador.getY(), 1.0, 40, 300, 4, Color.RED);
                }
                
                ultimoDrenaje = now;
            }
        }

        super.seguirJugador(jugador, deltaTime);
        
        // Animación del aura
        auraAnim += deltaTime * 5;
    }


    @Override
    public void cargarSprites(String rutaBase, String nombre, int cantidad, String tipo, boolean derecha) {
        BufferedImage[] destino = new BufferedImage[cantidad];
        for (int i = 0; i < cantidad; i++) {
            try {
                String archivo = rutaBase + "/" + nombre + (i + 1) + ".png";
                destino[i] = ImageIO.read(getClass().getClassLoader().getResource(archivo));
            } catch (IOException e) {
                System.err.println("Error al cargar sprite: " + e.getMessage());
            }
        }

        if (tipo.equals("walk")) {
            if (derecha)
                spritesCaminarDerecha = destino;
            else
                spritesCaminarIzquierda = destino;
        } else if (tipo.equals("dano")) {
            if (derecha)
                spritesDanoDerecha = destino;
            else
                spritesDanoIzquierda = destino;
        }
    }

    @Override
    public void drawEnemigo(Graphics g) {
        if (!activo) return;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int cx = getX() + getAncho() / 2;
        int cy = getY() + getAlto() / 2;

        // Dibujar aura de succión si el jugador está cerca
        if (jugador != null) {
            double dist = Math.hypot(jugador.getX() - getX(), jugador.getY() - getY());
            if (dist < RANGO_SUCCION) {
                float pulse = (float) (Math.sin(auraAnim) * 10);
                int r = (int) (RANGO_SUCCION + pulse);
                
                // Gradiente radial para el aura
                RadialGradientPaint p = new RadialGradientPaint(cx, cy, r, 
                    new float[]{0.0f, 0.8f, 1.0f}, 
                    new Color[]{new Color(200, 0, 0, 60), new Color(100, 0, 0, 20), new Color(50, 0, 0, 0)});
                
                g2.setPaint(p);
                g2.fillOval(cx - r, cy - r, r * 2, r * 2);
                
                // Dibujar hilos de energía
                g2.setColor(new Color(255, 50, 50, 100));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawLine(cx, cy, jugador.getX() + jugador.getAncho()/2, jugador.getY() + jugador.getAlto()/2);
            }
        }

        g2.dispose();
        
        // Llamar al dibujo base (sprite y barra de vida)
        super.drawEnemigo(g);
    }
}