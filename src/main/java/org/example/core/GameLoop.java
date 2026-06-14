package org.example.core;

import org.example.entities.*;
import org.example.entities.enemies.*;
import org.example.entities.collectibles.*;
import org.example.entities.weapons.Arma;
import org.example.ui.Tienda;
import org.example.util.ObjectPool;
import org.example.config.TrophyManager;
import org.example.config.SaveManager;
import org.example.config.SaveData;

import org.example.view.Render;
import org.example.ui.SkinSelector;
import org.example.ui.MenuMap;
import org.example.core.cutscenes.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class GameLoop extends JFrame implements KeyListener {

    private Thread gameThread;
    private boolean running = false;
    private int frames = 0;
    private long lastTime;
    private long fpsTimer = 0;
    public int fpsActual = 0;
    public boolean enPausa = false;
    protected boolean mensajeYaMostrado = false;

    private final ObjectPool<Enemigo> poolEnemigos = new ObjectPool<>(Enemigo::new);
    private final ObjectPool<EnemigoL> poolEnemigosLentos = new ObjectPool<>(EnemigoL::new);
    private final ObjectPool<EnemigoX> poolEnemigosX = new ObjectPool<>(EnemigoX::new);
    private final ObjectPool<EnemigoV> poolEnemigosV = new ObjectPool<>(EnemigoV::new);
    private final ObjectPool<EnemigoG> poolEnemigosG = new ObjectPool<>(EnemigoG::new);
    private final ObjectPool<EnemigoS> poolEnemigoS = new ObjectPool<>(EnemigoS::new);

    public boolean descuentoActivo = false;
    public final int DURACION_DESCUENTO_MS = 10000;
    public final TrophyManager trophies = new TrophyManager();

    public final ArrayList<Enemigo> enemigos = new ArrayList<>();
    public final ArrayList<Proyectil> proyectiles = new ArrayList<>();
    public final ArrayList<ProyectilRoca> proyectilesEnemigos = new ArrayList<>();
    public final ArrayList<Moneda> monedas = new ArrayList<>();
    public final ArrayList<PowerUp> powerUps = new ArrayList<>();
    public final ArrayList<CajaMisteriosa> cajasMisteriosas = new ArrayList<>();

    private long lastCajaSpawnTime = 20;
    private static final long CAJA_SPAWN_INTERVAL = 30_000;

    public Jugador jugador;
    public Render render;
    public Tienda tienda;
    public final Random random = new Random();
    public static final int WORLD_W = 2000, WORLD_H = 2000;

    public boolean jugadorMuerto = false;
    public boolean jugadorDerribado = false;
    public long tiempoDerribado = 0;
    public boolean esperandoNuevaRonda = false;
    public boolean tiendaActiva = false;
    public boolean enCinematica = false;
    public CutsceneManager cutsceneManager;

    public int oleada = 1;
    public int EnemiLimit = 40;
    public int enemigosEnPantalla = 500;
    public int enemigosGenerados = 0;
    public int segundosRestantes;
    public boolean hitbox, chat;

    private boolean curacionUsada = false;
    protected MiniBoss miniBossActual = null;
    private boolean rondaMiniBoss = false;

    public long tiempoMostrarMensaje = 0;
    public String mensajePowerUp = "";
    public final int DURACION_MENSAJE = 4000;
    public long tiempoFinDescuento = 0;
    public String nombreJugador = "";

    private long lastEnemySpawnTime = 0;
    private final int ENEMY_SPAWN_INTERVAL = 400;
    private long lastRoundCheckTime = 0;
    private final int ROUND_CHECK_INTERVAL = 1000;
    private long discountEndTime = 0;
    private long lastRockAttackTriggerTime = 0;
    private final int ROCK_ATTACK_INTERVAL = 10000; // 10 segundos

    private boolean mousePressed = false;
    private long lastShotTime = 0;
    private String playerId = "local";
    protected boolean enLobby = false;

    private JPanel miniMap;

    private Cursor blankCursor;
    private Cursor defaultCursor;
    private boolean lastEnCinematica = false;

    public GameLoop(String nombreJugador, boolean cargarPartida) {
        try {
            BufferedImage cursorImg = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            blankCursor = Toolkit.getDefaultToolkit().createCustomCursor(cursorImg, new Point(0, 0), "blank cursor");
        } catch (Exception e) {
            blankCursor = Cursor.getDefaultCursor();
        }
        defaultCursor = Cursor.getDefaultCursor();

        System.setProperty("java.net.preferIPv4Stack", "true");
        this.nombreJugador = nombreJugador;
        setTitle("OleadaGame");
        setSize(950, 600);
        setLocationRelativeTo(null);
        setResizable(false);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        addKeyListener(this);
        setFocusable(true);

        tienda = new Tienda(WORLD_W / 2, WORLD_H / 2);
        jugador = new Jugador(600, 600, proyectiles, enemigos, this);
        cargarSpritesJugador(jugador);

        render = new Render(jugador, enemigos, proyectiles, this, monedas, tienda, WORLD_W, WORLD_H);
        render.setProyectilesEnemigos(proyectilesEnemigos);
        add(render);

        render.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (tienda.isVisible()) {
                    if (e.getButton() == MouseEvent.BUTTON1) {
                        tienda.manejarPresionMouse(e.getX(), e.getY());
                    }
                    // click derecho no hace nada aquí
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {

                GameLoop.this.setMousePressed(false);
                if (jugador.getArma() != null) {
                    jugador.getArma().detenerAnimacionDisparo();
                }
                if (tienda.isVisible()) {
                    if (e.getButton() == MouseEvent.BUTTON1) {
                        tienda.manejarSoltarMouse(e.getX(), e.getY(), jugador);
                    } else if (e.getButton() == MouseEvent.BUTTON3) {
                        tienda.manejarClickDerecho(e.getX(), e.getY(), jugador);
                    }
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON3)
                    return;
                if (tienda.isVisible()) {
                    tienda.manejarClick(e.getX(), e.getY(), jugador, GameLoop.this);
                    return;
                }
                if (render.botonSalirVisible) {
                    Rectangle btn = render.getBotonSalirRect();
                    if (btn != null && btn.contains(e.getPoint())) {
                        dispose();
                        new MenuMap(nombreJugador).setVisible(true);
                    }
                }
            }
        });

        render.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                if (enCinematica) return;
                boolean handCursor = false;
                if (tienda.isVisible()) {
                    tienda.manejarHover(e.getX(), e.getY());
                    if (tienda.isHoveringInteractive())
                        handCursor = true;
                }
                if (!handCursor && render.botonSalirVisible) {
                    Rectangle btn = render.getBotonSalirRect();
                    if (btn != null && btn.contains(e.getPoint()))
                        handCursor = true;
                }
                if (handCursor)
                    render.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
                else
                    render.setCursor(defaultCursor);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (enCinematica) return;
                if (tienda.isVisible()) {
                    tienda.manejarArrastreMouse(e.getX(), e.getY());
                    render.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
                }
            }
        });

        initMiniMap();
        getLayeredPane().add(miniMap, JLayeredPane.PALETTE_LAYER);

        cutsceneManager = new CutsceneManager(this);

        if (cargarPartida) {
            cargarPartida();
        } else {
            initIntro();
        }
        iniciarBucleJuego();
        setVisible(true);
    }

    private void initIntro() {
        final Enemigo[] enemigoRef = { null };

        enCinematica = true;
        jugador.puedeDisparar = false;
        jugador.mostrarArma = false;
        jugador.setX(-100);
        jugador.setY(WORLD_H / 2);

        Cutscene intro = new Cutscene();

        // 1. Jugador entra caminando
        intro.addAction(new WaitAction(1.0));
        intro.addAction(new MoveEntityAction(jugador, WORLD_W / 2, WORLD_H / 2, 3.0));
        intro.addAction(new WaitAction(0.5));

        // 2. Diálogos de ambientación
        intro.addAction(new DialogAction(cutsceneManager, "¿Que es este lugar...", 2.0));
        intro.addAction(new WaitAction(0.3));
        intro.addAction(new DialogAction(cutsceneManager, "Todo se ve vacío...", 2.0));
        intro.addAction(new WaitAction(0.5));

        // 3. Spawn del enemigo
        intro.addAction(new FunctionAction(() -> {
            Enemigo enemigo = poolEnemigos.obtain();
            enemigo.reset(WORLD_W / 2 + 500, WORLD_H / 2, oleada, enemigos, powerUps, jugador);
            cargarSpritesEnemigo(enemigo);
            synchronized (enemigos) {
                enemigos.add(enemigo);
            }
            enemigoRef[0] = enemigo;
            enemigosGenerados++;
        }));

        // 4. Enemigo se acerca lentamente + diálogo
        intro.addAction(new ParallelAction(
                new MoveEntityAction(enemigoRef, WORLD_W / 2 + 150, WORLD_H / 2, 4.0),
                new DialogAction(cutsceneManager, "¿Que es eso?!", 2.0)));

        // 5. Aparece el arma
        intro.addAction(new FunctionAction(() -> {
            cutsceneManager.isWeaponOnFloor = true;
            cutsceneManager.weaponX = WORLD_W / 2 - 80;
            cutsceneManager.weaponY = WORLD_H / 2 - 80;
        }));

        // 6. CÁMARA LENTA — zoom al arma mientras enemigo sigue acercándose
        // todo ocurre a 40% de velocidad, dando sensación cinematográfica
        intro.addAction(new SlowMotionAction(0.4,
                new ZoomAction(cutsceneManager, WORLD_W / 2 - 80, WORLD_H / 2 - 80, 2.2, 1.5),
                new MoveEntityAction(enemigoRef, WORLD_W / 2 + 80, WORLD_H / 2, 1.5),
                new DialogAction(cutsceneManager, "¡Ahí hay un arma!!", 1.0)));

        // 7. Vuelve a velocidad normal — jugador corre al arma, zoom out, enemigo se
        // lanza
        intro.addAction(new ParallelAction(
                new MoveEntityAction(jugador, WORLD_W / 2 - 80, WORLD_H / 2 - 80, 1.5),
                new MoveEntityAction(enemigoRef, WORLD_W / 2 + 30, WORLD_H / 2, 1.5),
                new ZoomAction(cutsceneManager, WORLD_W / 2, WORLD_H / 2, 1.0, 1.5)));

        // 8. Jugador recoge el arma
        intro.addAction(new FunctionAction(() -> {
            cutsceneManager.isWeaponOnFloor = false;
            jugador.mostrarArma = true;
            jugador.puedeDisparar = true;
        }));

        intro.addAction(new WaitAction(0.2));

        // 9. Jugador dispara — enemigo muere
        intro.addAction(new FunctionAction(() -> {
            if (enemigoRef[0] != null)
                enemigoRef[0].recibirDanio(9999);
        }));

        intro.addAction(new WaitAction(0.6));

        // 10. Limpiar enemigos
        intro.addAction(new FunctionAction(() -> {
            synchronized (enemigos) {
                enemigos.clear();
            }
            enemigosGenerados = 0;
        }));

        // 11. Cuenta regresiva 3..2..1 antes de empezar
        intro.addAction(new FunctionAction(() -> render.mostrarMensaje("¡Prepárate!", 900)));
        intro.addAction(new WaitAction(1.0));

        intro.addAction(new FunctionAction(() -> render.mostrarMensaje("3", 900)));
        intro.addAction(new WaitAction(1.0));

        intro.addAction(new FunctionAction(() -> render.mostrarMensaje("2", 900)));
        intro.addAction(new WaitAction(1.0));

        intro.addAction(new FunctionAction(() -> render.mostrarMensaje("1", 900)));
        intro.addAction(new WaitAction(1.0));

        intro.addAction(new FunctionAction(() -> render.mostrarMensaje("¡A sobrevivir!", 1500)));

        //final de initIntro
        intro.addAction(new FunctionAction(() -> {
            synchronized (enemigos) { enemigos.clear(); }
            enemigosGenerados = 0;
        }));

        cutsceneManager.startCutscene(intro);
    }

    private void initMiniMap() {
        miniMap = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Fondo con efecto de cristal oscuro y profundidad
                g2.setColor(new Color(10, 15, 25, 230));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);

                // Cuadrícula táctica sutil
                g2.setColor(new Color(0, 200, 255, 15));
                for (int i = 0; i < getWidth(); i += 25)
                    g2.drawLine(i, 0, i, getHeight());
                for (int i = 0; i < getHeight(); i += 25)
                    g2.drawLine(0, i, getWidth(), i);

                // Borde con efecto de escaneo neón azul
                g2.setStroke(new BasicStroke(2.5f));
                g2.setColor(new Color(0, 180, 255, 180));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 20, 20);

                // Línea de escaneo vertical (Efecto radar)
                float scanPos = (System.currentTimeMillis() % 2000) / 2000f;
                int sy = (int) (scanPos * getHeight());
                g2.setColor(new Color(0, 255, 255, 30));
                g2.fillRect(0, sy, getWidth(), 3);

                double scaleX = (double) getWidth() / WORLD_W;
                double scaleY = (double) getHeight() / WORLD_H;

                // Dibujar Enemigos (Puntos rojos con brillo)
                synchronized (enemigos) {
                    for (Enemigo e : enemigos) {
                        int ex = (int) (e.getX() * scaleX);
                        int ey = (int) (e.getY() * scaleY);
                        // Brillo exterior del enemigo
                        g2.setColor(new Color(255, 0, 0, 80));
                        g2.fillOval(ex - 2, ey - 2, 6, 6);
                        // Centro del enemigo
                        g2.setColor(new Color(255, 50, 50));
                        g2.fillOval(ex - 1, ey - 1, 3, 3);
                    }
                }

                // Dibujar Jugador (Icono tipo cursor de radar)
                if (jugador != null) {
                    int px = (int) (jugador.getX() * scaleX);
                    int py = (int) (jugador.getY() * scaleY);

                    // Halo pulsante
                    float pulse = (float) (Math.abs(Math.sin(System.currentTimeMillis() / 300.0)));
                    g2.setColor(new Color(0, 255, 150, (int) (40 + pulse * 60)));
                    g2.fillOval(px - 7, py - 7, 14, 14);

                    // Punto central brillante
                    g2.setColor(new Color(0, 255, 100));
                    g2.fillOval(px - 3, py - 3, 7, 7);
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(1f));
                    g2.drawOval(px - 3, py - 3, 7, 7);
                }
            }
        };
        miniMap.setOpaque(false);
        miniMap.setFocusable(false);
        miniMap.setBounds(815, 15, 110, 110);
    }

    public GameLoop(String nombreJugador) {
        this(nombreJugador, false);
    }

    private void cargarSpritesJugador(Jugador jugador) {
        String skin = SkinSelector.getSavedSkin();
        jugador.setSkin(skin);
    }

    private void iniciarBucleJuego() {
        running = true;
        gameThread = new Thread(() -> {
            lastTime = System.nanoTime();
            fpsTimer = System.currentTimeMillis();
            while (running) {
                long now = System.nanoTime();
                double deltaTime = (now - lastTime) / 1_000_000_000.0;
                lastTime = now;
                if (!enPausa) {
                    update(System.currentTimeMillis(), deltaTime);
                    render.repaint();
                    if (miniMap != null)
                        miniMap.repaint();
                }
                frames++;
                if (System.currentTimeMillis() - fpsTimer >= 1000) {
                    fpsActual = frames;
                    frames = 0;
                    fpsTimer += 1000;
                }
                try {
                    Thread.sleep(1);
                } catch (InterruptedException ignored) {
                }

            }
        });
        gameThread.setPriority(Thread.MAX_PRIORITY);
        gameThread.start();
    }

    private void generarCajaMisteriosa(long currentTime) {
        if (cajasMisteriosas.size() < 3 &&
                (currentTime - lastCajaSpawnTime) >= CAJA_SPAWN_INTERVAL) {
            int x = 100 + random.nextInt(WORLD_W - 200);
            int y = 100 + random.nextInt(WORLD_H - 200);
            cajasMisteriosas.add(new CajaMisteriosa(x, y));
            lastCajaSpawnTime = currentTime;
        }
    }

    private void actualizarCajasMisteriosas(long currentTime) {
        synchronized (cajasMisteriosas) {
            Iterator<CajaMisteriosa> it = cajasMisteriosas.iterator();
            while (it.hasNext()) {
                CajaMisteriosa caja = it.next();
                caja.actualizar(0);
                if (caja.estaExpirada() || caja.isAbierta()) {
                    it.remove();
                }
            }
        }
    }

    private void update(long currentTime, double deltaTime) {
        if (enCinematica != lastEnCinematica) {
            if (enCinematica) {
                render.setCursor(blankCursor);
            } else {
                render.setCursor(defaultCursor);
            }
            lastEnCinematica = enCinematica;
        }

        if (enCinematica) {
            cutsceneManager.update(deltaTime);
            jugador.update(WORLD_W, WORLD_H, tienda, esperandoNuevaRonda, deltaTime);
            // Actualizar animación de enemigos cinemáticos manualmente
            synchronized (enemigos) {
                for (Enemigo e : enemigos) {
                    e.actualizarAnimacionManual(deltaTime);
                }
            }
            return;
        }

        boolean mundoActivo = !enPausa && !tiendaActiva;
        boolean jugadorPuedeActuar = (!enPausa && !jugadorMuerto && !jugadorDerribado);

        if (jugadorPuedeActuar)
            jugador.update(WORLD_W, WORLD_H, tienda, esperandoNuevaRonda, deltaTime);

        if (mundoActivo) {
            actualizarEnemigos(deltaTime);
            actualizarProyectiles(deltaTime);
            actualizarProyectilesEnemigos(deltaTime);
            actualizarCajasMisteriosas(currentTime);
            generarCajaMisteriosa(currentTime);
            actualizarPowerUps();
            actualizarMonedas();
            render.getParticleSystem().update(deltaTime);

            if (descuentoActivo && currentTime >= discountEndTime) {
                descuentoActivo = false;
                tienda.setDescuentoActivo(false);
            }

            if (jugadorPuedeActuar && mousePressed) {
                Arma armaActual = jugador.getArma();
                if (armaActual != null && (currentTime - lastShotTime >= armaActual.getVelocidadDisparo())) {
                    jugador.disparar();
                    lastShotTime = currentTime;
                }
            }
            generarEnemigos(currentTime);
            gestionarRonda(currentTime);
            gestionarAtaqueRoca(currentTime);
        } else if (!enPausa && descuentoActivo && currentTime >= discountEndTime) {
            descuentoActivo = false;
            tienda.setDescuentoActivo(false);
        }
        if (jugador.estaMuerto())
            jugadorMuerto = true;
    }

    public void setMousePressed(boolean mousePressed) {
        this.mousePressed = mousePressed;
    }

    private void generarEnemigos(long currentTime) {
        if (enemigosGenerados < EnemiLimit && enemigos.size() < enemigosEnPantalla
                && (currentTime - lastEnemySpawnTime) >= ENEMY_SPAWN_INTERVAL) {
            int x = random.nextInt(WORLD_W - 50);
            int y = random.nextInt(WORLD_H - 50);
            Enemigo enemigo;
            int tipoEnemigo = random.nextInt(100);

            if (oleada < 5) {
                // Lógica para rondas iniciales
                if (oleada >= 3 && tipoEnemigo < 15) { // 15% Vampiro
                    enemigo = poolEnemigosV.obtain();
                    enemigo.reset(x, y, oleada, enemigos, powerUps, jugador);
                    cargarSpritesEnemigo(enemigo);
                } else if (oleada >= 3 && tipoEnemigo < 30) { // 15% Espectro (EnemigoG)
                    enemigo = poolEnemigosG.obtain();
                    enemigo.reset(x, y, oleada, enemigos, powerUps, jugador);
                    cargarSpritesEnemigo(enemigo);
                } else if (tipoEnemigo < 65) {
                    enemigo = poolEnemigos.obtain();
                    enemigo.reset(x, y, oleada, enemigos, powerUps, jugador);
                    cargarSpritesEnemigo(enemigo);
                } else {
                    enemigo = poolEnemigosLentos.obtain();
                    enemigo.reset(x, y, oleada, enemigos, powerUps, jugador);
                }
            } else {
                // Lógica para ronda 5 en adelante

                if (tipoEnemigo < 10) {
                    enemigo = poolEnemigoS.obtain();
                    enemigo.reset(x, y, oleada, enemigos, powerUps, jugador);
                } else if (tipoEnemigo < 25) {
                    enemigo = poolEnemigos.obtain();
                    enemigo.reset(x, y, oleada, enemigos, powerUps, jugador);
                    cargarSpritesEnemigo(enemigo);
                } else if (tipoEnemigo < 45) {
                    enemigo = poolEnemigosLentos.obtain();
                    enemigo.reset(x, y, oleada, enemigos, powerUps, jugador);
                } else if (tipoEnemigo < 65) {
                    enemigo = poolEnemigosX.obtain();
                    enemigo.reset(x, y, oleada, enemigos, powerUps, jugador);
                } else if (tipoEnemigo < 85) {
                    enemigo = poolEnemigosV.obtain();
                    enemigo.reset(x, y, oleada, enemigos, powerUps, jugador);
                    cargarSpritesEnemigo(enemigo);
                } else {
                    enemigo = poolEnemigosG.obtain(); // Espectro en niveles altos
                    enemigo.reset(x, y, oleada, enemigos, powerUps, jugador);
                    cargarSpritesEnemigo(enemigo);
                }
            }
            synchronized (enemigos) {
                enemigos.add(enemigo);

            }
            enemigosGenerados++;
            lastEnemySpawnTime = currentTime;
            enemigo.setParticleSystem(render.getParticleSystem());
        }
    }

    private void actualizarEnemigos(double deltaTime) {
        synchronized (enemigos) {
            Iterator<Enemigo> it = enemigos.iterator();

            int eliminados = 0;

            while (it.hasNext()) {
                Enemigo e = it.next();
                if (jugador != null) {
                    if (e instanceof MiniBoss)
                        ((MiniBoss) e).updateBoss(jugador, render, deltaTime, enemigos);
                    else
                        e.seguirJugador(jugador, deltaTime);
                }

                if (e instanceof EnemigoL) {
                    EnemigoL el = (EnemigoL) e;
                    if (el.debeLanzarRoca) {
                        proyectilesEnemigos
                                .add(new ProyectilRoca(el.getX(), el.getY(), jugador.getX(), jugador.getY()));
                        el.debeLanzarRoca = false;
                    }
                }

                if (e.estaMuerto()) {
                    render.startShake(180, 10);
                    soltarMonedas(e);

                    e.limpiar();
                    it.remove();
                    if (e instanceof EnemigoX)
                        trophies.desbloquearTrofeo("creper");
                    if (e instanceof EnemigoL)
                        poolEnemigosLentos.release((EnemigoL) e);
                    else if (e instanceof EnemigoX)
                        poolEnemigosX.release((EnemigoX) e);
                    else if (e instanceof EnemigoG)
                        poolEnemigosG.release((EnemigoG) e);
                    else if (!(e instanceof MiniBoss))
                        poolEnemigos.release(e);
                    render.getParticleSystem().update(deltaTime);
                    eliminados++;
                    if (e instanceof MiniBoss) {
                        rondaMiniBoss = false;
                        miniBossActual = null;
                        enemigosGenerados = 0;
                        iniciarNuevaRonda();
                    }
                }
            }
            if (eliminados > 0)
                trophies.registrarEnemigosEliminados(eliminados);
        }
    }

    private void actualizarProyectilesEnemigos(double deltaTime) {
        synchronized (proyectilesEnemigos) {
            Iterator<org.example.entities.ProyectilRoca> it = proyectilesEnemigos.iterator();
            while (it.hasNext()) {
                org.example.entities.ProyectilRoca p = it.next();
                p.update(deltaTime);
                if (p.colisionaCon(jugador)) {
                    jugador.recibirDanio(p.getDanio());
                    p.desactivar();
                }
                if (!p.isActivo() || p.getX() < 0 || p.getX() > WORLD_W || p.getY() < 0 || p.getY() > WORLD_H) {
                    it.remove();
                }
            }
        }
    }

    private void actualizarProyectiles(double deltaTime) {
        synchronized (proyectiles) {
            proyectiles.removeIf(p -> {
                List<Enemigo> snapshotEnemigos;
                synchronized (enemigos) {
                    snapshotEnemigos = new ArrayList<>(enemigos);
                }
                p.mover(snapshotEnemigos, deltaTime);
                boolean impacto = p.verificarImpacto(snapshotEnemigos, jugador);
                boolean fuera = p.getX() > WORLD_W || p.getY() > WORLD_H || p.getX() < 0 || p.getY() < 0;
                return (!p.esAgujeroNegro() && !p.esExplosivo() && (impacto || fuera))
                        || ((p.esAgujeroNegro() || p.esExplosivo()) && (p.estaFinalizado() || fuera));
            });
        }
    }

    private void actualizarPowerUps() {
        synchronized (powerUps) {
            Iterator<PowerUp> it = powerUps.iterator();
            while (it.hasNext()) {
                PowerUp powerUp = it.next();
                if (powerUp == null || powerUp.estaExpirado()) {
                    it.remove();
                    continue;
                }
                powerUp.actualizarAnimacion();
                if (!powerUp.fueRecogido() && jugador != null && !jugadorMuerto && powerUp.colisionaCon(jugador)) {
                    mostrarMensajePowerUp(powerUp.getTipo());
                    powerUp.activarAnimacionRecoger(jugador);
                    aplicarEfectoPowerUp(powerUp.getTipo(), playerId);
                }
                if (powerUp.animacionRecogerFinalizada())
                    it.remove();
            }
        }
    }

    private void mostrarMensajePowerUp(String tipo) {
        if (tipo == null || tipo.isEmpty())
            return;
        mensajePowerUp = tipo;
        tiempoMostrarMensaje = System.currentTimeMillis();
    }

    private void aplicarEfectoPowerUp(String tipo, String jugadorObjetivo) {
        if (tipo == null)
            return;
        switch (tipo) {
            case "sale" -> activarDescuento();
            case "Maxvida" -> {
                if (jugadorObjetivo.equals(playerId)) {
                    curacionUsada = true;
                    if (jugador != null)
                        jugador.setVida(350);
                }
            }
            case "cabum" -> eliminarTodosEnemigos();
        }
    }

    public void registrarCompraVida() {
        curacionUsada = true;
    }

    public boolean imanActivo = false;
    public long tiempoFinIman = 0;
    public final long DURACION_IMAN = 8000;

    private void actualizarMonedas() {
        synchronized (monedas) {
            Iterator<Moneda> it = monedas.iterator();
            while (it.hasNext()) {
                Moneda m = it.next();
                if (m == null || m.estaExpirada()) {
                    it.remove();
                    continue;
                }
                if ((esperandoNuevaRonda || imanActivo) && jugador != null)
                    m.seguirJugado(jugador);
                if (imanActivo && System.currentTimeMillis() > tiempoFinIman)
                    imanActivo = false;
                if (jugador != null && !jugadorMuerto && m.colisionaCon(jugador)) {
                    jugador.obtenerMoneda(m);
                    it.remove();
                }
            }
        }
    }

    private void eliminarTodosEnemigos() {
        synchronized (enemigos) {
            for (Enemigo e : enemigos) {
                soltarMonedas(e);
                e.limpiar();
                if (e instanceof EnemigoL) {
                    poolEnemigosLentos.release((EnemigoL) e);
                } else if (e instanceof EnemigoX) {
                    poolEnemigosX.release((EnemigoX) e);
                } else if (e instanceof EnemigoG) {
                    poolEnemigosG.release((EnemigoG) e);
                } else {
                    poolEnemigos.release(e);
                }
            }
            trophies.registrarEnemigosEliminados(enemigos.size());
            enemigos.clear();
        }
    }

    private void activarDescuento() {
        descuentoActivo = true;
        tienda.setDescuentoActivo(true);
        discountEndTime = System.currentTimeMillis() + DURACION_DESCUENTO_MS;
    }

    private void gestionarRonda(long currentTime) {
        if (esperandoNuevaRonda && (currentTime - lastRoundCheckTime) >= ROUND_CHECK_INTERVAL) {
            segundosRestantes--;
            lastRoundCheckTime = currentTime;
            if (segundosRestantes <= 0)
                iniciarNuevaRonda();
        } else if (!rondaMiniBoss && oleada == 20) {
            rondaMiniBoss = true;
            MiniBoss miniBoss = new MiniBoss();
            miniBoss.reset(WORLD_W / 2 - 20, WORLD_H / 2 - 20, oleada, enemigos, powerUps, jugador);
            cargarSpritesEnemigo(miniBoss);
            synchronized (enemigos) {
                enemigos.add(miniBoss);
            }
            miniBoss.setParticleSystem(render.getParticleSystem());
            miniBossActual = miniBoss;
        } else if (!rondaMiniBoss && enemigos.isEmpty() && enemigosGenerados >= EnemiLimit && !esperandoNuevaRonda) {
            esperandoNuevaRonda = true;
            segundosRestantes = 10;
            lastRoundCheckTime = currentTime;
        }
    }

    private void iniciarNuevaRonda() {
        if (oleada == 10 && !curacionUsada)
            trophies.desbloquearTrofeo("inmortal");
        if (jugador.getVida() == 10)
            trophies.desbloquearTrofeo("de_un_hilo");
        oleada++;
        javax.swing.SwingUtilities.invokeLater(() -> {
            render.mostrarYa();
            render.repaint();
        });
        EnemiLimit = EnemiLimit + 10;
        enemigosGenerados = 0;
        esperandoNuevaRonda = false;
        trophies.registrarRonda(oleada);
        lastEnemySpawnTime = System.currentTimeMillis();
    }

    private void gestionarAtaqueRoca(long currentTime) {
        if (currentTime - lastRockAttackTriggerTime >= ROCK_ATTACK_INTERVAL) {
            lastRockAttackTriggerTime = currentTime;
            List<EnemigoL> lentos = new ArrayList<>();
            synchronized (enemigos) {
                for (Enemigo e : enemigos) {
                    if (e instanceof EnemigoL && e.isActivo() && e.estadoAnimacion == Enemigo.Estado.CAMINANDO) {
                        lentos.add((EnemigoL) e);
                    }
                }
            }
            if (!lentos.isEmpty()) {
                java.util.Collections.shuffle(lentos);
                int num = Math.min(3, lentos.size());
                for (int i = 0; i < num; i++) {
                    lentos.get(i).iniciarAnimacion(Enemigo.Estado.ATACANDO_ROCA);
                }
            }
        }
    }

    private void cargarSpritesEnemigo(Enemigo e) {
        if (e instanceof EnemigoL) {
            e.cargarSprites("enemilw", "lwd", 5, "walk", true);
            e.cargarSprites("enemilw", "lwz", 5, "walk", false);
            e.cargarSprites("enemild", "eldd", 6, "dano", true);
            e.cargarSprites("enemild", "eldz", 6, "dano", false);
        } else if (e instanceof EnemigoX) {
            e.cargarSprites("enemiwd", "crewd", 4, "walk", true);
            e.cargarSprites("enemiwz", "crewz", 4, "walk", false);
        } else if (e instanceof EnemigoV) {
            e.cargarSprites("enemiv", "envdz", 3, "dano", false);
            e.cargarSprites("enemiv", "envdd", 3, "dano", true);

            e.cargarSprites("enemiv", "envwd", 3, "walk", true);
            e.cargarSprites("enemiv", "envwz", 3, "walk", false);

        } else if (e instanceof EnemigoG) {
            e.cargarSprites("enemig", "engwd", 6, "walk", true);
            e.cargarSprites("enemig", "engwz", 6, "walk", false);

            e.cargarSprites("enemig", "endd", 6, "dano", true);
            e.cargarSprites("enemig", "endz", 6, "dano", false);
        } else if (e instanceof Enemigo) {
            e.cargarSprites("enemiwd", "enemiwd", 3, "walk", true);
            e.cargarSprites("enemiwz", "enemiwz", 3, "walk", false);
            e.cargarSprites("enemidd", "enemidd", 3, "dano", true);
            e.cargarSprites("enemidz", "enemidz", 3, "dano", false);
        }
    }

    private void soltarMonedas(Enemigo e) {
        int cantidad = random.nextInt(3) + 1;
        if (random.nextInt(100) < 25)
            cantidad += 2;
        synchronized (monedas) {
            for (int j = 0; j < cantidad; j++) {
                monedas.add(new Moneda(e.getX() + random.nextInt(21) - 10, e.getY() + random.nextInt(21) - 10, 1));
            }
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int key = e.getKeyCode();
        if (enCinematica && key != KeyEvent.VK_E && key != KeyEvent.VK_ESCAPE) {
            return;
        }
        render.mostrartecla(KeyEvent.getKeyText(key));

        if (jugadorMuerto && key == KeyEvent.VK_R) {
            dispose();
            new GameLoop(nombreJugador);
            return;
        }

        if (key == KeyEvent.VK_ESCAPE)
            enPausa = !enPausa;

        if (render.escribiendoChat) {
            if (key == KeyEvent.VK_ENTER)
                render.enviarMensajeChat();
            else if (key == KeyEvent.VK_BACK_SPACE)
                render.borrarCaracterChat();
            return;
        }

        if (key == KeyEvent.VK_ENTER) {
            render.activarChat();
            return;
        }

        if (key == KeyEvent.VK_X)
            hitbox = !hitbox;

        if (key == KeyEvent.VK_F && !enPausa && !tiendaActiva && !jugadorMuerto) {
            if (jugador.usarIman()) {
                imanActivo = true;
                tiempoFinIman = System.currentTimeMillis() + DURACION_IMAN;
                render.mostrarMensaje("¡IMÁN ACTIVADO!", 1500);
            }
        }

        if (key == KeyEvent.VK_Q && !enPausa && !tiendaActiva && !jugadorMuerto)
            jugador.lanzarGranada();

        if (key == KeyEvent.VK_E && !enPausa && !jugadorMuerto) {
            if (enCinematica) {
                cutsceneManager.skipDialog();
                return;
            }
            if (esperandoNuevaRonda && tienda.colisionaCon(jugador)) {
                tiendaActiva = !tiendaActiva;
                tienda.setVisible(tiendaActiva);
                if (tienda.isVisible())
                    tienda.procesarEntrada(e, jugador, this);
                else
                    jugador.keyPressed(e);
            } else if (tiendaActiva) {
                tienda.procesarEntrada(e, jugador, this);
            } else {
                synchronized (cajasMisteriosas) {
                    for (CajaMisteriosa c : cajasMisteriosas) {
                        if (c.colisionaCon(jugador)) {
                            c.abrir(jugador, this);
                            break;
                        }
                    }
                }
                jugador.keyPressed(e);
            }
        } else if (tiendaActiva) {
            tienda.procesarEntrada(e, jugador, this);
        } else if (!enPausa) {
            jugador.keyPressed(e);
        }

        if (key == KeyEvent.VK_G) {
            SaveManager.guardarPartida(this);
            render.mostrarMensaje("Partida Guardada!", 2000);
            render.setBotonSalirVisible(true);
        }

        if (key == KeyEvent.VK_L) {
            cargarPartida();
            render.mostrarMensaje("Partida Cargada!", 2000);
            render.setBotonSalirVisible(false);
        }

        if (key == KeyEvent.VK_H)
            render.toggleInterfazArsenal();
    }

    @Override
    public void keyTyped(KeyEvent e) {
        if (render.escribiendoChat) {
            char c = e.getKeyChar();
            if (!Character.isISOControl(c))
                render.agregarCaracterChat(c);
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        if (enCinematica)
            return;
        if (!jugadorMuerto && !jugadorDerribado)
            jugador.keyReleased(e);
    }

    @Override
    public void dispose() {
        running = false;
        try {
            if (gameThread != null)
                gameThread.join();
        } catch (InterruptedException ignored) {
        }
        super.dispose();
    }

    public boolean isDescuentoActivo() {
        return descuentoActivo;
    }

    public TrophyManager getTrophies() {
        return trophies;
    }

    public int getSegundosRestantes() {
        return segundosRestantes;
    }

    public int getEnemigosGenerados() {
        return enemigosGenerados;
    }

    public int getFpsActual() {
        return fpsActual;
    }

    public int getRonda() {
        return oleada;
    }

    public boolean isMultiplayer() {
        return false;
    }

    public boolean isHost() {
        return true;
    }

    public boolean isInLobby() {
        return false;
    }

    public boolean isJugadorMuerto() {
        return jugadorMuerto;
    }

    public int getEnemiLimit() {
        return EnemiLimit;
    }

    private void cargarPartida() {
        SaveData data = SaveManager.cargarDatos();
        if (data == null)
            return;
        this.oleada = data.oleada;
        this.enemigosGenerados = data.enemigosGenerados;
        this.EnemiLimit = data.EnemiLimit;
        jugador.resetPosition(data.jugadorX, data.jugadorY);
        jugador.setVida(data.jugadorVida);
        jugador.setSkin(data.jugadorSkin);
        jugador.cantidadGranadas = data.granadas;
        jugador.cantidadImanes = data.imanes;
        int diff = data.monedas - jugador.getMonedas();
        if (diff > 0)
            jugador.obtenerMoneda(diff);
        else if (diff < 0)
            jugador.restarMonedas(-diff);

        synchronized (enemigos) {
            enemigos.clear();
            for (SaveData.EnemyData ed : data.enemigos) {
                Enemigo en = switch (ed.tipo) {
                    case "lento" -> poolEnemigosLentos.obtain();
                    case "explosivo" -> poolEnemigosX.obtain();
                    case "espectro" -> poolEnemigosG.obtain();
                    case "miniboss" -> {
                        MiniBoss mb = new MiniBoss();
                        mb.setParticleSystem(render.getParticleSystem());
                        miniBossActual = mb;
                        rondaMiniBoss = true;
                        yield mb;
                    }
                    default -> poolEnemigos.obtain();
                };
                en.reset(ed.x, ed.y, this.oleada, this.enemigos, this.powerUps, this.jugador);
                if (!(en instanceof MiniBoss))
                    cargarSpritesEnemigo(en);
                en.setVida(ed.vida);
                en.setParticleSystem(render.getParticleSystem());
                enemigos.add(en);
            }
        }
        for (int i = 0; i < jugador.getInventario().length; i++)
            jugador.getInventario()[i] = null;
        for (SaveData.ArmaData ad : data.inventario) {
            Arma ar = new Arma(ad.tipo);
            ar.setNivel(ad.nivel);
            int dD = ad.danio - ar.getDanio();
            if (dD != 0)
                ar.aumentarDanio(dD);
            int dV = ar.getVelocidadDisparo() - ad.velocidadDisparo;
            if (dV != 0)
                ar.mejorarVelocidadDisparo(dV);
            if (ad.tipo.equals("lanzallamas")) {
                ar.setDanioImpacto(ad.danioImpacto);
                ar.setDanioQuemadura(ad.danioQuemadura);
                ar.setDuracionQuemaduraMs(ad.duracionQuemaduraMs);
            }
            if (ad.nivel > 1) {
                if (ad.nombreSkinDisparo != null && !ad.tipo.equals("lanzallamas") && !ad.tipo.equals("nova"))
                    ar.cambiarSpritesDisparo("ardismej", 3, ad.nombreSkinDisparo);
                if (ad.nombreSkinIdle != null) {
                    if (ad.tipo.equals("nova") && ad.nivel >= 3)
                        ar.cambiarSkin(true, "estrellan", 10, "blackhole");
                    else
                        ar.cambiarSkin(true, (ad.tipo.equals("nova") ? "armejor" : "armejor"),
                                (ad.tipo.equals("nova") ? 8 : 10), ad.nombreSkinIdle);
                }
            }
            jugador.agregarArmaInventario(ar);
        }
    }
}
