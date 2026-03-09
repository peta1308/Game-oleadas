package org.example.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Panel de instrucciones con estilo “glass” para que se vea
 * igual de moderno que el menú principal.
 */
public class Instrucciones extends JPanel {

    /** Constructor: color de fondo y fuente base */
    public Instrucciones() {
        setBackground(new Color(20, 20, 30));          // mismo fondo oscuro
        setFont(new Font("Arial", Font.PLAIN, 17));
    }

    /** Dibujamos las instrucciones manualmente */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();

        // Activamos antialiasing para bordes suaves
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        int ancho = getWidth();
        int alto  = getHeight();
        int arco  = 30;   // radio de la esquina redondeada

        /* --- Tarjeta “vidrio” --- */
        g2.setColor(new Color(255, 255, 255, 60));
        g2.fill(new RoundRectangle2D.Float(20, 20,
                ancho - 40, alto - 40,
                arco, arco));

        /* --- Borde rojo suave --- */
        g2.setColor(new Color(255, 60, 60, 160));
        g2.setStroke(new BasicStroke(1.3f));
        g2.draw(new RoundRectangle2D.Float(20.5f, 20.5f,
                ancho - 41, alto - 41,
                arco, arco));

        /* --- Título --- */
        g2.setColor(Color.WHITE);
        g2.setFont(getFont().deriveFont(Font.BOLD, 22f));
        g2.drawString("Informacion", 45, 65);

        /* --- Lista de instrucciones --- */
        g2.setFont(getFont());               // vuelve al tamaño 17
        int y = 110;                         // posición inicial
        int salto = 24;                      // espacio entre líneas

        // Array de textos (para que sea fácil agregar más)
        String[] textos = {
                "Puedes moverte usando W, A, S, D.",
                "Presionando o manteniendo el clic del mouse dispararas.",
                "Tienes un inventario de 3 armas.",
                "Los enemigos aumentan velocidad y vida cada ronda.",
                "Cambia de arma con 1,2,3.",
                "La tienda aparece al terminar cada ronda.",
                "Si mueres, presiona R para reiniciar.",
                "Cada enemigo tiene 5% de soltar un Power-Up:",
                "  -  Cabum: elimina a todos los enemigos.",
                "  -  MaxVida: rellena tu barra de vida.",
                "  -  Sale: -75% en mejoras durante 10s.",
                "Si presionas X podras ver el hitbox de los enemigos.",
                "Podras ganar trofeos al cumplir ciertos objetivos.",
                "¡Diviértete y buena suerte!"
        };

        // Dibujamos cada línea con un pequeño cuadro rojo como viñeta
        for (String linea : textos) {
            // Viñeta (solo si no empieza con espacio)
            if (!linea.startsWith("  •")) {
                g2.setColor(new Color(220, 30, 30));      // rojo vivo
                g2.fillOval(35, y - 12, 8, 8);
            }
            // Texto
            g2.setColor(Color.WHITE);
            g2.drawString(linea.replace("  •  ", ""), 50, y);
            y += salto;
        }
        g2.dispose();
    }
}
