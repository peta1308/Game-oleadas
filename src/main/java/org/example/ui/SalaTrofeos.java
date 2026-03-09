package org.example.ui;

import org.example.config.TrophyManager;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;
import java.util.Set;

public class SalaTrofeos extends JPanel {

    private final TrophyManager trophyManager;

    public SalaTrofeos() {
        setLayout(new BorderLayout());
        setBackground(new Color(30, 30, 40));

        // Título estilizado
        JLabel titulo = new JLabel("SALA DE TROFEOS", SwingConstants.CENTER);
        titulo.setFont(new Font("Arial", Font.BOLD, 28));
        titulo.setForeground(new Color(255, 215, 0)); // Dorado
        titulo.setBorder(BorderFactory.createEmptyBorder(20, 0, 20, 0));
        add(titulo, BorderLayout.NORTH);

        // Instanciar TrophyManager para leer datos
        trophyManager = new TrophyManager(); // Esto llamará a cargar(), leyendo stats.txt

        // Panel central con Grid para los trofeos
        JPanel gridPanel = new JPanel(new GridLayout(0, 3, 15, 15)); // 3 columnas, gap de 15
        gridPanel.setBackground(new Color(30, 30, 40));
        gridPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 20, 20));

        String[] allIds = trophyManager.getAllTrophyIds();
        Set<String> unlocked = trophyManager.getTrofeosDesbloqueados();

        for (String id : allIds) {
            boolean isUnlocked = unlocked.contains(id);
            gridPanel.add(crearPanelTrofeo(id, isUnlocked));
        }

        // ScrollPane por si hay muchos trofeos
        JScrollPane scrollPane = new JScrollPane(gridPanel);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);
    }

    private JPanel crearPanelTrofeo(String id, boolean desbloqueado) {
        return new TrofeoCard(id, desbloqueado);
    }

    // Clase interna para la tarjeta animada
    class TrofeoCard extends JPanel {
        private final String id;
        private final boolean desbloqueado;
        private boolean hover = false;
        private float scale = 1.0f;
        private final Timer animTimer;
        private Image iconImage;

        public TrofeoCard(String id, boolean desbloqueado) {
            this.id = id;
            this.desbloqueado = desbloqueado;
            setOpaque(false);
            setCursor(new Cursor(Cursor.HAND_CURSOR));

            // Cargar imagen
            try {
                java.net.URL url = getClass().getResource("/trophys/" + id + ".png");
                if (url != null) {
                    iconImage = new ImageIcon(url).getImage();
                }
            } catch (Exception ignored) {
            }

            // Timer para animación suave
            animTimer = new Timer(15, e -> {
                float targetScale = hover ? 1.05f : 1.0f;
                if (Math.abs(scale - targetScale) > 0.001f) {
                    scale += (targetScale - scale) * 0.2f;
                    repaint();
                } else {
                    scale = targetScale;
                    ((Timer) e.getSource()).stop();
                }
            });

            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    animTimer.start();
                }

                public void mouseExited(MouseEvent e) {
                    hover = false;
                    animTimer.start();
                }
            });

            // Tooltip con estado
            setToolTipText(desbloqueado ? "¡Completado!" : "Aún no desbloqueado");
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            int w = getWidth();
            int h = getHeight();

            // Centro para escalar
            int cx = w / 2;
            int cy = h / 2;

            // Transformar
            AffineTransform oldAT = g2.getTransform();
            g2.translate(cx, cy);
            g2.scale(scale, scale);
            g2.translate(-cx, -cy);

            // Fondo Tarjeta
            int margin = 5;
            RoundRectangle2D background = new RoundRectangle2D.Float(margin, margin, w - margin * 2, h - margin * 2, 20,
                    20);

            if (desbloqueado) {
                g2.setColor(new Color(50, 50, 60));
            } else {
                g2.setColor(new Color(35, 35, 40));
            }
            g2.fill(background);

            // Borde
            if (desbloqueado) {
                g2.setColor(hover ? new Color(255, 230, 100) : new Color(255, 215, 0));
                g2.setStroke(new BasicStroke(2f));
            } else {
                g2.setColor(new Color(80, 80, 80));
                g2.setStroke(new BasicStroke(1f));
            }
            g2.draw(background);

            // Contenido
            int contentY = margin + 15;

            // Icono
            int iconSize = 64;
            int iconX = (w - iconSize) / 2;

            if (iconImage != null) {
                if (desbloqueado) {
                    g2.drawImage(iconImage, iconX, contentY, iconSize, iconSize, null);
                } else {
                    // Dibujar silueta oscura o gris
                    Composite oldComp = g2.getComposite();
                    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f));
                    g2.drawImage(iconImage, iconX, contentY, iconSize, iconSize, null);
                    g2.setComposite(oldComp);

                    // Candado overlay (opcional, o simple texto)
                    g2.setColor(new Color(200, 200, 200, 100));
                    // g2.fillOval(iconX, contentY, iconSize, iconSize);
                }
            } else {
                // Placeholder
                g2.setColor(desbloqueado ? Color.ORANGE : Color.DARK_GRAY);
                g2.fillOval(iconX, contentY, iconSize, iconSize);
            }

            contentY += iconSize + 10;

            // Texto
            String titulo = trophyManager.getTituloTrofeo(id);
            g2.setFont(new Font("Arial", Font.BOLD, 12));
            FontMetrics fm = g2.getFontMetrics();

            // Wrappeado simple manual o html rendering si usara JLabel, pero aqui es
            // paintComponent puro
            // Para simplificar, usaremos dibujo de strings centrado, dividiendo si es muy
            // largo
            g2.setColor(desbloqueado ? Color.WHITE : Color.GRAY);

            // Usar un helper simple para centrar texto o dibujar múltiples líneas
            int textX = w / 2;
            int lineHeight = fm.getHeight();

            // Hack rápido para multilínea: dividir por "!" o espacio si muy largo
            // Dado que las descripciones son cortas, intentemos drawing string directo
            // O mejor: "Titulo" \n "Subtitulo" style

            String[] parts = titulo.split("! ");
            if (parts.length > 1) {
                String p1 = parts[0] + "!";
                String p2 = parts[1];

                g2.drawString(p1, textX - fm.stringWidth(p1) / 2, contentY + lineHeight);

                g2.setFont(new Font("Arial", Font.PLAIN, 11));
                fm = g2.getFontMetrics();
                g2.drawString(p2, textX - fm.stringWidth(p2) / 2, contentY + lineHeight * 2 + 2);
            } else {
                g2.drawString(titulo, textX - fm.stringWidth(titulo) / 2, contentY + lineHeight);
            }

            g2.setTransform(oldAT);
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(160, 150);
        }
    }
}
