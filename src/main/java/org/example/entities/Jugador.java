package org.example.entities;

import org.example.core.GameLoop;
import org.example.entities.collectibles.Moneda;
import org.example.entities.enemies.Enemigo;
import org.example.entities.weapons.Arma;
import org.example.ui.Tienda;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import javax.imageio.ImageIO;
import javax.swing.Timer;
public class Jugador extends Entidad implements KeyListener {

    private double velocidad = 500; // pixeles por segundo

    public double getVelo() {
        return velocidad;
    }

    private int ancho = 30, alto = 50;
    private boolean w, s, a, d;
    private double anguloDisparo;
    private int vida = 100;
    private int numeroMonedas = 50;

    //Variables Knonkback
    protected double posX = 0;
    protected double posY = 0;

    protected double knockbackX = 0;
    protected double knockbackY = 0;
    protected double knockbackVelX = 0;
    protected double knockbackVelY = 0;
    protected final double FRICCION_KNOCKBACK = 0.85; // Cuanto más bajo, más corto el empujón

    // --- Sistema de Dash ---
    private boolean isDashing = false;
    private double dashTimeLeft = 0;
    private final double DASH_DURATION = 0.15; // segundos
    private final double DASH_COOLDOWN = 1.0; // segundos
    private long lastDashTime = 0;
    private final double DASH_SPEED = 1200.0;
    private double dashDirX = 0, dashDirY = 0;

    private Arma[] inventario = new Arma[3];
    private int armaSeleccionada = 0;
    
    public boolean puedeDisparar = true;
    public boolean mostrarArma = true;

    private enum Direccion {
        DERECHA, IZQUIERDA
    }

    private Direccion direccionActual = Direccion.DERECHA;

    private BufferedImage spriteIdleSimple;
    private BufferedImage[] spritesIdleAnimacion;
    private BufferedImage[] spritesCaminar;
    private BufferedImage[] spritesDamage;
    private BufferedImage[] spritesCaminarIzquierda;

    private int spriteAncho = 65;
    private int spriteAlto = 65;

    private Timer retardoIdleTimer;
    private boolean esperandoIdle = false;

    private Timer animacionCaminarTimer;
    private int frameCaminarActual = 0;

    private Timer animacionDanoTimer;
    private int frameDanoActual = 0;

    private Timer animacionIdleTimer;
    private int frameIdleActual = 0;

    public enum EstadoAnimacion {
        IDLE, CAMINANDO, DAMAGE
    }

    private EstadoAnimacion estadoAnimacion = EstadoAnimacion.IDLE;

    private int tiempoEntreFrames = 100;
    private int tiempoFrmaesIdle = 400;
    private int tiempoDamageFrames = 50;

    private ArrayList<Proyectil> proyectiles;
    ArrayList<Enemigo> enemigos;

    protected GameLoop gameLoop;

    public Jugador(int x, int y, ArrayList<Proyectil> proyectiles, ArrayList<Enemigo> enemigos, GameLoop gameLoop) {
        super(x, y);

        this.posX = x;
        this.posY = y;

        this.enemigos = enemigos;
        this.proyectiles = proyectiles;
        this.gameLoop = gameLoop;
        inventario[0] = new Arma("pistola");
        
    }

    private String skinActual = "patricio";

    public void setSkin(String skin) {
        this.skinActual = skin;
        cargarSkin(skin);
        // Resetear frames para evitar IndexOutOfBounds al cambiar entre skins con
        // diferente número de frames
        frameIdleActual = 0;
        frameCaminarActual = 0;
        frameDanoActual = 0;
    }

    public String getSkin() {
        return skinActual;
    }

    public void cargarSkin(String skin) {
        this.skinActual = skin;
        org.example.util.SkinRegistry.SkinData data = org.example.util.SkinRegistry.getSkinData(skin);

        // Cargar animaciones usando el registry
        this.spritesIdleAnimacion = org.example.util.SkinRegistry.cargarSprites(data.idlePath, data.idlePrefix,
                data.idleFrames);
        this.spritesCaminar = org.example.util.SkinRegistry.cargarSprites(data.walkPath, data.walkPrefix,
                data.walkFrames);
        this.spritesDamage = org.example.util.SkinRegistry.cargarSprites(data.damagePath, data.damagePrefix,
                data.damageFrames);

        if (data.walkLeftPath != null) {
            this.spritesCaminarIzquierda = org.example.util.SkinRegistry.cargarSprites(data.walkLeftPath,
                    data.walkLeftPrefix, data.walkFrames);
        } else {
            // Auto flip si no hay ruta específica
            this.spritesCaminarIzquierda = new BufferedImage[this.spritesCaminar.length];
            for (int i = 0; i < this.spritesCaminar.length; i++) {
                if (this.spritesCaminar[i] != null)
                    this.spritesCaminarIzquierda[i] = flipImageHorizontalmente(this.spritesCaminar[i]);
            }
        }
    }

