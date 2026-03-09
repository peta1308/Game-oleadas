package org.example.entities;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;

public class ProyectilRoca {

    private double x, y;
    private double vx, vy;
    private int ancho = 60, alto = 60;
    private double velocidad = 600.0;
    private int danio = 30;
    private boolean activo = true;
    private BufferedImage spriteRoca;

    public ProyectilRoca(int x, int y, int objetivoX, int objetivoY) {
        this.x = x;
        this.y = y;

        double dx = objetivoX - x;
        double dy = objetivoY - y;
        double distancia = Math.hypot(dx, dy);

        if (distancia > 0) {
            this.vx = (dx / distancia) * velocidad;
            this.vy = (dy / distancia) * velocidad;
        }

        try {
            java.net.URL url = getClass().getClassLoader().getResource("proyectil/roca.png");
            if (url != null) {
                spriteRoca = ImageIO.read(url);
            }
        } catch (IOException e) {
            System.err.println("Error al cargar sprite de roca: " + e.getMessage());
        }
    }

    public void update(double deltaTime) {
        if (!activo)
            return;
        x += vx * deltaTime;
        y += vy * deltaTime;
    }

    public void dibujar(Graphics g) {
        if (!activo)
            return;
        if (spriteRoca != null) {
            g.drawImage(spriteRoca, (int) x - ancho / 2, (int) y - alto / 2, ancho, alto, null);
        } else {
            g.setColor(new Color(139, 69, 19)); // Marrón roca
            g.fillOval((int) x - ancho / 2, (int) y - alto / 2, ancho, alto);
        }
    }

    public boolean colisionaCon(Jugador j) {
        if (!activo)
            return false;
        Rectangle rectProyectil = new Rectangle((int) x - ancho / 2, (int) y - alto / 2, ancho, alto);
        Rectangle rectJugador = new Rectangle(j.getX(), j.getY(), j.getAncho(), j.getAlto());
        return rectProyectil.intersects(rectJugador);
    }

    public void desactivar() {
        this.activo = false;
    }

    public boolean isActivo() {
        return activo;
    }

    public int getX() {
        return (int) x;
    }

    public int getY() {
        return (int) y;
    }

    public int getDanio() {
        return danio;
    }
}
