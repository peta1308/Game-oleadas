package org.example.ui;

import org.example.entities.Jugador;
import org.example.core.GameLoop;
import org.example.config.SaveManager;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;

public class MenuMap extends JFrame {

    private Jugador jugador;
    private boolean running = true;
    private final int WIDTH = 800;
    private final int HEIGHT = 600;
    private String nombreJugador;

    // Puertas
    private final Rectangle doorPlay = new Rectangle(50, 250, 60, 80);
    private final Rectangle doorTrophies = new Rectangle(200, 100, 60, 80);
    private final Rectangle doorSkins = new Rectangle(350, 100, 60, 80);
    private final Rectangle doorCredits = new Rectangle(500, 100, 60, 80);
    private final Rectangle doorTips = new Rectangle(650, 250, 60, 80);
    private Rectangle doorContinue = null; // Dinámico

    protected int mouseX, mouseY;

    private Rectangle activeDoor = null;
    private String activeDoorText = "";

    public MenuMap(String nombreJugador) {
        this.nombreJugador = nombreJugador;
        setTitle("Lobby Principal - " + nombreJugador);
        setSize(WIDTH, HEIGHT);
        setResizable(false);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        // Inicializar jugador dummy para el lobby (sin armas ni enemigos)
        // Usamos skin guardada
        jugador = new Jugador(WIDTH / 2, HEIGHT / 2 + 100, new ArrayList<>(), new ArrayList<>(), null);
        String savedSkin = SkinSelector.getSavedSkin();
        jugador.setSkin(savedSkin);

        if (SaveManager.tienePartidaGuardada()) {
            doorContinue = new Rectangle(200, 400, 60, 80); // Nueva puerta abajo
        }

        // Listener de teclado
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                jugador.keyPressed(e);
                if (e.getKeyCode() == KeyEvent.VK_E && activeDoor != null) {
                    interactWithDoor();
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                jugador.keyReleased(e);
            }
        });

        // Listener de mouse
        addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            public void mouseMoved(java.awt.event.MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
            }

            public void mouseDragged(java.awt.event.MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
            }
        });

        // Loop de renderizado y lógica
        new Thread(this::gameLoop).start();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            String nombre = "";


            if (nombre == null || nombre.trim().isEmpty()) {
                nombre = "Jugador";
            }
            new MenuMap(nombre.trim()).setVisible(true);
        });
    }

    private void gameLoop() {
        long lastTime = System.nanoTime();
        while (running) {
            long now = System.nanoTime();
            double deltaTime = (now - lastTime) / 1_000_000_000.0;
            lastTime = now;

            update(deltaTime);
            repaint();

            try {
                Thread.sleep(16);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    private void update(double deltaTime) {
        // Actualizar direccion del jugador con el mouse
        jugador.actualizarDireccionConMouse(mouseX);
        // Actualizar jugador (sin tienda)
        jugador.update(WIDTH, HEIGHT, null, false, deltaTime);

        // Chequear colisiones con puertas
        checkDoors();
    }

    private void checkDoors() {
        Rectangle playerRect = new Rectangle(jugador.getX(), jugador.getY(), jugador.getAncho(), jugador.getAlto());
        activeDoor = null;
        activeDoorText = "";

        if (playerRect.intersects(doorPlay)) {
            activeDoor = doorPlay;
            activeDoorText = "JUGAR";
        } else if (playerRect.intersects(doorTrophies)) {
            activeDoor = doorTrophies;
            activeDoorText = "TROFEOS";
        } else if (playerRect.intersects(doorSkins)) {
            activeDoor = doorSkins;
            activeDoorText = "SKINS";
        } else if (playerRect.intersects(doorCredits)) {
            activeDoor = doorCredits;
            activeDoorText = "CRÉDITOS";
        } else if (playerRect.intersects(doorTips)) {
            activeDoor = doorTips;
            activeDoorText = "CONSEJOS";
        } else if (doorContinue != null && playerRect.intersects(doorContinue)) {
            activeDoor = doorContinue;
            activeDoorText = "CONTINUAR";
        }
    }

    private void interactWithDoor() {
        if (activeDoor == doorPlay) {
            running = false;
            dispose();
            String skin = SkinSelector.getSavedSkin();
            GameLoop game = new GameLoop(nombreJugador);
            game.jugador.setSkin(skin); // Asegurar que el juego real use el skin seleccionado
            game.setVisible(true);
        } else if (activeDoor == doorTrophies) {
            abrirVentana(new SalaTrofeos(), "Sala de Trofeos", 800, 600);
        } else if (activeDoor == doorSkins) {
            // SkinSelector necesita referencia para refrescar la skin del jugador actual al
            // cerrar
            JFrame frame = new JFrame("Skin Selector");
            frame.setSize(600, 400);
            frame.setLocationRelativeTo(null);
            frame.add(new SkinSelector(frame));
            frame.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent e) {
                    // Refrescar skin del lobby
                    jugador.setSkin(SkinSelector.getSavedSkin());
                }
            });
            frame.setVisible(true);
        } else if (activeDoor == doorCredits) {
            abrirVentana(new Creditos(), "Créditos", 600, 500);
        } else if (activeDoor == doorTips) {
            abrirVentana(new Instrucciones(), "Instrucciones", 600, 500);
        } else if (doorContinue != null && activeDoor == doorContinue) {
            running = false;
            dispose();
            String skin = SkinSelector.getSavedSkin();
            // Constructor true para cargar partida
            GameLoop game = new GameLoop(nombreJugador, true);
            game.jugador.setSkin(skin);
            game.setVisible(true);
        }
    }

    private void abrirVentana(JPanel panel, String titulo, int w, int h) {
        // Congelar movimiento si se desea, o dejar que siga corriendo en fondo
        JFrame f = new JFrame(titulo);
        f.setSize(w, h);
        f.setLocationRelativeTo(null);
        f.add(panel);
        f.setVisible(true);
    }

    @Override
    public void paint(Graphics g) {
        // Buffer strategy simple manual via image buffer to avoid flickering in JFrame
        Image offscreen = createImage(getWidth(), getHeight());
        Graphics2D g2 = (Graphics2D) offscreen.getGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Fondo
        g2.setColor(new Color(30, 30, 35));
        g2.fillRect(0, 0, WIDTH, HEIGHT);

        // Dibujar suelo / mapa
        g2.setColor(new Color(40, 40, 45));
        g2.fillRect(50, 100, WIDTH - 100, HEIGHT - 200);

        // Dibujar Puertas
        dibujarPuerta(g2, doorPlay, Color.GREEN, "JUGAR");
        dibujarPuerta(g2, doorTrophies, Color.ORANGE, "TROFEOS");
        dibujarPuerta(g2, doorSkins, Color.CYAN, "SKINS");
        dibujarPuerta(g2, doorCredits, Color.WHITE, "CREDITOS");
        dibujarPuerta(g2, doorTips, Color.MAGENTA, "TIPS");

        if (doorContinue != null) {
            dibujarPuerta(g2, doorContinue, new Color(255, 100, 100), "CONTINUAR");
        }

        // Jugador
        jugador.drawPlayer(g2);

        // Prompt de interacción
        if (activeDoor != null) {
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Arial", Font.BOLD, 20));
            String msg = "Presiona 'E' para " + activeDoorText;
            int txtW = g2.getFontMetrics().stringWidth(msg);
            g2.drawString(msg, (WIDTH - txtW) / 2, HEIGHT - 50);

            // Highlight door
            g2.setColor(new Color(255, 255, 255, 50));
            g2.fill(activeDoor);
        }

        g.drawImage(offscreen, 0, 0, null);
    }

    private void dibujarPuerta(Graphics2D g2, Rectangle r, Color c, String label) {
        g2.setColor(c);
        g2.fillRect(r.x, r.y, r.width, r.height);

        g2.setColor(Color.BLACK);
        g2.drawRect(r.x, r.y, r.width, r.height);

        // Marco de puerta
        g2.setStroke(new BasicStroke(3));
        g2.setColor(c.darker());
        g2.drawRect(r.x, r.y, r.width, r.height);

        // Texto encima
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Arial", Font.BOLD, 12));
        FontMetrics fm = g2.getFontMetrics();
        int tx = r.x + (r.width - fm.stringWidth(label)) / 2;
        int ty = r.y - 10;
        g2.drawString(label, tx, ty);
    }
}