    public void actualizarDireccionConMouse(int mouseX) {
        int centroX = x + ancho / 2;
        // CORRECCIÓN: si el mouse está a la izquierda del centro -> IZQUIERDA
        if (mouseX < centroX) {
            direccionActual = Direccion.DERECHA;
        } else {
            direccionActual = Direccion.IZQUIERDA;
        }
    }

    public void actualizarAnguloDeDisparo(int mouseX, int mouseY) {
        int centroX = x + ancho / 2;
        int centroY = y + alto / 2;
        double dx = mouseX - centroX;
        double dy = mouseY - centroY;
        this.anguloDisparo = Math.atan2(dy, dx);
    }

    public void cargarSpritesIdleSimple(String ruta) {
        try {
            spriteIdleSimple = ImageIO.read(getClass().getClassLoader().getResource(ruta));
        } catch (IOException | IllegalArgumentException e) {
            System.out.println("No se pudo cargar el sprite idle: " + ruta);
        }
    }

    public void cargarSpritesIdleAnimacion(String rutaBase, String nombreAnimacion, int cantidad) {
        spritesIdleAnimacion = new BufferedImage[cantidad];
        for (int i = 0; i < cantidad; i++) {
            try {
                spritesIdleAnimacion[i] = ImageIO.read(
                        getClass().getClassLoader().getResource(rutaBase + "/" + nombreAnimacion + (i + 1) + ".png"));
            } catch (IOException | IllegalArgumentException e) {
                System.out.println("No se pudo cargar sprite idle animado: " + rutaBase + "/" + nombreAnimacion
                        + (i + 1) + ".png");
            }
        }
    }

    public void cargarSpritesDamage(String rutaBase, String nombreAnimacion, int cantidad) {
        spritesDamage = new BufferedImage[cantidad];
        for (int i = 0; i < cantidad; i++) {
            try {
                spritesDamage[i] = ImageIO.read(
                        getClass().getClassLoader().getResource(rutaBase + "/" + nombreAnimacion + (i + 1) + ".png"));
            } catch (IOException | IllegalArgumentException e) {
                System.out.println("La animacion no se pudo cargar");
            }
        }
    }

    public void cargarSpritesCaminar(String rutaBase, String nombreAnimacion, int cantidad) {
        spritesCaminar = new BufferedImage[cantidad];
        for (int i = 0; i < cantidad; i++) {
            try {
                spritesCaminar[i] = ImageIO.read(
                        getClass().getClassLoader().getResource(rutaBase + "/" + nombreAnimacion + (i + 1) + ".png"));
            } catch (IOException | IllegalArgumentException e) {
                System.out.println(
                        "No se pudo cargar el sprite caminar: " + rutaBase + "/" + nombreAnimacion + (i + 1) + ".png");
            }
        }
    }

    public void cargarSpritesCaminarIzquierda(String rutaBase, String nombreAnimacion, int cantidad) {
        spritesCaminarIzquierda = new BufferedImage[cantidad];
        for (int i = 0; i < cantidad; i++) {
            try {
                spritesCaminarIzquierda[i] = ImageIO.read(
                        getClass().getClassLoader().getResource(rutaBase + "/" + nombreAnimacion + (i + 1) + ".png"));
            } catch (IOException | IllegalArgumentException e) {
                System.out.println("No se pudo cargar el sprite caminar izquierda: " + rutaBase + "/" + nombreAnimacion
                        + (i + 1) + ".png");
            }
        }
    }

    public void iniciarAnimacionCaminar() {
        if (spritesCaminar == null || spritesCaminar.length == 0)
            return;
        estadoAnimacion = EstadoAnimacion.CAMINANDO;
        frameCaminarActual = 0;
        if (animacionCaminarTimer != null && animacionCaminarTimer.isRunning()) {
            animacionCaminarTimer.stop();
        }
        animacionCaminarTimer = new Timer((int) tiempoEntreFrames, e -> {
            frameCaminarActual++;
            if (frameCaminarActual >= spritesCaminar.length) {
                frameCaminarActual = 0;
            }
        });
        animacionCaminarTimer.start();
        if (animacionIdleTimer != null) {
            animacionIdleTimer.stop();
        }
    }

