package org.example.util;

import java.awt.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ParticleSystem {
    // Es crucial que 'particles' sea la clave de sincronización
    private final List<Particle> particles = new ArrayList<>();

    public void addParticle(Particle particle) {
        // ✅ Sincronización para escritura (agregar)
        synchronized (particles) {
            particles.add(particle);
        }
    }

    public void addParticles(int n, double cx, double cy, double spread, double speed, double life, double size,
            Color color) {
        // ✅ Sincronización para escritura (agregar)
        synchronized (particles) {
            for (int i = 0; i < n; i++) {
                double angle = Math.random() * 2 * Math.PI;
                double velocity = speed * (0.5 + 0.5 * Math.random());
                double vx = Math.cos(angle) * velocity * spread;
                double vy = Math.sin(angle) * velocity * spread;
                particles.add(new Particle(cx, cy, vx, vy, life + Math.random() * 200, size, color));
            }
        }
    }

    public void update(double deltaTime) {
        // ✅ Sincronización para escritura (eliminar)
        synchronized (particles) {
            Iterator<Particle> it = particles.iterator();
            while (it.hasNext()) {
                Particle p = it.next();
                p.update(deltaTime);
                if (!p.isAlive())
                    it.remove();
            }
        }
    }

    public void draw(Graphics2D g) {
        // ✅ Sincronización para lectura (dibujar)
        synchronized (particles) {
            for (Particle p : particles) {
                p.draw(g);
            }
        }
    }
}
