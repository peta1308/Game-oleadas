package org.example.entities.enemies;

import org.example.entities.Jugador;
import org.example.entities.collectibles.PowerUp;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import javax.imageio.ImageIO;

/**
 * EnemigoS (Enemigo Escudo / Shield Enemy):
 * Un enemigo acorazado que se mueve lentamente pero posee una gran cantidad de vida.
 * Su mecánica principal es un escudo frontal que activa periódicamente, 
 * reduciendo drásticamente el daño recibido.
 */
public class EnemigoS extends Enemigo {

    private boolean escudoActivo = false;
    private long ultimoCambioEscudo = 0;
    private final int DURACION_ESCUDO = 3000; // 3 segundos activo
    private final int COOLDOWN_ESCUDO = 2000; // 2 segundos desactivado
    private float animEscudo = 0;

    public EnemigoS() {
        super();
        // Cargar sprites específicos (pueden ser variaciones de los existentes o nuevos)
        cargarSprites("enemiwd", "enemiwd", 3, "walk", true);
        cargarSprites("enemiwz", "enemiwz", 3, "walk", false);
        cargarSprites("enemidd", "enemidd", 3, "dano", true);
        cargarSprites("enemidz", "enemidz", 3, "dano", false);
    }

    @Override
    public void reset(int x, int y, int ronda, ArrayList<Enemigo> enemigos, ArrayList<PowerUp> powers, Jugador jugador) {
        super.reset(x, y, ronda, enemigos, powers, jugador);
        
        // El enemigo aparece únicamente desde la ronda 10 en adelante
        if (ronda < 10) {
            this.activo = false;
            return;
        }

        // Estadísticas de Tanque
        this.vida = 100 + (ronda * 20);
        this.velocidad = 30 + (ronda * 2); // Muy lento
        setDanio(8); // Daño considerable si logra acercarse
        this.ancho = 35;
        this.alto = 45;
        this.spriteAncho = 70;
        this.spriteAlto = 70;
        
        this.escudoActivo = false;
        this.ultimoCambioEscudo = System.currentTimeMillis();
    }

    @Override
    public void seguirJugador(Jugador jugador, double deltaTime) {
        if (!activo || jugador == null) return;

        long now = System.currentTimeMillis();
        long tiempoTranscurrido = now - ultimoCambioEscudo;

        // Lógica de alternancia del escudo
        if (escudoActivo) {
            if (tiempoTranscurrido > DURACION_ESCUDO) {
                escudoActivo = false;
                ultimoCambioEscudo = now;
            }
        } else {
            if (tiempoTranscurrido > COOLDOWN_ESCUDO) {
                escudoActivo = true;
                ultimoCambioEscudo = now;
            }
        }

        super.seguirJugador(jugador, deltaTime);
        
        if (escudoActivo) {
            animEscudo += deltaTime * 10;
        }
    }

    @Override
    public void recibirDanio(double cantidad) {
        // Si el escudo está activo, reduce el daño en un 75%
        if (escudoActivo) {
            cantidad *= 0.25;
            // Partículas de chispas azules al golpear el escudo
            if (getParticleSystem() != null) {
                getParticleSystem().addParticles(5, getX(), getY(), 1.0, 50, 200, 4, Color.CYAN);
            }
        }
        super.recibirDanio(cantidad);
    }

    @Override
    public void drawEnemigo(Graphics g) {
        if (!activo) return;

        // Dibujar el cuerpo base usando la lógica de Enemigo
        super.drawEnemigo(g);

        // Dibujar el efecto visual del escudo
        if (escudoActivo) {
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int cx = getX();
            int cy = getY();
            
            // Efecto de pulso en el escudo
            float pulso = (float) Math.abs(Math.sin(animEscudo)) * 5;
            int radioEscudo = (int) (ancho + 15 + pulso);

            // Dibujar arco de energía frontal
            g2d.setStroke(new BasicStroke(3.0f));
            g2d.setColor(new Color(0, 255, 255, 150));

            // El escudo siempre mira hacia donde se mueve el enemigo
            int startAngle = mirandoDerecha ? -60 : 120;
            g2d.drawArc(cx - radioEscudo / 2, cy - radioEscudo / 2, radioEscudo, radioEscudo, startAngle, 120);

            // Brillo interno del escudo
            g2d.setColor(new Color(0, 255, 255, 40));
            g2d.fillArc(cx - radioEscudo / 2, cy - radioEscudo / 2, radioEscudo, radioEscudo, startAngle, 120);

            g2d.dispose();
        }
    }

    @Override
    public void cargarSprites(String rutaBase, String nombre, int cantidad, String tipo, boolean derecha) {
        BufferedImage[] destino = new BufferedImage[cantidad];
        for (int i = 0; i < cantidad; i++) {
            try {
                String archivo = rutaBase + "/" + nombre + (i + 1) + ".png";
                destino[i] = ImageIO.read(getClass().getClassLoader().getResource(archivo));
            } catch (IOException | NullPointerException e) {
                // Fallback a sprites por defecto si no existen específicos para el tanque
                try {
                    destino[i] = ImageIO.read(getClass().getClassLoader().getResource("enemiwd/enemiwd1.png"));
                } catch (Exception ignored) {}
            }
        }

        if (tipo.equals("walk")) {
            if (derecha) spritesCaminarDerecha = destino;
            else spritesCaminarIzquierda = destino;
        } else if (tipo.equals("dano")) {
            if (derecha) spritesDanoDerecha = destino;
            else spritesDanoIzquierda = destino;
        }
    }
}
