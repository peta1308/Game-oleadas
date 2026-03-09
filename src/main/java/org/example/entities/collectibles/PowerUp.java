package org.example.entities.collectibles;

import org.example.entities.Entidad;
import org.example.entities.Jugador;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Random;

public class PowerUp extends Entidad {

    private int ancho = 20, alto = 20;
    private int sancho = 60, salto = 60;
    private String tipo = "";

    private BufferedImage[] spritesPower;
    private boolean recogido = false;
    private BufferedImage[] spritesRecoger = null;
    private int frameRecoger = 0;
    private int frameRecogerDelay = 15;
    private int frameTimerRecoger = 0;
    protected boolean activo = false;
    private int frameActual = 0;
    private int frameDelay = 60;
    private int frameTimer = 0;
    private Random random;
    public Jugador jugadorReferencia;
    protected int recogidoX;
    protected int recogidoY;
    private boolean seguirJugadorEnAnimacion = false;

    // Tiempo de vida del power-up en milisegundos (10 segundos)
    private static final long DURACION_VIDA_MS = 10_000;
    private final long tiempoCreacion;

    public PowerUp(int x, int y) {
        super(x, y);

        random = new Random();
        this.tiempoCreacion = System.currentTimeMillis();
        quePowerUpsEs(); // Asigna tipo y carga sprites
    }

    public PowerUp(int x, int y, String tipoForzado) {
        super(x, y);
        random = new Random();
        this.tiempoCreacion = System.currentTimeMillis();
        if (tipoForzado == null || tipoForzado.isEmpty()) {
            quePowerUpsEs();
        } else {
            configurarPowerUp(tipoForzado);
        }
    }

    public void quePowerUpsEs() {
        int tipoPower = random.nextInt(100);

        if (tipoPower < 5) {
            configurarPowerUp("cabum");
        } else if (tipoPower < 20) {
            configurarPowerUp("Maxvida");
        } else if (tipoPower < 65) {
            configurarPowerUp("sale");
        } else {
            tipo = "";
        }
    }

    private void configurarPowerUp(String tipoSeleccionado) {
        String carpeta = "";
        String nombreAnim = "";
        int cantidadFrames = 1;

        switch (tipoSeleccionado) {
            case "cabum" -> {
                tipo = "cabum";
                carpeta = "kabum";
                nombreAnim = "kb";
                cantidadFrames = 6;
            }
            case "Maxvida" -> {
                tipo = "Maxvida";
                carpeta = "vida";
                nombreAnim = "vi";
                cantidadFrames = 6;
            }
            case "sale" -> {
                tipo = "sale";
                carpeta = "sale";
                nombreAnim = "sl";
                cantidadFrames = 5;
            }
            default -> {
                tipo = "";
            }
        }

        if (!carpeta.isEmpty()) {
            cargarSprites("powerups", carpeta, cantidadFrames, nombreAnim);
        }
    }

    public void establecerTipo(String tipoForzado) {
        configurarPowerUp(tipoForzado);
    }

    public void drawPower(Graphics g) {

        if (recogido) {
            if (spritesRecoger != null && frameRecoger < spritesRecoger.length) {

                int drawX = seguirJugadorEnAnimacion && jugadorReferencia != null ? jugadorReferencia.getX() : x;
                int drawY = seguirJugadorEnAnimacion && jugadorReferencia != null ? jugadorReferencia.getY() : y;

                g.drawImage(spritesRecoger[frameRecoger], drawX - 20, drawY - 20, 100, 100, null);
            }
            return;
        }

        // Dibujo normal del power-up
        if (spritesPower != null && spritesPower.length > 0 && spritesPower[0] != null) {
            g.drawImage(spritesPower[frameActual], x - 10, y - 20, sancho, salto, null);
        } else {
            if (tipo.equals(""))
                return;

            switch (tipo) {
                case "cabum":
                    g.setColor(new Color(34, 221, 114));
                    break;
                case "Maxvida":
                    g.setColor(new Color(250, 190, 29));
                    break;
                case "sale":
                    g.setColor(new Color(250, 29, 29));
                    break;
                default:
                    g.setColor(Color.GRAY);
            }
            g.fillRect(x, y, ancho, alto);
        }
    }

    public void activarAnimacionRecoger(Jugador jugador) {
        if (recogido)
            return;

        recogido = true;

        switch (tipo) {
            case "Maxvida":
                cargarAnimacionRecoger("powerups", "vida", "vt", 6);
                seguirJugadorEnAnimacion = true;
                jugadorReferencia = jugador; // ← aquí guardamos la referencia
                break;
        }
    }

    public void cargarAnimacionRecoger(String rutaBase, String carpeta, String animacion, int cantidad) {
        spritesRecoger = new BufferedImage[cantidad];

        try {
            for (int i = 0; i < cantidad; i++) {
                spritesRecoger[i] = ImageIO.read(getClass().getClassLoader()
                        .getResource(rutaBase + "/" + carpeta + "/" + animacion + (i + 1) + ".png"));
            }
        } catch (IOException e) {
            System.out.println("No se pudo cargar el sprite");
        }
    }

    public void cargarSprites(String rutaBase, String subCarpeta, int cantidad, String nombreAnimacion) {
        spritesPower = new BufferedImage[cantidad];
        for (int i = 0; i < cantidad; i++) {
            try {
                spritesPower[i] = ImageIO.read(getClass().getClassLoader()
                        .getResource(rutaBase + "/" + subCarpeta + "/" + nombreAnimacion + (i + 1) + ".png"));
            } catch (IOException | IllegalArgumentException e) {
                System.out.println("No se pudo cargar el sprite ");
            }
        }
    }

    public void actualizarAnimacion() {

        if (recogido) {
            if (spritesRecoger != null && frameRecoger < spritesRecoger.length) {
                frameTimerRecoger++;
                if (frameTimerRecoger >= frameRecogerDelay) {
                    frameTimerRecoger = 0;
                    frameRecoger++;
                }

            }
            return;
        }
        if (spritesPower != null && spritesPower.length > 1) {
            frameTimer++;

            if (frameTimer >= frameDelay) {
                frameTimer = 0;
                frameActual = (frameActual + 1) % spritesPower.length;
            }
        }
    }

    public boolean colisionaCon(Jugador jugador) {
        return this.x < jugador.getX() + jugador.getAncho() &&
                this.x + this.ancho > jugador.getX() &&
                this.y < jugador.getY() + jugador.getAlto() &&
                this.y + this.alto > jugador.getY();
    }

    public String getTipo() {
        return tipo;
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

    public boolean animacionRecogerFinalizada() {
        return recogido && (spritesRecoger == null || frameRecoger >= spritesRecoger.length);
    }

    public boolean fueRecogido() {
        return recogido;
    }

    public void marcarRecogido() {
        this.recogido = true;
    }

    /**
     * Indica si el power up ya superó su tiempo de vida sin ser recogido.
     */
    public boolean estaExpirado() {
        // Si ya fue recogido, no se elimina por tiempo
        if (recogido)
            return false;
        return System.currentTimeMillis() - tiempoCreacion >= DURACION_VIDA_MS;
    }
}
