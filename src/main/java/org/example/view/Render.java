package org.example.view;

import org.example.entities.*;
import org.example.entities.enemies.*;
import org.example.entities.collectibles.*;
import org.example.entities.weapons.Arma;
import org.example.ui.Tienda;
import org.example.util.ParticleSystem;
import org.example.config.TrophyManager;
import org.example.core.GameLoop;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionAdapter;
import java.util.ArrayList;
import java.util.List;

public class Render extends JPanel implements MouseListener {

    private Jugador jugador;
    private final ArrayList<Enemigo> enemigos;
    private final ArrayList<Proyectil> proyectiles;
    private ArrayList<ProyectilRoca> proyectilesEnemigos;
    private final ArrayList<Moneda> monedas;
    private final GameLoop gameLoop;
    private final Tienda tienda;

    public Timer timerTeclas;
    private int segundosSugerencia = 15;

    private int shakeDuration = 0;
    private double shakeIntensity = 0;
    private int shakeX = 0, shakeY = 0;

    private final ParticleSystem particleSystem = new ParticleSystem();

    private int mouseX, mouseY;
    private int camX = 0, camY = 0;

    private boolean mostrarYA = false;
    protected boolean mostrarTecla = false;

    private String teclaMostrada = "";
    private long tiempoMostrarTecla = 0;
    private final int DURACION_MOSTRAR_TECLA = 800;

    private String mensajeSistema = "";
    private long tiempoMostrarMensajeSistema = 0;
    private int duracionMensajeSistema = 0;

    public boolean botonSalirVisible = false;
    private final Rectangle botonSalirRect = new Rectangle(0, 0, 150, 50);

    private Image imagenCarretera;
    private Image fondoEscenario;

    private long tiempoInicioYA = 0;
    private boolean mostrarInterfazArsenal = true;

    public void toggleInterfazArsenal() {
        this.mostrarInterfazArsenal = !this.mostrarInterfazArsenal;
    }

    public boolean escribiendoChat = false;
    private final StringBuilder bufferChat = new StringBuilder();
    private final List<String> historialChat = new ArrayList<>();

    private final int worldW, worldH;

    public boolean mostrarSugerencia = true;

