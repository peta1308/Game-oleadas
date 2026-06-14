package org.example.animations;


import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class AnimacionLimpia extends JPanel implements ActionListener {
    private double x = 0;
    private double targetX = 500;
    private double easing = 0.05; // Factor de suavizado

    public AnimacionLimpia() {
        Timer timer = new Timer(12, this); // ~60 FPS
        timer.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        
        // Antialiasing para bordes suaves
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        g2d.setColor(new Color(50, 150, 250));
        g2d.fillOval((int)x, 100, 50, 50);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        // Lógica de movimiento suave (Lerp simplificado)
        double dx = targetX - x;
        x += dx * easing;
        
        repaint();
    }

    public static void main(String[] args) {
        JFrame frame = new JFrame("Animación Limpia");
        frame.add(new AnimacionLimpia());
        frame.setLocation(350,200);
        frame.setSize(600, 300);
        
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);
    }
}