package org.example.entities.enemies;

import org.example.entities.Entidad;

import org.example.entities.Jugador;
import org.example.entities.collectibles.PowerUp;
import org.example.util.ParticleSystem;
import javax.imageio.ImageIO;
import javax.swing.Timer;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.*;
import java.util.List;

public class Enemigo extends Entidad {

    private enum Direccion {
        DERECHA, IZQUIERDA
    }

    public enum Estado {
        CAMINANDO, DANO, EXPLOSIVO, ATACANDO_ROCA
    }

    private Direccion direccionActual = Direccion.DERECHA;

    public Estado estadoAnimacion = Estado.CAMINANDO;

    private double tiempoAcumuladoFrame = 0;

    private boolean quemado = false;
    private Timer quemaduraTimer;
    private int duracionQuemado; // en milisegundos
    private int intervaloDanoQuemado = 1000; // cada 1 segundo
    private int danoPorSegundo = 5;

    public Jugador jugador;
    private Jugador jugadorEnRango;

    protected static final int TIEMPO_FRAME_CAMINAR = 100;
    protected static final int TIEMPO_FRAME_DANO = 40;
    protected static final int VIDA_MAX_BARRA = 100;
    private static final int DISTANCIA_MINIMA_ENEMIGOS = 20;
    protected static final double MAX_VELOCIDAD = 460.0;
    private static final int MAX_DANIO = 20;

    protected BufferedImage[] spritesExplosivo;
    protected static final int TIEMPO_FRAME_EXPLOSIVO = 20;
    protected static final int TIEMPO_EXPLOSION_MS = 0;

    protected ParticleSystem particleSystem;

    protected BufferedImage[] spritesCaminarIzquierda, spritesCaminarDerecha;
    protected BufferedImage[] spritesDanoIzquierda, spritesDanoDerecha;
    protected BufferedImage[] spritesAtaqueRocaDerecha, spritesAtaqueRocaIzquierda;

    protected int spriteAncho = 50, spriteAlto = 50;
    protected int ancho = 20, alto = 20;

    protected Timer animacionTimer;
    protected Timer atacar;

    public int frameActual = 0;
    protected boolean mirandoDerecha = true;
    protected double velocidad;
    protected int vida;
    private int danio;
    public boolean activo;

    protected List<Enemigo> enemigos = Collections.synchronizedList(new ArrayList<>());

    private ArrayList<PowerUp> powers;
    private final Random random = new Random();

    private double posX, posY;

    public Enemigo() {
        super(0, 0);
        this.activo = false;
        this.posX = this.x;
        this.posY = this.y;
    }

    public void reset(int x, int y, int ronda, ArrayList<Enemigo> enemigos, ArrayList<PowerUp> powers,
            Jugador jugador) {
        this.x = x;
        this.y = y;
        this.posX = x;
        this.posY = y;
        this.enemigos = enemigos;
        this.powers = powers;
        this.jugador = jugador;
        this.jugadorEnRango = jugador;

        this.vida = 30 + (ronda - 1) * 10;
        double velocidadBaseRonda = 140 + 5 * (ronda - 1);
        this.velocidad = Math.min(velocidadBaseRonda, MAX_VELOCIDAD);
        this.danio = 2;
        this.activo = true;
        this.frameActual = 0;
        this.mirandoDerecha = true;
        this.quemado = false;

        if (atacar != null)
            atacar.stop();
        if (quemaduraTimer != null)
            quemaduraTimer.stop();

        iniciarAnimacion(Estado.CAMINANDO);
        atacar = new Timer(400, e -> {
            if (jugadorEnRango != null && colisionCon(jugadorEnRango)) {
                hacerDanio(jugadorEnRango);
                jugadorEnRango.aplicarKnockback(this.x, this.y, 200);
            }
        });
        atacar.start();
    }

    public void aplicarQuemadura(int duracionMs, int danoPorSegundo) {
        if (quemado)
            return;

        quemado = true;
        duracionQuemado = duracionMs;
        this.danoPorSegundo = danoPorSegundo;

        quemaduraTimer = new Timer(intervaloDanoQuemado, new ActionListener() {
            int tiempoPasado = 0;

            public void actionPerformed(ActionEvent e) {
                recibirDanio(danoPorSegundo);
                tiempoPasado += intervaloDanoQuemado;

                if (tiempoPasado >= duracionQuemado || estaMuerto()) {
                    quemaduraTimer.stop();
                    quemado = false;
                }
            }
        });
        quemaduraTimer.start();
    }

