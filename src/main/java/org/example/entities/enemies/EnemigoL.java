package org.example.entities.enemies;

import org.example.entities.Jugador;
import org.example.entities.collectibles.PowerUp;
import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;

public class EnemigoL extends Enemigo {

    protected ImageIcon spriteActual;
    protected int anchos = 80, altos = 80;
    

    protected int spriteDisplayAncho = 80; 
    protected int spriteDisplayAlto = 80;
    public boolean debeLanzarRoca = false;

    public EnemigoL() {
        super();

        cargarSprites("enemilw", "lwd", 5, "walk", true);
        cargarSprites("enemilw", "lwz", 5, "walk", false);

        cargarSprites("enemild", "eldd", 6, "dano", true);
        cargarSprites("enemild", "eldz", 6, "dano", false);

        // Cargar sprites de ataque de roca desde la carpeta enemilat (11 frames)
        cargarSprites("enemilat", "enelat", 11, "ataque_roca", true);
        cargarSprites("enemilat", "enelat", 11, "ataque_roca", false);

        iniciarAnimacion(Estado.CAMINANDO);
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
        } else if (tipo.equals("ataque_roca")) {
            if (derecha)
                spritesAtaqueRocaDerecha = destino;
            else
                spritesAtaqueRocaIzquierda = destino;
        }
    }

    @Override
    public void actualizar(Jugador jugador, ArrayList<Enemigo> enemigos) {
        if (!activo) return;

        // Actualizar dirección para que siempre mire al jugador antes de atacar
        if (jugador != null) {
            mirandoDerecha = jugador.getX() > this.x;
        }

        // Lógica de estados
        if (estadoAnimacion == Estado.ATACANDO_ROCA || estadoAnimacion == Estado.DANO) {
            // Si está atacando o herido, no se mueve hacia el jugador
            return;
        }

        // Movimiento normal heredado
        super.actualizar(jugador, enemigos);

        // Decidir si iniciar ataque de roca basado en distancia
        if (jugador != null) {
            double dx = x - jugador.getX();
            double dy = y - jugador.getY();
            double distanciaSq = dx * dx + dy * dy;
            double rangoAtaqueSq = 400 * 400; // 400px de rango de detección

            if (distanciaSq < rangoAtaqueSq && estadoAnimacion == Estado.CAMINANDO) {
                iniciarAnimacion(Estado.ATACANDO_ROCA);
            }
        }
    }

    public void iniciarAnimacion(Estado nuevoEstado) {
        if (animacionTimer != null)
            animacionTimer.stop();

        estadoAnimacion = nuevoEstado;
        frameActual = 0;

        // Asegurar que el flag de lanzar roca empiece en false en cada ciclo de ataque
        if (nuevoEstado == Estado.ATACANDO_ROCA) {
            debeLanzarRoca = false;
        }

        int delay = switch (nuevoEstado) {
            case CAMINANDO -> TIEMPO_FRAME_CAMINAR;
            case DANO -> TIEMPO_FRAME_DANO;
            case ATACANDO_ROCA -> 220; // Frame delay para los 11 frames
            default -> TIEMPO_FRAME_CAMINAR;
        };

        animacionTimer = new Timer(delay, e -> {
            BufferedImage[] frames = obtenerFramesActuales();
            if (frames == null)
                return;
            
            frameActual++;
            
            // Si está en el frame 8 de ataque (momento del lanzamiento), activar el flag
            if (estadoAnimacion == Estado.ATACANDO_ROCA && frameActual == 8) {
                debeLanzarRoca = true;
            }

            if (frameActual >= frames.length) {
                frameActual = 0;
                if (estadoAnimacion == Estado.DANO || estadoAnimacion == Estado.ATACANDO_ROCA) {
                    iniciarAnimacion(Estado.CAMINANDO);
                }
            }
        });

        animacionTimer.start();
    }

    @Override
    public void reset(int x, int y, int ronda, ArrayList<Enemigo> enemigos, ArrayList<PowerUp> powers, Jugador jugador) {
        super.reset(x, y, ronda, enemigos, powers, jugador);
        debeLanzarRoca = false;

        // HITBOX: El área física de colisión (delgada para que sea justo)
        setAncho(40); 
        setAlto(60);

        setVida(50 + (ronda - 1) * 15);
        double velocidadBaseRonda = 80 + 3 * (ronda - 1);
        this.velocidad = Math.min(velocidadBaseRonda, MAX_VELOCIDAD);
        setDanio(5 + (ronda - 1) * 2);

        iniciarAnimacion(Estado.CAMINANDO);
    }

    @Override
    public void drawEnemigo(Graphics g) {
        if (!activo) return;

        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        // --- LÓGICA DE ANIMACIÓN ---
        double offsetBobbing = 0;
        double anguloTilt = 0;

        if (estadoAnimacion == Estado.CAMINANDO) {
            // Balanceo vertical
            offsetBobbing = Math.sin(System.currentTimeMillis() * 0.018) * 2;
            // Inclinación reducida a 2 grados
            double simulacionVelX = mirandoDerecha ? 1 : -1;
            anguloTilt = Math.toRadians(simulacionVelX * 2);
        }

        // --- POSICIONAMIENTO HITBOX L (x, y son Top-Left) ---
        // Calculamos el centro para las transformaciones
        int centroX = x + (ancho / 2);
        int centroY = y + (alto / 2);

        // 1. Dibujar Sombra
        int anchoSombra = (int) (ancho * 1.2);
        g2d.setColor(new Color(0, 0, 0, 50));
        g2d.fillOval(centroX - anchoSombra / 2, y + alto + 2, anchoSombra, 8);

        // 2. Aplicar Transformaciones al Cuerpo
        g2d.translate(centroX, centroY + offsetBobbing);
        g2d.rotate(anguloTilt);

        BufferedImage[] frames = obtenerFramesActuales();
        if (frames != null && frames.length > 0) {
            BufferedImage img = frames[frameActual % frames.length];
            // Dibujamos el sprite (80x80) centrado en el origen
            g2d.drawImage(img, -spriteDisplayAncho / 2, -spriteDisplayAlto / 2, spriteDisplayAncho, spriteDisplayAlto, null);
        }

        g2d.dispose();

        // 3. Dibujar Barra de Vida
        int barraVidaAncho = 40;
        int barraVidaX = centroX - barraVidaAncho / 2;
        int barraVidaY = y - (spriteDisplayAlto / 2) - 12 + (int) offsetBobbing;
        
        int vidaMostrada = Math.min(vida, VIDA_MAX_BARRA);
        int anchoVida = (int) ((vidaMostrada / (double) VIDA_MAX_BARRA) * barraVidaAncho);

        g.setColor(Color.red);
        g.fillRect(barraVidaX, barraVidaY, anchoVida, 5);
        
        g.setColor(Color.white);
        g.setFont(new Font("Arial", Font.PLAIN, 10));
        g.drawString("Vida: " + vida, centroX - 20, barraVidaY - 3);
    }

}