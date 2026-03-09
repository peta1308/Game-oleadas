package org.example.animations;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.HashSet;
import java.util.Set;
import javax.sound.sampled.*;
import java.io.BufferedInputStream;
import java.io.InputStream;

// TODO ESTO PARA UNA SIMPLE ANIMACION Y MOVIMIENTO SUAVE EN JAVA SWING :c

public class escena extends JPanel implements Runnable {

    private enum Estado { ENTRANDO, DIALOGANDO, CAMINATA_LIBRE }
    private Estado estadoActual = Estado.ENTRANDO;

    // Física del Jugador
    private double playerX = -50, playerY = 150;
    private double velX = 0, velY = 0;
    private final double ACEL = 0.8, FRICCION = 0.82, MAX_VEL = 5.0;
    private double targetX = 100; 

    // Sistema de Diálogo (Máquina de escribir)
    private String dialogoCompleto = "¡Prueba: Animaciones y Sonidos con java :C!";
    private String indications = "Puedes moverte usando WASD";
    private String dialogoVisible = "";
    private int indiceLetra = 0;
    private int contadorFrames = 0;
    private float uiAlpha = 1.0f; // 1.0 es opaco, 0.0 es transparente
    private boolean iniciandoDesvanecimiento = false;
    private final float VELOCIDAD_FADE = 0.02f; // Qué tan rápido desaparece

    // --- NUEVAS VARIABLES DE SONIDO ---
    private Clip[] clips;
    private int clipIndex = 0;
    private final int TOTAL_CLIPS = 5;

    public Timer timer;

    // Control de Teclas
    private final Set<Integer> teclasPulsadas = new HashSet<>();