    public Render(Jugador jugador,
            ArrayList<Enemigo> enemigos,
            ArrayList<Proyectil> proyectiles,
            GameLoop gameLoop,
            ArrayList<Moneda> monedas,
            Tienda tienda,
            int worldW, int worldH) {

        setBackground(Color.darkGray);
        setDoubleBuffered(true);

        this.jugador = jugador;
        this.enemigos = enemigos;
        this.proyectiles = proyectiles;
        this.gameLoop = gameLoop;
        this.monedas = monedas;
        this.tienda = tienda;
        this.worldW = worldW;
        this.worldH = worldH;

        addMouseListener(this);

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
            }
        });

        try {
            imagenCarretera = new ImageIcon(getClass().getResource("/escenario/carretera.png")).getImage();
        } catch (Exception e) {
            System.out.println("❌ Error al cargar la imagen de carretera.");
        }

        try {
            fondoEscenario = new ImageIcon(getClass().getResource("/escenario/piso2.png")).getImage();
        } catch (Exception e) {
            System.out.println("No se pudo cargar la imagen del escenario.");
        }

        timerTeclas = new Timer(1000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (gameLoop != null && gameLoop.enCinematica) return;
                segundosSugerencia--;
                if (segundosSugerencia <= 0) {
                    mostrarSugerencia = false;
                    timerTeclas.stop();
                }
            }
        });
        timerTeclas.start();
    }

    public void startShake(int durationMs, double intensity) {
        shakeDuration = durationMs;
        shakeIntensity = intensity;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (jugador != null) {
            int targetX = jugador.getX() + jugador.getAncho() / 2;
            int targetY = jugador.getY() + jugador.getAlto() / 2;
            double zoom = 1.0;

            if (gameLoop.cutsceneManager != null && gameLoop.cutsceneManager.cameraOverride) {
                targetX = (int)gameLoop.cutsceneManager.cameraTargetX;
                targetY = (int)gameLoop.cutsceneManager.cameraTargetY;
                zoom = gameLoop.cutsceneManager.cameraZoom;
            }

            int baseCamX = targetX - getWidth() / 2;
            int baseCamY = targetY - getHeight() / 2;

            baseCamX = Math.max(0, Math.min(baseCamX, worldW - getWidth()));
            baseCamY = Math.max(0, Math.min(baseCamY, worldH - getHeight()));

            if (shakeDuration > 0) {
                shakeX = (int) ((Math.random() - 0.5) * shakeIntensity);
                shakeY = (int) ((Math.random() - 0.5) * shakeIntensity);
                shakeDuration -= 16;
            } else {
                shakeX = 0;
                shakeY = 0;
            }

            camX = baseCamX + shakeX;
            camY = baseCamY + shakeY;

            camX = Math.max((int) (-shakeIntensity / 2),
                    Math.min(camX, worldW - getWidth() + (int) (shakeIntensity / 2)));
            camY = Math.max((int) (-shakeIntensity / 2),
                    Math.min(camY, worldH - getHeight() + (int) (shakeIntensity / 2)));

            g2.translate(getWidth() / 2, getHeight() / 2);
            g2.scale(zoom, zoom);
            g2.translate(-getWidth() / 2, -getHeight() / 2);
            g2.translate(-camX, -camY);
        }

        if (fondoEscenario != null) {
            g2.drawImage(fondoEscenario, 0, 0, worldW, worldH, null);
        }

        if (imagenCarretera != null) {
            double scaleX = 8.0;
            double scaleY = 5.0;
            int imgW = (int) (imagenCarretera.getWidth(null) * scaleX);
            int imgH = (int) (imagenCarretera.getHeight(null) * scaleY);
            int carreteraX = (worldW - imgW) / 2;
            for (int y = 0; y < worldH; y += imgH) {
                g2.drawImage(imagenCarretera, carreteraX, y, imgW, imgH, null);
            }
        }

        if (jugador != null && !gameLoop.isJugadorMuerto()) {
            if (gameLoop.enCinematica) {
                mouseX = getWidth() / 2 + 150;
                mouseY = getHeight() / 2;
            }
            jugador.actualizarAnguloDeDisparo(mouseX + camX, mouseY + camY);
            jugador.actualizarDireccionConMouse(mouseX + camX);
            jugador.drawPlayer(g2);
            g2.setColor(new Color(184, 183, 183));
            g2.setFont(new Font("Arial", Font.BOLD, 12));
            int nombreY = jugador.getY() - 10;
            g2.drawString(gameLoop.nombreJugador, jugador.getX(), nombreY);

            if (gameLoop.jugadorDerribado && gameLoop.isMultiplayer()) {
                long tiempoRestante = 20000 - (System.currentTimeMillis() - gameLoop.tiempoDerribado);
                int segundosRestantes = (int) (tiempoRestante / 1000);
                int centerX = jugador.getX() + jugador.getAncho() / 2;

                g2.setColor(new Color(255, 0, 0));
                g2.setFont(new Font("Arial", Font.BOLD, 14));
                String textoDerribado = "DERRIBADO";
                int textoWidth = g2.getFontMetrics().stringWidth(textoDerribado);
                g2.drawString(textoDerribado, centerX - textoWidth / 2, nombreY - 20);

                g2.setColor(new Color(255, 200, 0));
                g2.setFont(new Font("Arial", Font.PLAIN, 11));
                String tiempoTexto = segundosRestantes > 0 ? segundosRestantes + "s" : "0s";
                int tiempoWidth = g2.getFontMetrics().stringWidth(tiempoTexto);
                g2.drawString(tiempoTexto, centerX - tiempoWidth / 2, nombreY - 35);
            }
        }

        synchronized (proyectiles) {
            for (Proyectil p : new ArrayList<>(proyectiles)) {
                p.dibujar(g2);
            }
        }

        if (proyectilesEnemigos != null) {
            synchronized (proyectilesEnemigos) {
                for (ProyectilRoca p : new ArrayList<>(proyectilesEnemigos)) {
                    p.dibujar(g2);
                }
            }
        }

        synchronized (enemigos) {
            for (Enemigo n : new ArrayList<>(enemigos)) {
                n.drawEnemigo(g2);
            }
        }

        if (gameLoop.cutsceneManager != null && gameLoop.cutsceneManager.isWeaponOnFloor) {
            int wx = (int)gameLoop.cutsceneManager.weaponX;
            int wy = (int)gameLoop.cutsceneManager.weaponY;
            org.example.entities.weapons.Arma arma = jugador.getArma();
            
            // Efecto de sombra/resplandor bajo el arma
            g2.setColor(new Color(255, 215, 0, 80));
            g2.fillOval(wx - 20, wy - 5, 40, 15);
            
            if (arma != null && arma.getIcono() != null) {
                g2.drawImage(arma.getIcono(), wx - 20, wy - 15, 40, 30, null);
            } else {
                g2.setColor(new Color(255, 215, 0));
                g2.fillOval(wx - 15, wy - 15, 30, 30);
                g2.setColor(Color.WHITE);
                g2.drawRect(wx - 10, wy - 5, 20, 10);
                g2.fillRect(wx - 10, wy - 5, 20, 10);
                g2.setColor(Color.BLACK);
                g2.fillRect(wx + 5, wy - 5, 5, 15);
            }
        }

        particleSystem.draw(g2);

        synchronized (monedas) {
            for (Moneda m : new ArrayList<>(monedas)) {
                m.dibujarMoneda(g2);
            }
        }

        synchronized (gameLoop.powerUps) {
            for (PowerUp p : new ArrayList<>(gameLoop.powerUps)) {
                p.drawPower(g2);
            }
        }

        if (gameLoop.hitbox && jugador != null) {
            g2.setColor(Color.CYAN);
            g2.drawRect(jugador.getX(), jugador.getY(), jugador.getAncho(), jugador.getAlto());

            synchronized (enemigos) {
                float hue = (System.currentTimeMillis() % 2000) / 2000f;
                Color rgbColor = Color.getHSBColor(hue, 1f, 1f);
                for (Enemigo n : new ArrayList<>(enemigos)) {
                    g2.setColor(rgbColor);
                    if (n.getClass() == Enemigo.class) {
                        g2.drawRect(n.getX() - n.getAncho() / 2, n.getY() - n.getAlto() / 2, n.getAncho(), n.getAlto());
                        g2.drawString("Volador", n.getX(), n.getY());
                    } else if (n.getClass() == EnemigoL.class) {
                        g2.drawRect(n.getX(), n.getY(), n.getAncho(), n.getAlto());
                        g2.drawString("Resistente", n.getX(), n.getY());
                    } else if (n.getClass() == MiniBoss.class) {
                        g2.drawRect(n.getX(), n.getY(), n.getAncho(), n.getAlto());
                        g2.drawString("MiniBoss", n.getX(), n.getY());
                    } else if (n.getClass() == EnemigoX.class) {

                        g2.drawRect(n.getX(), n.getY(), n.getAncho(), n.getAlto());
                        g2.drawString("Creeper", n.getX(), n.getY());

                    }else if(n.getClass() == EnemigoG.class){

                        g2.drawRect(n.getX(), n.getY(), n.getAncho(), n.getAlto());
                        g2.drawString("Fantasma", n.getX(), n.getY());

                    }else if(n.getClass()  ==  EnemigoS.class){
                        g2.drawRect(n.getX(),n.getY(),n.getAncho(),n.getAlto());
                        g2.drawString("Enemigo Escudo", n.getX(), n.getY());

                    }else if(n.getClass()  ==  EnemigoV.class){
                        g2.drawString("Vampiro", n.getX(), n.getY());
                    }
                }
            }

            synchronized (gameLoop.powerUps) {
                for (PowerUp p : new ArrayList<>(gameLoop.powerUps)) {
                    g2.setColor(Color.GREEN);
                    g2.drawRect(p.getX(), p.getY(), p.getAncho(), p.getAlto());
                }
            }
        }

        if (tienda != null && gameLoop.esperandoNuevaRonda) {
            tienda.dibujarTienda(g2);
            if (gameLoop.hitbox && gameLoop.esperandoNuevaRonda) {
                g2.setColor(Color.blue);
                g2.drawRect(tienda.getX(), tienda.getY(), tienda.getAncho(), tienda.getAlto());
            }
            if (!gameLoop.tiendaActiva) {
                int jCx = jugador.getX() + jugador.getAncho() / 2;
                int jCy = jugador.getY() + jugador.getAlto() / 2;
                int tCx = tienda.getX() + tienda.getAncho() / 2;
                int tCy = tienda.getY() + tienda.getAlto() / 2;
                dibujarFlechaDireccional(g2, jCx, jCy, tCx, tCy);
            }
        }

        synchronized (gameLoop.cajasMisteriosas) {
            for (CajaMisteriosa c : new ArrayList<>(gameLoop.cajasMisteriosas)) {
                c.dibujar(g2);
                if (c.colisionaCon(gameLoop.jugador)) {
                    g2.setColor(Color.YELLOW);
                    g2.setFont(new Font("Arial", Font.BOLD, 14));
                    g2.drawString("Presiona 'E' - Caja Misteriosa (50 monedas)",
                        c.getX(), c.getY() - 10);
                }
            }
        }

        if (jugador != null) {
            double zoom = 1.0;
            if (gameLoop.cutsceneManager != null && gameLoop.cutsceneManager.cameraOverride) {
                zoom = gameLoop.cutsceneManager.cameraZoom;
            }
            g2.translate(camX, camY);
            g2.translate(getWidth() / 2, getHeight() / 2);
            g2.scale(1.0 / zoom, 1.0 / zoom);
            g2.translate(-getWidth() / 2, -getHeight() / 2);
        }

        if (gameLoop.cutsceneManager != null && gameLoop.cutsceneManager.showingDialog) {
            int alphaFondo = 180;
            g2.setColor(new Color(0, 0, 0, alphaFondo));
            g2.fillRoundRect(100, getHeight() - 150, getWidth() - 200, 100, 20, 20);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(100, getHeight() - 150, getWidth() - 200, 100, 20, 20);

            g2.setFont(new Font("SansSerif", Font.BOLD, 22));
            g2.drawString(gameLoop.cutsceneManager.visibleDialog, 130, getHeight() - 90);

            if (gameLoop.cutsceneManager.dialogFinished) {
                g2.setFont(new Font("SansSerif", Font.PLAIN, 14));
                g2.setColor(new Color(255, 255, 255, (int)(155 + 100 * Math.sin(System.currentTimeMillis() * 0.005))));
                g2.drawString("PRESIONA 'E' PARA CONTINUAR", getWidth() - 350, getHeight() - 65);
            }
        }

        if (tienda != null && tienda.isVisible()) {
            tienda.mostrarOpciones(g2, jugador);
        }

        dibujarHUD(g2);

        if (gameLoop.mensajePowerUp != null && !gameLoop.mensajePowerUp.isEmpty()
                && System.currentTimeMillis() - gameLoop.tiempoMostrarMensaje <= gameLoop.DURACION_MENSAJE) {
            g2.setFont(new Font("Arial", Font.BOLD, 18));
            g2.setColor(new Color(136, 250, 29, 180));
            int wTxt = g2.getFontMetrics().stringWidth(gameLoop.mensajePowerUp);
            int x = (getWidth() - wTxt) / 2;
            int y = getHeight() - 50;
            g2.drawString(gameLoop.mensajePowerUp, x, y);
        }

        if (mensajeSistema != null && !mensajeSistema.isEmpty() &&
                System.currentTimeMillis() - tiempoMostrarMensajeSistema <= duracionMensajeSistema) {
            g2.setFont(new Font("Arial", Font.BOLD, 24));
            g2.setColor(Color.WHITE);
            g2.drawString(mensajeSistema, getWidth() / 2 - g2.getFontMetrics().stringWidth(mensajeSistema) / 2 + 2, 82);
            g2.setColor(new Color(50, 200, 50));
            g2.drawString(mensajeSistema, getWidth() / 2 - g2.getFontMetrics().stringWidth(mensajeSistema) / 2, 80);
        }

        if (botonSalirVisible) {
            int bw = 150, bh = 50;
            int bx = getWidth() / 2 - bw / 2;
            int by = 120;
            botonSalirRect.setBounds(bx, by, bw, bh);

            g2.setColor(new Color(200, 50, 50));
            g2.fillRect(bx, by, bw, bh);
            g2.setColor(Color.WHITE);
            g2.drawRect(bx, by, bw, bh);
            g2.setFont(new Font("Arial", Font.BOLD, 20));
            String txt = "SALIR";
            g2.drawString(txt, bx + (bw - g2.getFontMetrics().stringWidth(txt)) / 2, by + 32);
        }

        if (mostrarYA) {
            g2.setFont(new Font("Arial", Font.BOLD, 40));
            g2.drawString("..YA..", 420, 300);
            if (System.currentTimeMillis() - tiempoInicioYA >= 1000) {
                mostrarYA = false;
            }
        }

        if (!historialChat.isEmpty() || escribiendoChat) {
            int boxW = 400, boxH = 120;
            int x = 10, y = getHeight() - boxH - 10;
            Graphics2D gChat = (Graphics2D) g.create();
            gChat.setColor(new Color(0, 0, 0, 160));
            gChat.fillRect(x, y, boxW, boxH);
            gChat.setColor(Color.WHITE);
            gChat.drawRect(x, y, boxW, boxH);
            gChat.setFont(new Font("Consolas", Font.PLAIN, 12));
            int lineY = y + 18;
            int linesToShow = Math.min(4, historialChat.size());
            for (int i = historialChat.size() - linesToShow; i < historialChat.size(); i++) {
                gChat.drawString(historialChat.get(i), x + 6, lineY);
                lineY += 16;
            }
            if (escribiendoChat) {
                gChat.drawString("> " + bufferChat.toString(), x + 6, y + boxH - 10);
            }
            gChat.dispose();
        }

        Graphics2D g2d_noche = (Graphics2D) g.create();
        g2d_noche.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color colorNoche = new Color(0, 0, 0, 100);
        g2d_noche.setColor(colorNoche);
        g2d_noche.fillRect(0, 0, getWidth(), getHeight());
        g2d_noche.dispose();

        g2.dispose();
    }

    private void dibujarHUD(Graphics g) {
        if (gameLoop != null && gameLoop.enCinematica) return;
        Graphics2D g2 = (Graphics2D) g;
        if (gameLoop.enPausa) {
            dibujarMenuPausa(g2);
            return;
        }

        if (mostrarInterfazArsenal) {
            int panelX = 15;
            int panelY = 100;
            int slotSize = 35;
            int gap = 5;
            int topPadding = 15;
            int sectionGap = 15;

            int weaponsH = 3 * (slotSize + gap);
            int gadgetsH = 2 * (slotSize + gap);
            int panelW = slotSize + 2 * 12;
            int panelH = topPadding + weaponsH + sectionGap + 15 + gadgetsH + 15;

            GradientPaint p = new GradientPaint(panelX, panelY, new Color(30, 35, 45, 240),
                    panelX + panelW, panelY + panelH, new Color(20, 25, 30, 240));
            g2.setPaint(p);
            g2.fillRoundRect(panelX, panelY, panelW, panelH, 15, 15);

            g2.setColor(new Color(255, 255, 255, 30));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(panelX, panelY, panelW, panelH, 15, 15);

            int currentY = panelY + 12;
            g2.setColor(new Color(200, 200, 220));
            g2.setFont(new Font("Segoe UI", Font.BOLD, 9));
            String titleArmas = "ARMAS";
            int taW = g2.getFontMetrics().stringWidth(titleArmas);
            g2.drawString(titleArmas, panelX + (panelW - taW) / 2, currentY);

            currentY += 12;

            for (int i = 0; i < jugador.getInventarioLength(); i++) {
                Arma arma = jugador.getInventario()[i];
                int slotX = panelX + (panelW - slotSize) / 2;
                drawCohesiveSlot(g2, slotX, currentY, slotSize, arma, i == jugador.getArmaSeleccionada(),
                        String.valueOf(i + 1));
                currentY += slotSize + gap;
            }

            currentY -= gap / 2;
            g2.setColor(new Color(255, 255, 255, 30));
            g2.drawLine(panelX + 10, currentY, panelX + panelW - 10, currentY);
            currentY += gap;

            currentY += 8;
            g2.setColor(new Color(200, 200, 220));
            String titleGadgets = "TACTICO";
            int tgW = g2.getFontMetrics().stringWidth(titleGadgets);
            g2.drawString(titleGadgets, panelX + (panelW - tgW) / 2, currentY);
            currentY += 15;

            drawGadgetIcon(g2, panelX + (panelW - slotSize) / 2, currentY, slotSize, "Q", "FRAG",
                    jugador.cantidadGranadas,
                    new Color(255, 80, 80));
            currentY += slotSize + gap;

            drawGadgetIcon(g2, panelX + (panelW - slotSize) / 2, currentY, slotSize, "F", "IMAN",
                    jugador.cantidadImanes,
                    new Color(80, 200, 255));
        } else {
            int panelX = 15;
            int panelY = 100;
            int slotSize = 35;
            int panelW = slotSize + 24;
            int panelH = 65;

            GradientPaint p = new GradientPaint(panelX, panelY, new Color(30, 35, 45, 240),
                    panelX + panelW, panelY + panelH, new Color(20, 25, 30, 240));
            g2.setPaint(p);
            g2.fillRoundRect(panelX, panelY, panelW, panelH, 15, 15);
            g2.setColor(new Color(255, 255, 255, 30));
            g2.drawRoundRect(panelX, panelY, panelW, panelH, 15, 15);

            g2.setColor(new Color(200, 200, 220));
            g2.setFont(new Font("Segoe UI", Font.BOLD, 9));
            g2.drawString("ARMAEQ", panelX + 12, panelY + 15);

            Arma armaActual = jugador.getInventario()[jugador.getArmaSeleccionada()];
            int slotX = panelX + (panelW - slotSize) / 2;
            int slotY = panelY + 22;
            drawCohesiveSlot(g2, slotX, slotY, slotSize, armaActual, true, String.valueOf(jugador.getArmaSeleccionada() + 1));
        }

        int barW = 150, barH = 20, xBar = 10, yBar = 20;
        int vidaActual = jugador.getVida();
        int vidaMaxima = Math.max(100, vidaActual);
        g.setColor(Color.GRAY);
        g.fillRect(xBar, yBar, barW, barH);
        int anchoVida = (int) (vidaActual / (double) vidaMaxima * barW);
        g.setColor(vidaActual < 30 ? new Color(176, 27, 19)
                : vidaActual < 65 ? new Color(250, 183, 29)
                        : vidaActual < 105 ? new Color(60, 178, 13) : new Color(11, 129, 27));
        g.fillRect(xBar, yBar, anchoVida, barH);
        g.setColor(Color.WHITE);
        g.drawRect(xBar, yBar, barW, barH);
        g.setFont(new Font("Arial", Font.BOLD, 12));
        g.drawString("Vida: " + vidaActual + " / " + vidaMaxima, xBar + 30, yBar + 15);
        g.setFont(new Font("Arial", Font.BOLD, 20));
        g.drawString("Ronda: " + gameLoop.getRonda(), 460, 20);

        if (mostrarSugerencia) {
            if (gameLoop.oleada == 1) {
                Graphics2D g2t = (Graphics2D) g.create();
                g2t.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int tutW = 400, tutH = 100;
                int tutX = getWidth() / 2 - tutW / 2;
                int tutY = getHeight() - 155;

                // Fondo Moderno (Glassmorphism sutil)
                g2t.setColor(new Color(0, 0, 0, 150));
                g2t.fillRoundRect(tutX, tutY, tutW, tutH, 20, 20);
                
                // Borde y acento lateral
                g2t.setColor(new Color(0, 220, 255, 180));
                g2t.setStroke(new BasicStroke(2.5f));
                g2t.drawRoundRect(tutX, tutY, tutW, tutH, 20, 20);
                g2t.fillRect(tutX, tutY + 20, 4, tutH - 40);

                // Header
                g2t.setFont(new Font("Segoe UI", Font.BOLD, 10));
                g2t.setColor(new Color(0, 220, 255));
                g2t.drawString("CENTRO DE ENTRENAMIENTO TÁCTICO", tutX + 20, tutY + 18);

                // Timer Bar
                int barWidth = tutW - 40;
                double ratio = Math.max(0, segundosSugerencia / 15.0);
                g2t.setColor(new Color(255, 255, 255, 30));
                g2t.fillRect(tutX + 20, tutY + tutH - 12, barWidth, 4);
                g2t.setColor(ratio > 0.3 ? new Color(0, 255, 180) : new Color(255, 80, 80));
                g2t.fillRect(tutX + 20, tutY + tutH - 12, (int)(barWidth * ratio), 4);

                // Controles
                int keyX = tutX + 30;
                int keyY = tutY + 30;

                drawKeyIcon(g2t, keyX + 26, keyY, "W");
                drawKeyIcon(g2t, keyX, keyY + 26, "A");
                drawKeyIcon(g2t, keyX + 26, keyY + 26, "S");
                drawKeyIcon(g2t, keyX + 52, keyY + 26, "D");

                g2t.setFont(new Font("Segoe UI", Font.BOLD, 12));
                g2t.setColor(Color.WHITE);
                g2t.drawString("MOVIMIENTO", keyX + 85, keyY + 22);
                g2t.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                g2t.setColor(new Color(200, 200, 200));
                g2t.drawString("Usa las teclas para desplazarte", keyX + 85, keyY + 36);

                // Dash
                int dashX = tutX + 230;
                g2t.setColor(new Color(255, 255, 255, 220));
                g2t.fillRoundRect(dashX, keyY + 10, 70, 24, 8, 8);
                g2t.setColor(Color.BLACK);
                g2t.setFont(new Font("Arial", Font.BOLD, 10));
                g2t.drawString("ESPACIO", dashX + 12, keyY + 26);

                g2t.setFont(new Font("Segoe UI", Font.BOLD, 12));
                g2t.setColor(new Color(255, 200, 50));
                g2t.drawString("DASH", dashX + 78, keyY + 22);
                g2t.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                g2t.setColor(new Color(200, 200, 200));
                g2t.drawString("Esquive rápido", dashX + 78, keyY + 36);

                if (!teclaMostrada.isEmpty()) {
                    long transcurrido = System.currentTimeMillis() - tiempoMostrarTecla;
                    if (transcurrido <= DURACION_MOSTRAR_TECLA) {
                        float alpha = 1.0f - (float) transcurrido / DURACION_MOSTRAR_TECLA;
                        g2t.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
                        g2t.setFont(new Font("Monospaced", Font.BOLD, 28));
                        g2t.setColor(new Color(255, 255, 50));
                        g2t.drawString("[" + teclaMostrada + "]", tutX + tutW + 20, tutY + 55);
                    }
                }
                g2t.dispose();
            }
        }

        g.setColor(new Color(165, 165, 165));
        g.setFont(new Font("Arial", Font.BOLD, 12));
        g.drawString("Version 1.1", 20, 550);
        g.setColor(new Color(184, 183, 183));
        g.setFont(new Font("Arial", Font.BOLD, 16));
        g.drawString("Enemigos Restantes: " + gameLoop.enemigos.size() + " / " + gameLoop.EnemiLimit, 10, 70);
        g.drawString("Monedas: " + jugador.getMonedas(), 10, 90);

        if (gameLoop.esperandoNuevaRonda) {
            if (gameLoop.getSegundosRestantes() != 0) {
                g.drawString("Siguiente ronda en " + gameLoop.getSegundosRestantes() + "s", 420, 40);
            }
        }

        if (tienda != null && tienda.colisionaCon(jugador) && gameLoop.esperandoNuevaRonda && !gameLoop.tiendaActiva) {
            g.setColor(Color.YELLOW);
            g.setFont(new Font("Arial", Font.BOLD, 14));
            g.drawString("Presiona 'E' para abrir la tienda", tienda.getX() - camX, tienda.getY() - camY - 20);
        }

        if (gameLoop.isDescuentoActivo()) {
            long rest = (gameLoop.tiempoFinDescuento - System.currentTimeMillis()) / 1000;
            if (rest > 0) {
                g.setColor(Color.GREEN);
                g.setFont(new Font("Arial", Font.BOLD, 14));
                g.drawString("Descuento activo: " + rest + " s", 340, getHeight() - 100);
            }
        }

        TrophyManager tm = gameLoop.getTrophies();
        if (tm.debeMostrarPopup()) {
            String msg = tm.getUltimoTrofeo();
            Image icon = tm.getIconoUltimoTrofeo();
            Graphics2D g2Popup = (Graphics2D) g.create();

            int w = 320, h = 64;
            int marginRight = 20;
            int marginTop = 20;
            int xBase = getWidth() - w - marginRight;
            int yBase = marginTop;

            String fase = tm.getFaseAnimacion();
            double progresoFase = tm.getProgresoFase();

            int offsetX = 0;
            float opacidad = 1.0f;

            if (fase.equals("entrada")) {
                double ease = 1 - Math.pow(1 - progresoFase, 3);
                offsetX = (int) ((1 - ease) * (w + marginRight));
            } else if (fase.equals("salida")) {
                double ease = Math.pow(progresoFase, 3);
                offsetX = (int) (ease * (w + marginRight));
                opacidad = (float) (1.0 - progresoFase);
            }

            int x = xBase + offsetX;
            int y = yBase;

            g2Popup.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, opacidad));
            g2Popup.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f * opacidad));
            g2Popup.setColor(Color.BLACK);
            g2Popup.fillRoundRect(x + 4, y + 4, w, h, 20, 20);

            g2Popup.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, opacidad));
            g2Popup.setColor(Color.WHITE);
            g2Popup.fillRoundRect(x, y, w, h, 20, 20);

            int iconSize = 48;
            if (icon != null) {
                g2Popup.drawImage(icon, x + 8, y + (h - iconSize) / 2, iconSize, iconSize, null);
            } else {
                g2Popup.setColor(new Color(220, 220, 220));
                g2Popup.fillOval(x + 8, y + (h - iconSize) / 2, iconSize, iconSize);
            }

            g2Popup.setColor(Color.BLACK);
            g2Popup.setFont(new Font("Arial", Font.BOLD, 14));
            int textX = x + 8 + iconSize + 10;
            String[] lineas = msg != null ? msg.split("\\n") : new String[] { "" };
            for (int i = 0; i < lineas.length; i++) {
                int textY = y + 25 + i * 18;
                g2Popup.drawString(lineas[i], textX, textY);
            }
            g2Popup.dispose();
        }

        if (gameLoop.jugadorMuerto && !gameLoop.isMultiplayer()) {
            g.setFont(new Font("Arial", Font.BOLD, 40));
            g.setColor(new Color(255, 0, 0));
            g.drawString("Has Muerto", 350, 250);
            g.setFont(new Font("Arial", Font.BOLD, 20));
            g.setColor(new Color(181, 181, 181));
            g.drawString("Presiona R para reiniciar", 340, 300);
        }


        
    }

    private void dibujarMenuPausa(Graphics2D g2) {
        int w = getWidth();
        int h = getHeight();

        // 1. Fondo oscurecido total
        g2.setColor(new Color(0, 0, 0, 180));
        g2.fillRect(0, 0, w, h);

        // 2. Panel Central (Glassmorphism)
        int panelW = 450;
        int panelH = 380;
        int px = (w - panelW) / 2;
        int py = (h - panelH) / 2;

        // Sombra
        g2.setColor(new Color(0, 0, 0, 100));
        g2.fillRoundRect(px + 10, py + 10, panelW, panelH, 30, 30);

        // Fondo panel con gradiente
        GradientPaint gp = new GradientPaint(px, py, new Color(45, 50, 70, 240),
                px + panelW, py + panelH, new Color(20, 25, 35, 255));
        g2.setPaint(gp);
        g2.fillRoundRect(px, py, panelW, panelH, 30, 30);

        // Borde brillante
        g2.setStroke(new BasicStroke(2f));
        g2.setColor(new Color(255, 255, 255, 40));
        g2.drawRoundRect(px, py, panelW, panelH, 30, 30);

        // 3. Título
        g2.setFont(new Font("Segoe UI", Font.BOLD, 42));
        g2.setColor(Color.WHITE);
        String txtPausa = "PAUSA";
        int txtW = g2.getFontMetrics().stringWidth(txtPausa);
        g2.drawString(txtPausa, px + (panelW - txtW) / 2, py + 65);

        // Línea decorativa
        g2.setColor(new Color(255, 200, 50, 180));
        g2.fillRect(px + 120, py + 80, panelW - 240, 4);

        // 4. Estadísticas Rápidas
        g2.setFont(new Font("Segoe UI", Font.BOLD, 18));
        g2.setColor(new Color(255, 255, 255, 200));
        int statsY = py + 130;
        g2.drawString("ESTADÍSTICAS", px + 50, statsY);
        
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        g2.setColor(new Color(200, 200, 210));
        g2.drawString("• Ronda Actual: " + gameLoop.getRonda(), px + 60, statsY + 30);
        g2.drawString("• Monedas: " + jugador.getMonedas(), px + 60, statsY + 55);
        g2.drawString("• Enemigos Abatidos: " + gameLoop.getTrophies().getTotalKills(), px + 60, statsY + 80);
        g2.drawString("• Salud: " + jugador.getVida() + " HP", px + 60, statsY + 105);

        // 5. Instrucciones de Teclas
        int instY = py + 260;
        g2.setFont(new Font("Segoe UI", Font.BOLD, 16));
        g2.setColor(new Color(255, 255, 255, 200));
        g2.drawString("CONTROLES", px + 50, instY);

        dibujarLineaInstruccion(g2, "ESC", "Reanudar Partida", px + 60, instY + 30);
        dibujarLineaInstruccion(g2, "G", "Guardar Partida", px + 60, instY + 60);
        dibujarLineaInstruccion(g2, "H", "Alternar Arsenal", px + 60, instY + 90);
    }

    private void dibujarLineaInstruccion(Graphics2D g2, String tecla, String accion, int x, int y) {
        // Dibujar caja de tecla
        int keyW = 45;
        int keyH = 22;
        g2.setColor(new Color(255, 255, 255, 30));
        g2.fillRoundRect(x, y - 16, keyW, keyH, 5, 5);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Arial", Font.BOLD, 12));
        int tw = g2.getFontMetrics().stringWidth(tecla);
        g2.drawString(tecla, x + (keyW - tw) / 2, y);

        // Dibujar descripción
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        g2.setColor(new Color(180, 180, 190));
        g2.drawString(accion, x + keyW + 15, y);
    }

    private void drawKeyIcon(Graphics2D g2, int x, int y, String key) {
        int size = 24;
        // Shadow
        g2.setColor(new Color(0, 0, 0, 80));
        g2.fillRoundRect(x + 1, y + 2, size, size, 6, 6);
        // Key Base
        g2.setColor(new Color(245, 245, 250));
        g2.fillRoundRect(x, y, size, size, 6, 6);
        // Border
        g2.setColor(new Color(180, 180, 190));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(x, y, size, size, 6, 6);
        // Text
        g2.setColor(new Color(30, 30, 40));
        g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(key, x + (size - fm.stringWidth(key)) / 2, y + 17);
    }

    private void drawCohesiveSlot(Graphics2D g2, int x, int y, int size, Arma arma, boolean selected, String label) {
        g2.setColor(new Color(20, 20, 25, 200));
        g2.fillRoundRect(x, y, size, size, 12, 12);

        if (selected) {
            g2.setColor(new Color(255, 200, 50, 200));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(x, y, size, size, 12, 12);
        } else {
            g2.setColor(new Color(80, 80, 100, 100));
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(x, y, size, size, 12, 12);
        }

        if (arma != null) {
            java.awt.image.BufferedImage icono = arma.getSpriteActual();
            if (icono != null) {
                int iconW = icono.getWidth();
                int iconH = icono.getHeight();
                if (iconW > size - 10 || iconH > size - 10) {
                    double scale = Math.min((double) (size - 10) / iconW, (double) (size - 10) / iconH);
                    int nw = (int) (iconW * scale);
                    int nh = (int) (iconH * scale);
                    g2.drawImage(icono, x + (size - nw) / 2, y + (size - nh) / 2, nw, nh, null);
                } else {
                    g2.drawImage(icono, x + (size - iconW) / 2, y + (size - iconH) / 2, null);
                }
            }
        }

        if (label != null) {
            g2.setColor(selected ? new Color(255, 200, 0) : new Color(60, 60, 70));
            g2.fillOval(x - 5, y - 5, 18, 18);
            g2.setColor(selected ? Color.BLACK : Color.WHITE);
            g2.setFont(new Font("Arial", Font.BOLD, 10));
            int lw = g2.getFontMetrics().stringWidth(label);
            g2.drawString(label, x - 5 + (18 - lw) / 2, y - 5 + 13);
        }
    }

    private void drawGadgetIcon(Graphics2D g2, int x, int y, int size, String key, String name, int count,
            Color color) {
        g2.setColor(new Color(30, 30, 40, 200));
        g2.fillRoundRect(x, y, size, size, 12, 12);

        g2.setColor(color);
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawRoundRect(x, y, size, size, 12, 12);

        g2.setColor(new Color(255, 255, 255, 220));
        g2.setFont(new Font("Segoe UI", Font.BOLD, 18));
        String sCount = "x" + count;
        int sw = g2.getFontMetrics().stringWidth(sCount);
        g2.drawString(sCount, x + (size - sw) / 2, y + size / 2 + 5);

        g2.setFont(new Font("Arial", Font.BOLD, 9));
        g2.setColor(color);
        int nw = g2.getFontMetrics().stringWidth(name);
        g2.drawString(name, x + (size - nw) / 2, y + size - 5);

        g2.setColor(new Color(20, 20, 25));
        g2.fillOval(x - 4, y - 4, 16, 16);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(1f));
        g2.drawOval(x - 4, y - 4, 16, 16);

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Arial", Font.BOLD, 10));
        int kw = g2.getFontMetrics().stringWidth(key);
        g2.drawString(key, x - 4 + (16 - kw) / 2, y - 4 + 12);
    }

    public void mostrarYa() {
        mostrarYA = true;
        tiempoInicioYA = System.currentTimeMillis();
    }

    public void mostrartecla(String tecla) {
        teclaMostrada = tecla;
        tiempoMostrarTecla = System.currentTimeMillis();
    }

    public void mostrarMensaje(String mensaje, int duracion) {
        this.mensajeSistema = mensaje;
        this.duracionMensajeSistema = duracion;
        this.tiempoMostrarMensajeSistema = System.currentTimeMillis();
    }

    private void dibujarFlechaDireccional(Graphics2D g2, int jCx, int jCy, int tCx, int tCy) {
        double angle = Math.atan2(tCy - jCy, tCx - jCx);
        Graphics2D g2d = (Graphics2D) g2.create();
        int distanciaDesdeJugador = 40;
        int flechaX = jCx + (int) (Math.cos(angle) * distanciaDesdeJugador);
        int flechaY = jCy + (int) (Math.sin(angle) * distanciaDesdeJugador);
        g2d.translate(flechaX, flechaY);
        g2d.rotate(angle);
        g2d.setColor(Color.YELLOW);
        g2d.setStroke(new BasicStroke(2));
        g2d.drawLine(0, 0, 15, 0);
        Polygon puntaFlecha = new Polygon();
        int tamañoPunta = 8;
        puntaFlecha.addPoint(15, 0);
        puntaFlecha.addPoint(15 - tamañoPunta, tamañoPunta / 2);
        puntaFlecha.addPoint(15 - tamañoPunta, -tamañoPunta / 2);
        g2d.fill(puntaFlecha);
        g2d.dispose();
    }

    public int getMouseX() {
        return mouseX;
    }

    public int getMouseY() {
        return mouseY;
    }

    public int getCamX() {
        return camX;
    }

    public int getCamY() {
        return camY;
    }

    public void activarChat() {
        escribiendoChat = true;
        bufferChat.setLength(0);
    }

    public void enviarMensajeChat() {
        if (bufferChat.length() > 0) {
            historialChat.add(bufferChat.toString());
            bufferChat.setLength(0);
        }
        escribiendoChat = false;
    }

    public void borrarCaracterChat() {
        if (bufferChat.length() > 0)
            bufferChat.deleteCharAt(bufferChat.length() - 1);
    }

    public void agregarCaracterChat(char c) {
        if (escribiendoChat)
            bufferChat.append(c);
    }

    @Override
    public void mouseClicked(MouseEvent e) {
    }

    @Override
    public void mousePressed(MouseEvent e) {
        gameLoop.setMousePressed(true);
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        gameLoop.setMousePressed(false);
    }

    @Override
    public void mouseEntered(MouseEvent e) {
    }

    @Override
    public void mouseExited(MouseEvent e) {
    }

    public void setBotonSalirVisible(boolean visible) {
        this.botonSalirVisible = visible;
    }

    public Rectangle getBotonSalirRect() {
        return botonSalirRect;
    }

    public ParticleSystem getParticleSystem() {
        return particleSystem;
    }

    public void setProyectilesEnemigos(ArrayList<ProyectilRoca> proyectilesEnemigos) {
        this.proyectilesEnemigos = proyectilesEnemigos;
    }
}
