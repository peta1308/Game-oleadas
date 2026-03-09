package org.example.entities.enemies;

import org.example.entities.Jugador;
import org.example.entities.collectibles.PowerUp;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;

import javax.imageio.ImageIO;

/**
 * EnemigoG (Espectro): Un enemigo que puede volverse parcialmente invisible
 * y teletransportarse cerca del jugador periódicamente.
 */
public class EnemigoG extends Enemigo {

    private long ultimoTeleport = 0;
    private final int COOLDOWN_TELEPORT = 5000; // 5 segundos
    private float opacidad = 1.0f;
    private boolean faseEspectral = false;

    public EnemigoG() {
        super();
        
        cargarSprites("enemig","engwd", 6, "walk", true);
        cargarSprites("enemig","engwz", 6, "walk", false);

        cargarSprites("enemig","endd", 6, "dano", true);
        cargarSprites("enemig","endz", 6, "dano", false);
        
    }

    @Override
    public void reset(int x, int y, int ronda, ArrayList<Enemigo> enemigos, ArrayList<PowerUp> powers, Jugador jugador) {
        super.reset(x, y, ronda, enemigos, powers, jugador);
        // Menos vida que el promedio pero compensa con evasión y movilidad
        setVida(20 + (ronda * 8));
        this.velocidad = 160 + (ronda * 5);
        setDanio(4);
        this.ultimoTeleport = System.currentTimeMillis();
    }

    @Override
    public void seguirJugador(Jugador jugador, double deltaTime) {
        if (!activo || jugador == null) return;

        long now = System.currentTimeMillis();

        // Lógica de Teletransportación
        if (now - ultimoTeleport > COOLDOWN_TELEPORT) {
            ejecutarTeleport(jugador);
            ultimoTeleport = now;
        }

        // Lógica de Invisibilidad (Oscilación de opacidad mediante seno)
        opacidad = (float) (0.3f + 0.7f * Math.abs(Math.sin(now * 0.004)));
        faseEspectral = opacidad < 0.5f;

        super.seguirJugador(jugador, deltaTime);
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

    private void ejecutarTeleport(Jugador jugador) {
        // Partículas en la posición actual (efecto desvanecimiento)
        if (getParticleSystem() != null) {
            getParticleSystem().addParticles(12, getX(), getY(), 1.2, 40, 500, 6, new Color(150, 150, 255, 150));
        }

        // Calcular nueva posición aleatoria en un radio alrededor del jugador
        double angulo = Math.random() * Math.PI * 2;
        int radio = 120 + (int)(Math.random() * 80);
        int nuevoX = (int) (jugador.getX() + Math.cos(angulo) * radio);
        int nuevoY = (int) (jugador.getY() + Math.sin(angulo) * radio);

        // Actualizar posición (setX/setY actualizan también las variables double posX/posY)
        setX(nuevoX);
        setY(nuevoY);

        // Partículas en la nueva posición (efecto aparición)
        if (getParticleSystem() != null) {
            getParticleSystem().addParticles(12, getX(), getY(), 1.5, 60, 500, 8, Color.WHITE);
        }
    }

    @Override
    public void recibirDanio(double cantidad) {
        // En fase espectral tiene un 40% de probabilidad de esquivar el daño por completo
        if (faseEspectral && Math.random() < 0.4) {
            if (getParticleSystem() != null) {
                getParticleSystem().addParticles(5, getX(), getY(), 0.8, 20, 300, 4, Color.CYAN);
            }
            return;
        }
        super.recibirDanio(cantidad);
    }

    @Override
    public void drawEnemigo(Graphics g) {
        if (!activo) return;

        // 1. Preparamos el contexto gráfico (Copiado de la lógica de Juice)
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        // --- LÓGICA DE ANIMACIÓN (JUICE) ---
        double offsetBobbing = 0;
        double anguloTilt = 0;

        // Aplicamos el balanceo (Bobbing) - Como es un espectro, queda bien que flote siempre
        offsetBobbing = Math.sin(System.currentTimeMillis() * 0.012) * 6;

        if (estadoAnimacion == Estado.CAMINANDO) {
            // Inclinación lateral (Tilt)
            double simulacionVelX = mirandoDerecha ? 1 : -1;
            anguloTilt = Math.toRadians(simulacionVelX * 16);
        }

        // --- LÓGICA ESPECÍFICA DEL ESPECTRO ---
        
        // 2. Dibujar Sombra (Con la transparencia del espectro)
        int anchoSombra = (int) (ancho * 1.2);
        g2d.setColor(new Color(0, 0, 0, 30)); // Sombra más tenue para un fantasma
        g2d.fillOval(getX() - anchoSombra / 2, getY() + alto / 2 + 2, anchoSombra, 8);

        // 3. Aplicar Transparencia Dinámica del Espectro
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, opacidad));

        // 4. Dibujar Aura Espectral (También sigue el bobbing)
        if (faseEspectral) {
            g2d.setColor(new Color(100, 100, 255, 40));
            g2d.fillOval(getX() - 15 - ancho/2, (int)(getY() - 15 + offsetBobbing - alto/2), ancho + 30, alto + 30);
        }

        // 5. Aplicar Transformaciones al Cuerpo (Translate y Rotate)
        g2d.translate(getX(), getY() + offsetBobbing);
        g2d.rotate(anguloTilt);

        // 6. Dibujar el Sprite centrado
        BufferedImage[] frames = obtenerFramesActuales();
        if (frames != null && frames.length > 0) {
            BufferedImage img = frames[frameActual % frames.length];
            g2d.drawImage(img, -spriteAncho / 2, -spriteAlto / 2, spriteAncho, spriteAlto, null);
        }

        g2d.dispose();

        // 7. Dibujar Barra de Vida (Fuera del Graphics2D rotado para que sea legible)
        // Usamos el 'g' original para que la barra no gire con el cuerpo
        int barraVidaAncho = 40;
        int barraVidaX = getX() - barraVidaAncho / 2;
        int barraVidaY = getY() - spriteAlto / 2 - 12 + (int) offsetBobbing;
        
        int vidaMostrada = Math.min(vida, VIDA_MAX_BARRA);
        int anchoVida = (int) ((vidaMostrada / (double) VIDA_MAX_BARRA) * barraVidaAncho);

        g.setColor(Color.red);
        g.fillRect(barraVidaX, barraVidaY, anchoVida, 5);
        g.setColor(Color.white);
        g.setFont(new Font("Arial", Font.PLAIN, 10));
        g.drawString("Vida: " + vida, getX() - 20, barraVidaY - 3);
    }
}