    public void iniciarAnimacionIdle() {
        if (spritesIdleAnimacion == null || spritesIdleAnimacion.length == 0)
            return;
        estadoAnimacion = EstadoAnimacion.IDLE;
        frameIdleActual = 0;
        if (animacionIdleTimer != null && animacionIdleTimer.isRunning()) {
            animacionIdleTimer.stop();
        }
        animacionIdleTimer = new Timer((int) tiempoFrmaesIdle, e -> {
            frameIdleActual++;
            if (frameIdleActual >= spritesIdleAnimacion.length) {
                frameIdleActual = 0;
            }
        });
        animacionIdleTimer.start();
        if (animacionCaminarTimer != null) {
            animacionCaminarTimer.stop();
        }
    }

    public void iniciarAnimacionDamage() {
        if (spritesDamage == null || spritesDamage.length == 0)
            return;
        estadoAnimacion = EstadoAnimacion.DAMAGE;
        frameDanoActual = 0;
        if (animacionDanoTimer != null && animacionDanoTimer.isRunning()) {
            animacionDanoTimer.stop();
        }
        animacionDanoTimer = new Timer((int) tiempoDamageFrames, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                frameDanoActual++;
                if (frameDanoActual >= spritesDamage.length) {
                    frameDanoActual = 0;
                    estadoAnimacion = EstadoAnimacion.IDLE;
                    iniciarAnimacionIdle();
                    animacionDanoTimer.stop();
                }
            }
        });
        animacionDanoTimer.start();
    }

    // Nuevo método para controlar la animación desde GameLoop
    public void setEstadoAnimacion(EstadoAnimacion estado) {
        if (this.estadoAnimacion == estado) return;
        this.estadoAnimacion = estado;
        if (estado == EstadoAnimacion.CAMINANDO) {
            iniciarAnimacionCaminar();
        } else if (estado == EstadoAnimacion.IDLE) {
            iniciarAnimacionIdle();
        } else if (estado == EstadoAnimacion.DAMAGE) {
            iniciarAnimacionDamage();
        }
    }

    public void actualizarEstadoAnimacion() {
        if (w || s || a || d) {
            if (estadoAnimacion != EstadoAnimacion.CAMINANDO && estadoAnimacion != EstadoAnimacion.DAMAGE) {
                iniciarAnimacionCaminar();
            }
            if (retardoIdleTimer != null && retardoIdleTimer.isRunning()) {
                retardoIdleTimer.stop();
            }
            esperandoIdle = false;
        } else if (estadoAnimacion != EstadoAnimacion.IDLE && estadoAnimacion != EstadoAnimacion.DAMAGE
                && !esperandoIdle) {
            esperandoIdle = true;
            estadoAnimacion = EstadoAnimacion.IDLE;
            frameIdleActual = 0;
            if (animacionCaminarTimer != null && animacionCaminarTimer.isRunning()) {
                animacionCaminarTimer.stop();
            }
            if (retardoIdleTimer != null && retardoIdleTimer.isRunning()) {
                retardoIdleTimer.stop();
            }
            retardoIdleTimer = new Timer(1000, e -> {
                iniciarAnimacionIdle();
                esperandoIdle = false;
            });
            retardoIdleTimer.setRepeats(false);
            retardoIdleTimer.start();
        }
    }

    public void disparar() {
        if (!puedeDisparar || getArma() == null)
            return;

        int centroX = x + ancho / 2;
        int centroY = y + alto / 2;

        double anguloBase = anguloDisparo;

        int offsetArma = 35;
        int puntaX = (int) (centroX + Math.cos(anguloBase) * offsetArma);
        int puntaY = (int) (centroY + Math.sin(anguloBase) * offsetArma) + 10;
        String tipoArma = getArma().getTipo();

        if (tipoArma.equals("escopeta")) {
            int numeroProyectiles = 5;
            double dispersion = Math.toRadians(20);
            synchronized (proyectiles) {
                for (int i = 0; i < numeroProyectiles; i++) {
                    double anguloDisparo = anguloBase - dispersion / 2 + i * (dispersion / (numeroProyectiles - 1));
                    proyectiles.add(new Proyectil(puntaX, puntaY, (int) (puntaX + Math.cos(anguloDisparo) * 1000),
                            (int) (puntaY + Math.sin(anguloDisparo) * 1000), getArma(), tipoArma));
                }
            }
        } else if (tipoArma.equals("nova")) {
            boolean agujeroNegroActivo = false;
            for (Proyectil p : proyectiles) {
                if (p.esAgujeroNegro() && !p.estaFinalizado()) {
                    agujeroNegroActivo = true;
                    break;
                }
            }
            if (agujeroNegroActivo)
                return;

            Proyectil agujero = new Proyectil(puntaX, puntaY, (int) (puntaX + Math.cos(anguloBase) * 1000),
                    (int) (puntaY + Math.sin(anguloBase) * 1000), getArma(), "nova");
            agujero.setAgujeroNegro(true);

            if (getArma().getNivel() >= 3) {
                agujero.cargarSprites("estrellan", 10, "blackhole", false);
                agujero.cargarSprites("estrella", 12, "blackmII", true);
            } else {
                agujero.cargarSprites("estrellan", 10, "supernovan", false);
                agujero.cargarSprites("estrella", 11, "nova", true);
            }

            synchronized (proyectiles) {
                proyectiles.add(agujero);
            }
        } else {
            String tipoProyectil = getArma().getTipo();
            synchronized (proyectiles) {
                // Si la pistola tiene agujero negro activado
                if (getArma().isDisparaAgujeroNegro()) {
                    Proyectil p = new Proyectil(puntaX, puntaY,
                        (int)(puntaX + Math.cos(anguloBase) * 1000),
                        (int)(puntaY + Math.sin(anguloBase) * 1000),
                        getArma(), true, tipoProyectil); // true = esAgujeroNegro
                    p.cargarSprites("estrellan", 10, "blackhole", false);
                    p.cargarSprites("estrella", 12, "blackmII", true);
                    proyectiles.add(p);
                } else {
                    proyectiles.add(new Proyectil(puntaX, puntaY,
                        (int)(puntaX + Math.cos(anguloBase) * 1000),
                        (int)(puntaY + Math.sin(anguloBase) * 1000),
                        getArma(), tipoProyectil));
                }
            }
        }
        getArma().dispararAnimacion();

    }

    // --- SISTEMA DE GADGETS ---
    public int cantidadGranadas = 0;
    public int cantidadImanes = 0;

    public void comprarGadget(String tipo) {
        if (tipo.equals("granada")) {
            cantidadGranadas += 2;
        } else if (tipo.equals("iman")) {
            cantidadImanes += 2;
        }
    }

    public boolean usarIman() {
        if (cantidadImanes > 0) {
            cantidadImanes--;
            return true;
        }
        return false;
    }

    public void lanzarGranada() {
        if (cantidadGranadas <= 0)
            return;

        cantidadGranadas--;

        int centroX = x + ancho / 2;
        int centroY = y + alto / 2;
        double anguloBase = anguloDisparo;
        int offsetArma = 35;
        int puntaX = (int) (centroX + Math.cos(anguloBase) * offsetArma);
        int puntaY = (int) (centroY + Math.sin(anguloBase) * offsetArma) + 10;

        // Creamos un arma temporal o pasamos null si Proyectil lo permite,
        // pero Proyectil usa 'arma' para daño. Crearemos un arma dummy.
        Arma granadaDummy = new Arma("granada");
        // Configurar daño de granada si es necesario, o dejar base.

        synchronized (proyectiles) {
            proyectiles.add(new Proyectil(puntaX, puntaY, (int) (puntaX + Math.cos(anguloBase) * 600),
                    (int) (puntaY + Math.sin(anguloBase) * 600), granadaDummy, "granada"));
        }
    }

    public double distanciaA(Enemigo e) {
        double dx = (e.getX() + e.getAncho() / 2) - (x + ancho / 2);
        double dy = (e.getY() + e.getAlto() / 2) - (y + alto / 2);
        return Math.sqrt(dx * dx + dy * dy);
    }

    public void obtenerMoneda(Moneda m) {
        if (m != null) {
            numeroMonedas += 1;
        }
    }

    public void obtenerMoneda(int cantidad) {
        numeroMonedas += cantidad;
    }

    public void restarMonedas(int cantidad) {
        if (cantidad <= numeroMonedas) {
            numeroMonedas -= cantidad;
        }
    }

    public void recibirDanio(int cantidad) {
        if (estaMuerto())
            return;
        vida -= cantidad;
        if (vida <= 0) {
            vida = 0;
            // Podrías poner aquí el cambio de estado de muerte si lo necesitas
        }
        iniciarAnimacionDamage(); // Llama a la animación de daño aquí
    }


    public void aplicarKnockback(int enemigoX, int enemigoY, double fuerza) {
        double dx = this.posX - enemigoX;
        double dy = this.posY - enemigoY;
        double distancia = Math.hypot(dx, dy);

        if (distancia == 0) return;

        // IMPORTANTE: La fuerza debe ser coherente con la escala de tiempo.
        // Si antes usabas 50, prueba con un valor que se sienta bien al multiplicarse por deltaTime.
        this.knockbackX = (dx / distancia) * fuerza;
        this.knockbackY = (dy / distancia) * fuerza;
    }

    public boolean estaMuerto() {
        return vida <= 0;
    }

    public void update(int panelWidth, int panelHeight, Tienda tienda, boolean tiendaActiva, double deltaTime) {
        if (gameLoop != null && gameLoop.enCinematica) {
            this.x = (int) Math.round(posX);
            this.y = (int) Math.round(posY);
            return;
        }

        // 1. Manejo del Dash (igual que antes)
        if (isDashing) {
            dashTimeLeft -= deltaTime;
            if (dashTimeLeft <= 0) isDashing = false;
        }

        // 2. Movimiento normal
        mover(panelWidth, panelHeight, tienda, tiendaActiva, deltaTime);

        // 3. PROCESAMIENTO DE KNOCKBACK LIMPIO
        // Aplicamos el knockback como una velocidad constante ajustada al tiempo
        this.posX += knockbackX * deltaTime; 
        this.posY += knockbackY * deltaTime;

        // 4. FRICCIÓN (La clave de la fluidez)
        // En lugar de una fricción fija de 0.85 (que depende de los FPS), 
        // usamos una interpolación lineal o una potencia basada en el tiempo.
        double factorFriccion = Math.pow(0.01, deltaTime); // Reduce el 99% de la fuerza en 1 segundo
        knockbackX *= factorFriccion;
        knockbackY *= factorFriccion;

        // Si la fuerza es muy pequeña, la cortamos para evitar cálculos infinitos
        if (Math.abs(knockbackX) < 1.0) knockbackX = 0;
        if (Math.abs(knockbackY) < 1.0) knockbackY = 0;

        // 5. Límites y Sincronización
        posX = Math.max(0, Math.min(posX, panelWidth - ancho));
        posY = Math.max(0, Math.min(posY, panelHeight - alto));

        this.x = (int) Math.round(posX);
        this.y = (int) Math.round(posY);

        actualizarEstadoAnimacion();
    }

    public void mover(int worldW, int worldH, Tienda tienda, boolean tiendaActiva, double deltaTime) {
        // 1. Guardamos la posición anterior por si hay colisión con la tienda
        double viejaPosX = posX;
        double viejaPosY = posY;

        double movimiento;

        if (isDashing) {
            movimiento = DASH_SPEED * deltaTime;
            if (dashDirX != 0 && dashDirY != 0) {
                movimiento /= Math.sqrt(2); 
            }
            posX += dashDirX * movimiento;
            posY += dashDirY * movimiento;
        } else {
            movimiento = velocidad * deltaTime;
            // Movimiento normal sumando a las variables decimales
            if (w) posY -= movimiento;
            if (s) posY += movimiento;
            if (a) posX -= movimiento;
            if (d) posX += movimiento;
        }

        // 2. Límites del mapa (Clamping) sobre las variables decimales
        posX = Math.max(0, Math.min(worldW - ancho, posX));
        posY = Math.max(0, Math.min(worldH - alto, posY));

        // 3. Colisión con la tienda
        if (tiendaActiva && tienda != null) {
            // Comprobamos la colisión usando la posición decimal actual convertida a int
            if (colisiona((int) Math.round(posX), (int) Math.round(posY), tienda)) {
                posX = viejaPosX;
                posY = viejaPosY;
            }
        }

        // NOTA: NO actualices this.x ni this.y aquí. 
        // Deja que el método update() lo haga al final después de sumar el knockback.
    }

    private boolean colisiona(int nuevoX, int nuevoY, Tienda tienda) {
        return nuevoX < tienda.getX() + tienda.getAncho() &&
                nuevoX + ancho > tienda.getX() &&
                nuevoY < tienda.getY() + tienda.getAlto() &&
                nuevoY + alto > tienda.getY();
    }

    public void drawPlayer(Graphics g) {
        Graphics2D g2d = (Graphics2D) g.create();
        
        // Antialiasing para suavizar rotaciones y escalados
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        int centerX = x + ancho / 2;
        int centerY = y + alto / 2;

        // --- 1. LÓGICA DE JUICE (BOBBING, TILT Y DASH) ---
        double offsetBobbing = 0;
        double anguloTilt = 0;
        double scaleX = 1.0;
        double scaleY = 1.0;

        if (isDashing) {
            // Efecto Squash & Stretch extremo durante el Dash
            scaleX = 1; 
            scaleY = 0.8;
        } else if (w || s || a || d) {
            // Balanceo vertical tipo Brotato al caminar
            offsetBobbing = Math.sin(System.currentTimeMillis() * 0.012) * 4;
            
            // Inclinación leve según la dirección horizontal (velX)
            // Usamos una aproximación de velX basada en las teclas presionadas
            double simulacionVelX = (d ? 1 : 0) - (a ? 1 : 0);
            anguloTilt = Math.toRadians(simulacionVelX * 8); 
        }

        // --- 2. DIBUJAR SOMBRA (Centrada y abajo) ---
        int anchoSombra = (int)(ancho * 1.0);
        int sombraX = centerX - (anchoSombra / 2);
        // Bajamos la sombra 12px después de los pies
        int sombraY = centerY + (alto / 2) + 3; 
        
        g2d.setColor(new Color(0, 0, 0, 50)); 
        g2d.fillOval(sombraX, sombraY, anchoSombra, 10);

        // --- 3. SELECCIÓN DE SPRITE 
        BufferedImage spriteAUsar = null;

        if (direccionActual == Direccion.DERECHA) {
            if (estadoAnimacion == EstadoAnimacion.CAMINANDO) {
                spriteAUsar = (spritesCaminar != null && spritesCaminar.length > 0) ? spritesCaminar[frameCaminarActual] : null;
            } else if (estadoAnimacion == EstadoAnimacion.IDLE) {
                spriteAUsar = (spritesIdleAnimacion != null && spritesIdleAnimacion.length > 0) ? spritesIdleAnimacion[frameIdleActual] : spriteIdleSimple;
            } else if (estadoAnimacion == EstadoAnimacion.DAMAGE) {
                spriteAUsar = (spritesDamage != null && spritesDamage.length > 0) ? spritesDamage[frameDanoActual] : null;
            }
        } else {
            if (estadoAnimacion == EstadoAnimacion.CAMINANDO) {
                spriteAUsar = (spritesCaminarIzquierda != null && spritesCaminarIzquierda.length > 0) ? spritesCaminarIzquierda[frameCaminarActual] : null;
            } else if (estadoAnimacion == EstadoAnimacion.IDLE) {
                BufferedImage base = (spritesIdleAnimacion != null && spritesIdleAnimacion.length > 0) ? spritesIdleAnimacion[frameIdleActual] : spriteIdleSimple;
                spriteAUsar = flipImageHorizontalmente(base);
            } else if (estadoAnimacion == EstadoAnimacion.DAMAGE) {
                spriteAUsar = (spritesDamage != null && spritesDamage.length > 0) ? flipImageHorizontalmente(spritesDamage[frameDanoActual]) : null;
            }
        }

        // --- 4. APLICAR TRANSFORMACIONES AL CUERPO ---
        g2d.translate(centerX, centerY + (int)offsetBobbing);
        g2d.rotate(anguloTilt);
        g2d.scale(scaleX, scaleY);

        // Si está en dash, lo dibujamos un poco transparente para efecto de velocidad
        if (isDashing) {
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.8f));
        }

        // --- 5. DIBUJAR CUERPO ---
        if (spriteAUsar != null) {
            g2d.drawImage(spriteAUsar, -spriteAncho / 2, -spriteAlto / 2, spriteAncho, spriteAlto, null);
        } else {
            g2d.setColor(Color.white);
            g2d.fillRoundRect(-ancho / 2, -alto / 2, ancho, alto, 10, 10);
        }

        g2d.dispose();

        // --- 6. DIBUJAR ARMA (Fuera del transform del cuerpo pero con Bobbing) ---
        if (mostrarArma && getArma() != null) {
            // Pasamos el offsetBobbing para que el arma "flote" junto al cuerpo
            getArma().dibujar(g, x, (int)(y + offsetBobbing), ancho, alto, anguloDisparo);
        }
    }

    private BufferedImage flipImageHorizontalmente(BufferedImage original) {
        if (original == null)
            return null;
        BufferedImage flipped = new BufferedImage(original.getWidth(), original.getHeight(), original.getType());
        Graphics2D g = flipped.createGraphics();
        g.drawImage(original, original.getWidth(), 0, -original.getWidth(), original.getHeight(), null);
        g.dispose();
        return flipped;
    }

    public void cambiarArma(int indice) {
        if (indice >= 0 && indice < inventario.length && inventario[indice] != null) {
            armaSeleccionada = indice;
        }
    }

    public boolean agregarArma(Arma nuevaArma) {
        for (int i = 0; i < inventario.length; i++) {
            if (inventario[i] == null) {
                inventario[i] = nuevaArma;
                return true;
            }
        }
        return false;
    }

    public int getX() {
        return x;
    }

    public void setX(int newX) {
        this.posX = newX;
        this.x = newX;
    }

    public int getY() {
        return y;
    }

    public void setY(int newY) {
        this.posY = newY;
        this.y = newY;
    }

    public int getAncho() {
        return ancho;
    }

    public int getAlto() {
        return alto;
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int key = e.getKeyCode();

        switch (key) {
            case KeyEvent.VK_W -> w = true;
            case KeyEvent.VK_S -> s = true;
            case KeyEvent.VK_A -> a = true;
            case KeyEvent.VK_D -> d = true;
            case KeyEvent.VK_1 -> cambiarArma(0);
            case KeyEvent.VK_2 -> cambiarArma(1);
            case KeyEvent.VK_3 -> cambiarArma(2);
            case KeyEvent.VK_SPACE-> intentarDash();
        }
    }

    private void intentarDash() {
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastDashTime < DASH_COOLDOWN * 1000)
            return;
        if (isDashing)
            return;

        // Determinar dirección del dash basada en las teclas presionadas
        dashDirX = 0;
        dashDirY = 0;
        if (w)
            dashDirY = -1;
        if (s)
            dashDirY = 1;
        if (a)
            dashDirX = -1;
        if (d)
            dashDirX = 1;

        // Solo hacer dash si hay alguna dirección presionada
        if (dashDirX != 0 || dashDirY != 0) {
            isDashing = true;
            dashTimeLeft = DASH_DURATION;
            lastDashTime = currentTime;
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int key = e.getKeyCode();

        switch (key) {
            case KeyEvent.VK_W -> w = false;
            case KeyEvent.VK_S -> s = false;
            case KeyEvent.VK_A -> a = false;
            case KeyEvent.VK_D -> d = false;
        }
    }

    public Arma getArma() {
        return inventario[armaSeleccionada];
    }

    public int getMonedas() {
        return numeroMonedas;
    }

    public int getInventarioLength() {
        return inventario.length;
    }

    public int getArmaSeleccionada() {
        return armaSeleccionada;
    }

    public Arma[] getInventario() {
        return inventario;
    }

    public String getArmaEnSlot(int indice) {
        if (indice >= 0 && indice < inventario.length && inventario[indice] != null) {
            return inventario[indice].getTipo();
        } else {
            return "Vacío";
        }
    }

    public int getVida() {
        return vida;
    }

    public void setVida(int vida) {
        this.vida = vida;
    }

    public void resetPosition(int nuevoX, int nuevoY) {
        this.x = nuevoX;
        this.y = nuevoY;
    }

    public boolean agregarArmaInventario(Arma arma) {
        for (int i = 0; i < inventario.length; i++) {
            if (inventario[i] == null) {
                inventario[i] = arma;
                return true;
            }
        }
        return false;
    }

    public void setVelocidad(int vel) {
        this.velocidad = vel;
    }

    // Getters para multijugador
    public boolean isW() {
        return w;
    }

    public boolean isS() {
        return s;
    }

    public boolean isA() {
        return a;
    }

    public boolean isD() {
        return d;
    }

    public double getAnguloDisparo() {
        return anguloDisparo;
    }
}
