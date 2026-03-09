package org.example.util;

import java.awt.*;

public class Particle {
    public double x, y, vx, vy, life, size;
    public Color color;

    public Particle(double x, double y, double vx, double vy, double life, double size, Color color) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.life = life;
        this.size = size;
        this.color = color;
    }

    public void update(double deltaTime) {
        x += vx * deltaTime;
        y += vy * deltaTime;
        life -= deltaTime * 2000; // life en ms, deltaTime en seg
    }

    public boolean isAlive() {
        return life > 0;
    }

    public void draw(Graphics2D g) {
        g.setColor(color);
        g.fillOval((int) (x - size / 2), (int) (y - size / 2), (int) size, (int) size);
    }
}
