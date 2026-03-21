package org.example.entities.weapons;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.Timer;

public class Arma {

    /* ======================= ATRIBUTOS ======================= */

    private String tipo;
    private int ancho, alto;
    private int velocidadDeDisparo;
    private double daniolanzallamas;
    private int rangoMaximo = Integer.MAX_VALUE;
    private int nivel = 1;
    private boolean disparaAgujeroNegro = false;

    private int danio;
    private int danioImpacto = 0;
    private int danioQuemadura = 0;
    private int duracionQuemaduraMs = 0;

    // Serialization support
    private String nombreSkinIdle;
    private String nombreSkinDisparo;

    // mas adedlant6e debo borrar esto xd, pero lo dejo por si acaso :V
    public Color color;

    // Sprites
    private BufferedImage[] spritesDisparo;
    private BufferedImage[] spritesIdle;
    protected boolean animacionConstante = false;
    private Timer idleTimer;
    private BufferedImage spriteIdle;
    private int frameActual = 0;
    private boolean disparando = false;
    private Timer animacionTimer;
    private final long tiempoEntreFrames = 50;

    /* ======================= CONSTRUCTOR ======================= */

    public Arma(String tipo) {
        this.tipo = tipo.toLowerCase();

        switch (this.tipo) {
            case "pistola":

                this.ancho = 40;
                this.alto = 30;
                this.velocidadDeDisparo = 400;
                this.danio = 30;
                cargarSpriteIdle("arma/arma1.png");
                cargarSprites("armadisparo", 3, "armadisparo");
                break;

            case "rifle":
                this.ancho = 60;
                this.alto = 50;
                this.velocidadDeDisparo = 180;
                this.danio = 40;
                cargarSpriteIdle("arma/rifled1.png");
                cargarSprites("rifledisparo", 3, "rifled");
                break;

            case "escopeta":

                this.ancho = 50;
                this.alto = 40;
                this.velocidadDeDisparo = 600;
                this.danio = 30;
                cargarSpriteIdle("arma/scopeta.png");
                cargarSprites("escopetadisparo", 3, "escopetad");
                break;

            case "lanzallamas":
                this.ancho = 70;
                this.alto = 60;
                this.velocidadDeDisparo = 300;
                this.danio = 0;
                this.danioImpacto = 10;
                this.danioQuemadura = 10;
                this.duracionQuemaduraMs = 2000;
                this.color = new Color(255, 100, 0);
                this.rangoMaximo = 1000;
                cargarSpriteIdle("llamasIdle/llama1.png");
                cargarSprites("llamas", 2, "llama");
                break;

            case "nova":
                this.ancho = 30;
                this.alto = 30;
                this.velocidadDeDisparo = 100;
                this.danio = 5;
                this.color = new Color(101, 128, 238);

                animacionConstante = true;
                cargarSpriteIdleAnimado("estrellan", 7, "supernovan");
                break;

            default:
                this.ancho = 15;
                this.alto = 8;
                this.velocidadDeDisparo = 1000;
                this.danio = 30;
                this.color = Color.GRAY;
        }
    }

    /* ======================= SPRITES ======================= */

    private void cargarSprites(String rutaBase, int cantidad, String nombreAnimacion) {
        this.nombreSkinDisparo = nombreAnimacion;
        spritesDisparo = new BufferedImage[cantidad];
        for (int i = 0; i < cantidad; i++) {
            try {
                spritesDisparo[i] = ImageIO.read(getClass().getClassLoader()
                        .getResource(rutaBase + "/" + nombreAnimacion + (i + 1) + ".png"));
            } catch (IOException | IllegalArgumentException e) {
                System.out.println("No se pudo cargar el sprite: " + rutaBase + "/" + nombreAnimacion + (i + 1));
            }
        }
    }

    public void cambiarSpritesDisparo(String rutaBase, int cantidad, String nombreAnimacion) {
        // Simplemente reutilizamos tu lógica de carga pero apuntando a los nuevos
        // archivos
        cargarSprites(rutaBase, cantidad, nombreAnimacion);
        System.out.println("Sprites de disparo actualizados a: " + nombreAnimacion);
    }

