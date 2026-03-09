package org.example.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Panel de Créditos – mismo estilo que el menú:
 * • Fondo animado oscuro (lo heredas si lo metes en un JFrame aparte).
 * • Tarjeta glass con borde rojo.
 * • Texto blanco con puntitos rojos.
 */
public class Creditos extends JPanel {

    public Creditos() {
        setBackground(new Color(20, 20, 30));    // mismo fondo base
        setFont(new Font("Arial", Font.PLAIN, 17));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        int arc  = 30;                 // radio de curva
        int padX = 20, padY = 20;      // margen tarjeta
        int w = getWidth()  - padX*2;
        int h = getHeight() - padY*2;

        /* Tarjeta glass */
        g2.setColor(new Color(255, 255, 255, 60));
        g2.fill(new RoundRectangle2D.Float(padX, padY, w, h, arc, arc));

        /* Borde rojo */
        g2.setColor(new Color(255, 60, 60, 170));
        g2.setStroke(new BasicStroke(1.3f));
        g2.draw(new RoundRectangle2D.Float(padX+0.5f, padY+0.5f,
                w-1, h-1, arc, arc));

        /* Título */
        g2.setColor(Color.WHITE);
        g2.setFont(getFont().deriveFont(Font.BOLD, 22f));
        g2.drawString("Créditos", padX + 25, padY + 45);

        /* Lista (edita a tu gusto) */
        g2.setFont(new Font("Arial",Font.BOLD,17));
        String[] lineas = {
                "Desarrollador: E.A.R 727",
                "Diseño Gráfico: E.A.R 727",
                "Colaboradores: Luis Angel (tester)",
                "Música y SFX: Ninguno",
                "Profesor guía: Youtube, GPT",
                "Año:  2025"
        };

        int y = padY + 90;
        int salto = 26;
        for (String txt : lineas) {
            g2.setColor(new Color(220, 30, 30));   // viñeta roja
            g2.fillOval(padX + 15, y - 12, 8, 8);

            g2.setColor(Color.WHITE);
            g2.drawString(txt, padX + 35, y);
            y += salto;
        }
        g2.dispose();
    }
}