    public void detenerAnimacionTimer() {
        if (animacionTimer != null) {
            animacionTimer.stop();
            animacionTimer = null;
        }
    }
    public void limpiar() {
        if (animacionTimer != null)
            animacionTimer.stop();
        if (atacar != null)
            atacar.stop();
        activo = false;
    }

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
        } else if (tipo.equals("explosivo")) {
            spritesExplosivo = destino;
        } else if (tipo.equals("ataque_roca")) {
            if (derecha)
                spritesAtaqueRocaDerecha = destino;
            else
                spritesAtaqueRocaIzquierda = destino;
        }
    }

    public void actualizarAnimacionManual(double deltaTime) {
        BufferedImage[] frames = obtenerFramesActuales();
        if (frames == null || frames.length == 0) return;

        tiempoAcumuladoFrame += deltaTime * 1000; // convertir a ms
        int delay = (estadoAnimacion == Estado.CAMINANDO) ? TIEMPO_FRAME_CAMINAR : TIEMPO_FRAME_DANO;

        if (tiempoAcumuladoFrame >= delay) {
            tiempoAcumuladoFrame = 0;
            frameActual++;
            if (frameActual >= frames.length)
                frameActual = 0;
        }
    }

    public void iniciarAnimacion(Estado nuevoEstado) {
        if (animacionTimer != null)
            animacionTimer.stop();

        estadoAnimacion = nuevoEstado;
        frameActual = 0;

        int delay;
        switch (nuevoEstado) {
            case CAMINANDO -> delay = TIEMPO_FRAME_CAMINAR;
            case DANO -> delay = TIEMPO_FRAME_DANO;
            case EXPLOSIVO -> delay = 100;
            case ATACANDO_ROCA -> delay = 150;
            default -> delay = TIEMPO_FRAME_CAMINAR;
        }

        animacionTimer = new Timer(delay, e -> {
            BufferedImage[] frames = obtenerFramesActuales();
            if (frames == null || frames.length == 0)
                return;

            frameActual++;

            if (frameActual >= frames.length) {
                switch (estadoAnimacion) {
                    case CAMINANDO -> frameActual = 0;
                    case DANO -> iniciarAnimacion(Estado.CAMINANDO);
                    case EXPLOSIVO -> {
                        animacionTimer.stop();
                        limpiar();
                    }
                    case ATACANDO_ROCA -> iniciarAnimacion(Estado.CAMINANDO);
                }
            }
        });

        animacionTimer.start();
    }

    protected BufferedImage[] obtenerFramesActuales() {
        return switch (estadoAnimacion) {
            case CAMINANDO -> mirandoDerecha ? spritesCaminarDerecha : spritesCaminarIzquierda;
            case DANO -> mirandoDerecha ? spritesDanoDerecha : spritesDanoIzquierda;
            case EXPLOSIVO -> spritesExplosivo;
            case ATACANDO_ROCA -> mirandoDerecha ? spritesAtaqueRocaDerecha : spritesAtaqueRocaIzquierda;
        };
    }

    public void seguirJugador(Jugador jugador, double deltaTime) {
        if (!activo || jugador == null || jugador.estaMuerto() || estadoAnimacion == Estado.ATACANDO_ROCA)
            return;

        this.jugadorEnRango = jugador;
        evitarColisionConOtrosEnemigos();

        double dx = jugador.getX() - posX;
        double dy = jugador.getY() - posY;
        double distancia = Math.hypot(dx, dy);

        if (distancia < 2)
            return;

        double movimiento = velocidad * deltaTime;
        if (movimiento > 10)
            movimiento = 10;

        double vx = (dx / distancia) * movimiento;
        double vy = (dy / distancia) * movimiento;

        posX += vx;
        posY += vy;
        x = (int) Math.round(posX);
        y = (int) Math.round(posY);

        mirandoDerecha = jugador.getX() > posX;
        direccionActual = mirandoDerecha ? Direccion.DERECHA : Direccion.IZQUIERDA;

        if (estadoAnimacion != Estado.CAMINANDO && estadoAnimacion != Estado.DANO) {
            iniciarAnimacion(Estado.CAMINANDO);
        }
    }

    private void evitarColisionConOtrosEnemigos() {
        for (Enemigo otro : enemigos) {
            if (otro == this || !otro.activo)
                continue;

            double dx = this.posX - otro.posX;
            double dy = this.posY - otro.posY;
            double distancia = Math.hypot(dx, dy);

            if (distancia > 0 && distancia < DISTANCIA_MINIMA_ENEMIGOS) {
                double overlap = DISTANCIA_MINIMA_ENEMIGOS - distancia;
                this.posX += (dx / distancia) * (overlap / 2.0);
                this.posY += (dy / distancia) * (overlap / 2.0);
                this.x = (int) Math.round(this.posX);
                this.y = (int) Math.round(this.posY);
            }
        }
    }

    public boolean colisionCon(Jugador jugador) {
        return x - ancho / 2 < jugador.getX() + jugador.getAncho() &&
                x + ancho / 2 > jugador.getX() &&
                y - alto / 2 < jugador.getY() + jugador.getAlto() &&
                y + alto / 2 > jugador.getY();
    }

    public void hacerDanio(Jugador jugador) {
        jugador.recibirDanio((int) danio);
    }

    public void recibirDanio(double cantidad) {
        vida -= cantidad;
        if (particleSystem != null) {
            particleSystem.addParticles(8, x, y, 1.5, 35, 400, 6, Color.RED);
        }
        if (vida <= 0) {
            vida = 0;
            if (particleSystem != null) {
                particleSystem.addParticles(18, x, y, 2.2, 60, 650, 9, Color.ORANGE);
            }
            soltarPowerup();
            activo = false;
            if (animacionTimer != null)
                animacionTimer.stop();
            if (atacar != null)
                atacar.stop();
        } else {
            iniciarAnimacion(Estado.DANO);
        }
    }

    private void soltarPowerup() {
        if (random.nextInt(100) < 10)
            powers.add(new PowerUp(x, y));
    }

    public boolean estaMuerto() {
        return !activo;
    }

    public void drawEnemigo(Graphics g) {
        if (!activo)
            return;

        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        // --- LÓGICA DE ANIMACIÓN (JUICE) ---
        double offsetBobbing = 0;
        double anguloTilt = 0;

        if (estadoAnimacion == Estado.CAMINANDO) {
            // Balanceo vertical (Bobbing)
            offsetBobbing = Math.sin(System.currentTimeMillis() * 0.012) * 6;
            // Inclinación lateral (Tilt)
            double simulacionVelX = mirandoDerecha ? 1 : -1;
            anguloTilt = Math.toRadians(simulacionVelX * 6);
        }

        // 1. Dibujar Sombra
        int anchoSombra = (int) (ancho * 1.2);
        g2d.setColor(new Color(0, 0, 0, 50));
        g2d.fillOval(x - anchoSombra / 2, y + alto / 2 + 2, anchoSombra, 8);

        // 2. Aplicar Transformaciones al Cuerpo
        g2d.translate(x, y + offsetBobbing);
        g2d.rotate(anguloTilt);

        BufferedImage[] frames = obtenerFramesActuales();
        if (frames != null && frames.length > 0) {
            BufferedImage img = frames[frameActual % frames.length];
            g2d.drawImage(img, -spriteAncho / 2, -spriteAlto / 2, spriteAncho, spriteAlto, null);
        } else {
            g2d.setColor(Color.red);
            g2d.fillRect(-ancho / 2, -alto / 2, ancho, alto);
        }

        g2d.dispose();

        // 3. Dibujar Barra de Vida (Fuera de la rotación para que sea legible)
        int barraVidaAncho = 40;
        int barraVidaX = x - barraVidaAncho / 2;
        int barraVidaY = y - spriteAlto / 2 - 12 + (int) offsetBobbing;
        int vidaMostrada = Math.min(vida, VIDA_MAX_BARRA);
        int anchoVida = (int) ((vidaMostrada / (double) VIDA_MAX_BARRA) * barraVidaAncho);

        g.setColor(Color.red);
        g.fillRect(barraVidaX, barraVidaY, anchoVida, 5);
        g.setColor(Color.white);
        g.setFont(new Font("Arial", Font.PLAIN, 10));
        g.drawString("Vida: " + vida, x - 20, barraVidaY - 3);
    }

    public void moverPor(double dx, double dy) {
        this.posX += dx;
        this.posY += dy;
        this.x = (int) Math.round(posX);
        this.y = (int) Math.round(posY);
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getAncho() {
        return ancho;
    }

    public int getAlto() {
        return alto;
    }

    public int getVida() {
        return vida;
    }

    public boolean isActivo() {
        return activo;
    }

    public double getVelocidad() {
        return velocidad;
    }

    public boolean isMirandoDerecha() {
        return mirandoDerecha;
    }

    public void setMirandoDerecha(boolean mirandoDerecha) {
        this.mirandoDerecha = mirandoDerecha;
    }

    public void setX(int x) {
        this.x = x;
        this.posX = x;
    }

    public void setY(int y) {
        this.y = y;
        this.posY = y;
    }

    public void setVida(int cantidad) {
        this.vida = cantidad;
    }

    public void setVel(double velocidad) {
        this.velocidad = velocidad;
    }

    public void setDanio(int danio) {
        this.danio = danio;
    }

    public void aumentarVelocidad(double incremento) {
        velocidad = Math.min(velocidad + incremento, MAX_VELOCIDAD);
    }

    public void setJugador(Jugador jugador) {
        this.jugador = jugador;
    }

    public void setAncho(int ancho) {
        this.ancho = ancho;
    }

    public void setAlto(int alto) {
        this.alto = alto;
    }

    public void aumentarDanio(int masDanio) {
        danio = Math.min(danio + masDanio, MAX_DANIO);
    }

    public Direccion getDireccionActual() {
        return direccionActual;
    }

    public void setDireccionActual(Direccion direccionActual) {
        this.direccionActual = direccionActual;
    }

    public int getDanoPorSegundo() {
        return danoPorSegundo;
    }

    public void setDanoPorSegundo(int danoPorSegundo) {
        this.danoPorSegundo = danoPorSegundo;
    }

    public void setParticleSystem(ParticleSystem particleSystem) {
        this.particleSystem = particleSystem;
    }

    public ParticleSystem getParticleSystem() {
        return particleSystem;
    }

    public void actualizar(Jugador jugador2, ArrayList<Enemigo> enemigos2) {
        
        throw new UnsupportedOperationException("Unimplemented method 'actualizar'");
    }

}