    public escena() {
        setFocusable(true);
        
        // Cargar sonidos al iniciar
        cargarRecursosSonido();

        addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e) {
                teclasPulsadas.add(e.getKeyCode());
                // Saltar o cerrar diálogo
                if (estadoActual == Estado.DIALOGANDO && e.getKeyCode() == KeyEvent.VK_SPACE) {

                    if (indiceLetra < dialogoCompleto.length()) {
                        dialogoVisible = dialogoCompleto; // Salto instantáneo del texto
                        indiceLetra = dialogoCompleto.length();

                    } else {
                        estadoActual = Estado.CAMINATA_LIBRE;
                        dialogoVisible = "";
                        indiceLetra = 0;
                        contadorFrames = 0;
                        uiAlpha = 1.0f;
                        iniciandoDesvanecimiento = false;

                        if(timer != null && timer.isRunning()){timer.stop();}

                        timer = new Timer(2500, evt -> {
                            iniciandoDesvanecimiento = true;
                            repaint();
                        });
                        
                        timer.setRepeats(false);
                        timer.start();
                    }
                }
            }
            public void keyReleased(KeyEvent e) { teclasPulsadas.remove(e.getKeyCode()); }
        });

        new Thread(this).start();
    }

    // --- MÉTODO PARA CARGAR EL POOL DE SONIDOS ---
    private void cargarRecursosSonido() {
        try {
            clips = new Clip[TOTAL_CLIPS];
            for (int i = 0; i < TOTAL_CLIPS; i++) {
                InputStream is = getClass().getResourceAsStream("/click2.wav");
                if (is == null) return;
                
                AudioInputStream as = AudioSystem.getAudioInputStream(new BufferedInputStream(is));
                AudioFormat baseFormat = as.getFormat();
                AudioFormat targetFormat = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED, 44100, 16, 
                    baseFormat.getChannels(), baseFormat.getChannels() * 2, 44100, false
                );
                
                AudioInputStream finalStream = AudioSystem.getAudioInputStream(targetFormat, as);
                clips[i] = AudioSystem.getClip();
                clips[i].open(finalStream);
            }
        } catch (Exception e) {
            System.err.println("Error cargando sonido: " + e.getMessage());
        }
    }

    // --- MÉTODO PARA DISPARAR EL SONIDO ---
    private void sonarTyping() {
        if (clips == null) return;
        Clip p = clips[clipIndex];
        if (p != null) {
            p.setFramePosition(0);
            p.start();
        }
        clipIndex = (clipIndex + 1) % TOTAL_CLIPS;
    }

    private void actualizar() {

        if(iniciandoDesvanecimiento && uiAlpha > 0f){
            uiAlpha -= VELOCIDAD_FADE;
            if(uiAlpha < 0) uiAlpha = 0;
        }

        switch (estadoActual) {
            case ENTRANDO:
                double dx = targetX - playerX;
                playerX += dx * 0.05; // Suavizado de entrada
                if (dx < 1) {
                    playerX = targetX;
                    estadoActual = Estado.DIALOGANDO;
                }
                break;

            case DIALOGANDO:
                // Efecto máquina de escribir: agrega una letra cada 3 frames
                contadorFrames++;
                if (contadorFrames % 3 == 0 && indiceLetra < dialogoCompleto.length()) {
                    char letra = dialogoCompleto.charAt(indiceLetra);
                    dialogoVisible += letra;
                    indiceLetra++;
                    
                    // Sonar si no es un espacio
                    if (letra != ' ') sonarTyping();
                }
                break;

            case CAMINATA_LIBRE:
                actualizarFisica();
                
                // --- NUEVA LÓGICA DE TEXTO ---
                contadorFrames++;
                if (contadorFrames % 3 == 0 && indiceLetra < indications.length()) {
                    char letra = indications.charAt(indiceLetra);
                    dialogoVisible += letra;
                    indiceLetra++;
                    
                    // Sonar si no es un espacio
                    if (letra != ' ') sonarTyping();
                }
                break;
        }
    }

    private void actualizarFisica() {
        if (teclasPulsadas.contains(KeyEvent.VK_A))  velX -= ACEL;
        if (teclasPulsadas.contains(KeyEvent.VK_D)) velX += ACEL;
        if (teclasPulsadas.contains(KeyEvent.VK_W))    velY -= ACEL;
        if (teclasPulsadas.contains(KeyEvent.VK_S))  velY += ACEL;

        // Fricción
        velX *= FRICCION;
        velY *= FRICCION;

        // Limitar velocidad
        velX = Math.max(-MAX_VEL, Math.min(MAX_VEL, velX));
        velY = Math.max(-MAX_VEL, Math.min(MAX_VEL, velY));

        playerX += velX;
        playerY += velY;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Fondo
        g2d.setColor(new Color(240, 240, 240));
        g2d.fillRect(0, 0, getWidth(), getHeight());

        // Dibujar Jugador con inclinación por velocidad
        g2d.setColor(new Color(70, 130, 180));
        g2d.translate(playerX + 20, playerY + 20);
        g2d.rotate(Math.toRadians(velX * 2)); // Inclinación estética
        g2d.fillRoundRect(-20, -20, 40, 40, 12, 12);
        g2d.setTransform(new java.awt.geom.AffineTransform()); // Reset

       if(uiAlpha > 0){

        int alphaFondo = (int) (160 * uiAlpha);
        int alphaTexto = (int) (255 * uiAlpha);

        if (estadoActual == Estado.DIALOGANDO || estadoActual == Estado.CAMINATA_LIBRE) {
            // Rectángulo con alpha animado
            g2d.setColor(new Color(0, 0, 0, alphaFondo));
            g2d.fillRoundRect(40, 260, 520, 70, 15, 15);

            // Texto con alpha animado
            g2d.setColor(new Color(255, 255, 255, alphaTexto));
            g2d.setFont(new Font("SansSerif", Font.PLAIN, 14));
            g2d.drawString(dialogoVisible, 60, 295);

            if (estadoActual == Estado.DIALOGANDO && indiceLetra >= dialogoCompleto.length()) {
                g2d.setFont(new Font("SansSerif", Font.BOLD, 10));
                g2d.drawString("[PRESS SPACE TO MOVE]", 360, 315);
            }
        }
            
        }
    }

    @Override
    public void run() {
        while (true) {
            actualizar();
            repaint();
            try { Thread.sleep(16); } catch (Exception e) {}
        }
    }

    public static void main(String[] args) {
        JFrame f = new JFrame(" intento de cinematica y movimiento");
        f.add(new escena());
        f.setSize(620, 420);
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        f.setLocationRelativeTo(null);
        f.setVisible(true);
    }
}