    public void cargarSpriteIdleAnimado(String rutaBase, int cantidad, String nombre) {
        this.nombreSkinIdle = nombre;
        this.animacionConstante = true;

        spritesIdle = new BufferedImage[cantidad];
        for (int i = 0; i < cantidad; i++) {
            try {
                spritesIdle[i] = ImageIO
                        .read(getClass().getClassLoader().getResource(rutaBase + "/" + nombre + (i + 1) + ".png"));
            } catch (Exception e) {
                System.out.println("EError al intentar cargar los sprites de animacion arma::: ErrorFrame" + i);
            }
        }

        if (idleTimer != null && idleTimer.isRunning())
            idleTimer.stop();

        idleTimer = new Timer(100, e -> {
            if ((!disparando)) {
                frameActual = (frameActual + 1) % spritesIdle.length;
            }
        });

        idleTimer.start();
    }

    private void cargarSpriteIdle(String ruta) {
        this.nombreSkinIdle = ruta;
        try {
            spriteIdle = ImageIO.read(getClass().getClassLoader().getResource(ruta));
        } catch (IOException | IllegalArgumentException e) {
            System.out.println("No se pudo cargar el sprite idle: " + ruta);
        }
    }

    /* ======================= ANIMACIÓN ======================= */

    public void dispararAnimacion() {
        if (spritesDisparo == null || spritesDisparo.length == 0)
            return;

        disparando = true;
        frameActual = 0; // Reiniciamos para empezar el disparo desde el frame 0

        if (animacionTimer != null && animacionTimer.isRunning()) {
            animacionTimer.stop();
        }

        animacionTimer = new Timer((int) tiempoEntreFrames, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                frameActual++;
                if (frameActual >= spritesDisparo.length) {
                    ((Timer) e.getSource()).stop();
                    frameActual = 0; // Al terminar, volvemos a 0 para que el Idle empiece bien
                    disparando = false;
                }
            }
        });
        animacionTimer.start();
    }

    public void detenerAnimacionDisparo() {
        disparando = false;
        frameActual = 0;
        if (animacionTimer != null) {
            animacionTimer.stop();
        }
        if (animacionConstante && idleTimer != null) {
            idleTimer.start();
        }
    }

    /* ======================= RENDERIZADO ======================= */

    public void dibujar(Graphics g, int jugadorX, int jugadorY, int anchoJugador, int altoJugador,
            int enemigoX, int enemigoY, int anchoEnemigo, int altoEnemigo) {

        int centroJugadorX = jugadorX + anchoJugador / 2;
        int centroJugadorY = jugadorY + altoJugador / 2;

        int centroEnemigoX = enemigoX + anchoEnemigo / 2;
        int centroEnemigoY = enemigoY + altoEnemigo / 2;

        double angulo = Math.atan2(centroEnemigoY - centroJugadorY, centroEnemigoX - centroJugadorX);
        dibujar(g, jugadorX, jugadorY, anchoJugador, altoJugador, angulo);
    }

    public void dibujar(Graphics g, int x, int y, int anchoJugador, int altoJugador, double angulo) {
        Graphics2D g2d = (Graphics2D) g.create();

        // 1. Centro del jugador
        int centroJugadorX = x + anchoJugador / 2;
        int centroJugadorY = y + altoJugador / 2;

        // 2. AJUSTE DE "LA MANO"
        // Reducimos distanciaFrontal para que no flote tan lejos (de 5 a 0 o incluso
        // negativo)
        int distanciaFrontal = 8;
        // Bajamos el desplazamiento vertical para que coincida con el brazo de Patrick
        int desplazamientoVertical = 5;

        // 3. Posición de traslación
        int armaX = (int) (centroJugadorX + Math.cos(angulo) * distanciaFrontal);
        int armaY = (int) (centroJugadorY + Math.sin(angulo) * distanciaFrontal) + desplazamientoVertical;

        g2d.translate(armaX, armaY);

        // 4. Lógica de rotación
        boolean mirarIzquierda = angulo > -Math.PI / 2 && angulo < Math.PI / 2;

        if (mirarIzquierda) {
            g2d.rotate(angulo);
            g2d.scale(-1, 1);
        } else {
            g2d.rotate(angulo + Math.PI);
        }

        // 5. Renderizado
        // Usamos el ancho y alto real de la Nova (20x10) para centrarla en su propio
        // eje
        int drawX = -ancho / 2;
        int drawY = -alto / 2;

        if (disparando && spritesDisparo != null && frameActual < spritesDisparo.length && spritesDisparo[frameActual] != null) {
            g2d.drawImage(spritesDisparo[frameActual], drawX, drawY, ancho, alto, null);
        } else if (animacionConstante && spritesIdle != null && frameActual < spritesIdle.length) {
            g2d.drawImage(spritesIdle[frameActual], drawX, drawY, ancho, alto, null);
        } else if (spriteIdle != null) {
            g2d.drawImage(spriteIdle, drawX, drawY, ancho, alto, null);
        } else {
            System.out.println("ARMA SIN SPRITE: tipo=" + tipo + " disparando=" + disparando + " spriteIdle=" + spriteIdle + " frameActual=" + frameActual);
        }

        g2d.dispose();
    }

    /**
     * Cambia el skin del arma en ejecución.
     * 
     * @param esAnimada Si el nuevo skin debe tener animación constante.
     * @param rutaBase  Carpeta de los sprites.
     * @param cantidad  Cantidad de frames (si es animada).
     * @param nombre    Nombre base del archivo.
     */
    public void cambiarSkin(boolean esAnimada, String rutaBase, int cantidad, String nombre) {
        // Detenemos timers anteriores para evitar conflictos de hilos
        if (idleTimer != null)
            idleTimer.stop();

        this.animacionConstante = esAnimada;
        this.frameActual = 0;

        if (esAnimada) {
            cargarSpriteIdleAnimado(rutaBase, cantidad, nombre);
        } else {
            // Si no es animada, cargamos solo la primera imagen como estática
            cargarSpriteIdle(rutaBase + "/" + nombre + "1.png");
            this.nombreSkinIdle = nombre; // Capture the logic name
            this.spritesIdle = null; // Limpiamos el array animado
        }
    }

    public String getNombreSkinIdle() {
        return nombreSkinIdle;
    }

    public String getNombreSkinDisparo() {
        return nombreSkinDisparo;
    }

    public boolean isAnimacionConstante() {
        return animacionConstante;
    }

    /* ======================= MEJORAS ======================= */

    public void aumentarDanio(int cantidad) {
        danio += cantidad;
    }

    public void mejorarVelocidadDisparo(int cantidad) {
        velocidadDeDisparo = Math.max(50, velocidadDeDisparo - cantidad);
    }

    public void subirNivel() {
        nivel++;
    }

    /* ======================= GETTERS / SETTERS ======================= */

    public String getTipo() {
        return tipo;
    }

    public int getDanio() {
        return danio;
    }

    public int getVelocidadDisparo() {
        return velocidadDeDisparo;
    }

    public int getRangoMaximo() {
        return rangoMaximo;
    }

    public double getDaniolanzallamas() {
        return daniolanzallamas;
    }

    public int getNivel() {
        return nivel;
    }

    public void setNivel(int nivel) {
        this.nivel = nivel;
    }

    public void setDaniolanzallamas(double danio) {
        this.daniolanzallamas = danio;
    }

    public int getDanioImpacto() {
        return danioImpacto;
    }

    public int getDanioQuemadura() {
        return danioQuemadura;
    }

    public int getDuracionQuemaduraMs() {
        return duracionQuemaduraMs;
    }

    // Setters
    public void setDanioImpacto(int danioImpacto) {
        this.danioImpacto = danioImpacto;
    }

    public void setDanioQuemadura(int danioQuemadura) {
        this.danioQuemadura = danioQuemadura;
    }

    public void setDuracionQuemaduraMs(int duracionQuemaduraMs) {
        this.duracionQuemaduraMs = duracionQuemaduraMs;
    }

    // Métodos para aumentar valores
    public void aumentarDanioImpacto(int cantidad) {
        this.danioImpacto += cantidad;
    }

    public void aumentarDanioQuemadura(int cantidad) {
        this.danioQuemadura += cantidad;
    }

    public void aumentarDuracionQuemadura(int ms) {
        this.duracionQuemaduraMs += ms;
    }

    public java.awt.image.BufferedImage getIcono() {
        if (spriteIdle != null)
            return spriteIdle;
        if (spritesIdle != null && spritesIdle.length > 0)
            return spritesIdle[0];
        // Retorno fallback si no carga
        return new java.awt.image.BufferedImage(ancho, alto, java.awt.image.BufferedImage.TYPE_INT_ARGB);
    }

    public BufferedImage getSpriteActual() {
        if (animacionConstante && spritesIdle != null && frameActual < spritesIdle.length) {
            return spritesIdle[frameActual];
        }
        if (spriteIdle != null) {
            return spriteIdle;
        }
        return new java.awt.image.BufferedImage(ancho > 0 ? ancho : 1, alto > 0 ? alto : 1,
                java.awt.image.BufferedImage.TYPE_INT_ARGB);
    }

    public boolean isDisparaAgujeroNegro() {
        return disparaAgujeroNegro;
    }

    public void setDisparaAgujeroNegro(boolean valor) {
        this.disparaAgujeroNegro = valor;
    }
}
