package org.example.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

public class SkinSelector extends JPanel {

    private String selectedSkin = "patricio";
    private static final Path CONFIG_FILE = Paths.get("skin_config.txt");
    private Timer animationTimer; // Timer global para sincronizar animaciones

    public SkinSelector(JFrame parentFrame) {
        setLayout(new BorderLayout());
        setBackground(new Color(40, 40, 50));

        loadSkinConfig();

        JLabel title = new JLabel("SELECCIONAR PERSONAJE", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 24));
        title.setForeground(Color.WHITE);
        title.setBorder(BorderFactory.createEmptyBorder(20, 0, 20, 0));
        add(title, BorderLayout.NORTH);

        JPanel skinsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 30, 30));
        skinsPanel.setOpaque(false);

        String[] skins = org.example.util.SkinRegistry.getAvailableSkins();
        for (String skinName : skins) {
            skinsPanel.add(createSkinOption(skinName));
        }

        add(skinsPanel, BorderLayout.CENTER);

        JButton closeButton = new JButton("Confirmar");
        closeButton.setFont(new Font("Arial", Font.BOLD, 16));
        closeButton.setBackground(new Color(60, 180, 60));
        closeButton.setForeground(Color.WHITE);
        closeButton.setFocusPainted(false);
        closeButton.addActionListener(e -> {
            saveSkinConfig();
            if (animationTimer != null)
                animationTimer.stop();
            if (parentFrame != null)
                parentFrame.dispose();
        });

        JPanel bottomPanel = new JPanel();
        bottomPanel.setOpaque(false);
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(20, 0, 20, 0));
        bottomPanel.add(closeButton);
        add(bottomPanel, BorderLayout.SOUTH);

        // Timer global para animar todos los previews al mismo tiempo
        animationTimer = new Timer(150, e -> repaint());
        animationTimer.start();
    }

    private JPanel createSkinOption(String skinName) {
        // Obtenemos datos del registry
        org.example.util.SkinRegistry.SkinData data = org.example.util.SkinRegistry.getSkinData(skinName);
        // Pre-cargar sprites idle para preview
        BufferedImage[] sprites = org.example.util.SkinRegistry.cargarSprites(data.idlePath, data.idlePrefix,
                data.idleFrames);

        JPanel panel = new JPanel() {

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (sprites != null && sprites.length > 0) {
                    // Calcular frame basado en tiempo (usando el timer que llama repaint)
                    // O simplemente incrementar frame cada repaint si el timer es lento
                    // Para suavidad, usaremos un contador ciclo simple
                    long time = System.currentTimeMillis() / 150;
                    int idx = (int) (time % sprites.length);

                    if (sprites[idx] != null) {
                        // Centrar imagen
                        int x = (getWidth() - 80) / 2;
                        g.drawImage(sprites[idx], x, 10, 80, 80, null);
                    }
                } else {
                    g.setColor(Color.RED);
                    g.drawString("?", getWidth() / 2 - 5, 50);
                }
            }
        };

        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(new Color(60, 60, 70));
        panel.setBorder(BorderFactory.createLineBorder(Color.GRAY, 2));
        panel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        panel.setPreferredSize(new Dimension(140, 140));

        // Espacio para la imagen dibujada (80px + margin)
        panel.add(Box.createVerticalStrut(100));

        JLabel nameLabel = new JLabel(skinName);
        nameLabel.setFont(new Font("Arial", Font.BOLD, 14));
        nameLabel.setForeground(Color.WHITE);
        nameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        panel.add(nameLabel);
        panel.add(Box.createVerticalStrut(10));

        // Highlight selection logic
        if (skinName.equalsIgnoreCase(selectedSkin)) {
            panel.setBorder(BorderFactory.createLineBorder(Color.YELLOW, 3));
        }

        panel.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                selectedSkin = skinName.toLowerCase();
                // Redibujar bordes
                Container parent = panel.getParent();
                for (Component c : parent.getComponents()) {
                    if (c instanceof JPanel) {
                        ((JPanel) c).setBorder(BorderFactory.createLineBorder(Color.GRAY, 2));
                    }
                }
                panel.setBorder(BorderFactory.createLineBorder(Color.YELLOW, 3));
            }
        });

        return panel;
    }

    private void saveSkinConfig() {
        try {
            Files.write(CONFIG_FILE, selectedSkin.getBytes(), StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void loadSkinConfig() {
        if (Files.exists(CONFIG_FILE)) {
            try {
                selectedSkin = new String(Files.readAllBytes(CONFIG_FILE)).trim();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public static String getSavedSkin() {
        if (Files.exists(CONFIG_FILE)) {
            try {
                return new String(Files.readAllBytes(CONFIG_FILE)).trim();
            } catch (IOException e) {
                return "patricio";
            }
        }
        return "patricio";
    }
}
