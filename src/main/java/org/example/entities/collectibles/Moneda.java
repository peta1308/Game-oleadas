package org.example.entities.collectibles;

import org.example.entities.Entidad;
import org.example.entities.Jugador;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;

import javax.imageio.ImageIO;

public class Moneda extends Entidad {

    public int ancho = 15, alto = 15;
    protected int cantidad;
    public boolean fueRecogida = false;
    public BufferedImage [] spriteMoneda;

    // Tiempo de vida de la moneda en milisegundos (20 segundos)
    private static final long DURACION_VIDA_MS = 20_000;
    private final long tiempoCreacion;

    public Moneda(int x, int y, int cantidad) {
        super(x, y);
        this.cantidad = cantidad;
        this.tiempoCreacion = System.currentTimeMillis();
        cargarSprite("monedas","moneda", 4);
        
    }

    public void dibujarMoneda(Graphics g) {
        if (fueRecogida) return;

        // Verificamos que el array y el primer frame existan
        if (spriteMoneda != null && spriteMoneda[0] != null) {
            // Dibujamos la imagen en las coordenadas x, y
            g.drawImage(spriteMoneda[0], x, y, ancho, alto, null);
        } else {
            // Esto es un "respaldo" por si algo falla, dibuja el cuadro amarillo
            g.setColor(Color.yellow);
            g.fillRect(x, y, ancho, alto);
        }
    }

    public void seguirJugado(Jugador jugador) {

        double dx = jugador.getX() - x;
        double dy = jugador.getY() - y;

        double distancia = Math.sqrt(dx * dx + dy * dy);

        if (distancia > 0) {
            double dxNorm = dx / distancia;
            double dyNorm = dy / distancia;

            x += dxNorm * 8;
            y += dyNorm * 8;
        }

    }


    

    public void cargarSprite(String rutaBase, String nombreAnimacion, int cantidad) {
        spriteMoneda = new BufferedImage[cantidad];

        for (int i = 0; i < cantidad; i++) {
            String rutaCompleta = rutaBase + "/" + nombreAnimacion + (i + 1) + ".png";
            try {
                var resource = getClass().getClassLoader().getResource(rutaCompleta);
                
                if (resource == null) {
                    System.err.println("ERROR: No se encontró el archivo en: " + rutaCompleta);
                    continue;
                }
                
                spriteMoneda[i] = ImageIO.read(resource);
                System.out.println("Sprite cargado con éxito: " + rutaCompleta);
                
            } catch (IOException e) {
                System.err.println("Error de lectura en: " + rutaCompleta);
                e.printStackTrace();
            }
        }
    }
    

    public boolean monedaRecogida() {
        return fueRecogida = true;
    }

    public boolean colisionaCon(Jugador jugador) {
        boolean colision = this.x < jugador.getX() + jugador.getAncho() &&
                this.x + this.ancho > jugador.getX() &&
                this.y < jugador.getY() + jugador.getAlto() &&
                this.y + this.alto > jugador.getY();

        return colision;
    }

    /**
     * Indica si la moneda ya superó su tiempo de vida sin ser recogida.
     */
    public boolean estaExpirada() {
        // Si ya fue recogida, no se considera por tiempo
        if (fueRecogida)
            return false;
        return System.currentTimeMillis() - tiempoCreacion >= DURACION_VIDA_MS;
    }

    public int getCantidad() {
        return cantidad;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public void marcarRecogida() {
        this.fueRecogida = true;
    }

}
