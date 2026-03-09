package org.example.entities.enemies;

import org.example.entities.Jugador;
import org.example.entities.collectibles.PowerUp;
import org.example.view.Render;
import java.awt.*;
import java.util.ArrayList;

public class MiniBoss extends Enemigo {

    // =========================================================
    // --- Ajustes del Sprite ---
    private static final int CANNON_DRAW_SIZE = 10;
    private static final int RAY_ORIGIN_Y_OFFSET = 0;

    // --- Configuración ---
    private static final int TELEGRAPH_MS = 1000; // Duración telegraph
    private static final int RAY_MS = 1000; // Duración del rayo
    private static final int MOVE_MS = 3000; // Movimiento tras disparo
    private static final int RAY_THICKNESS = 15;
    private static final int RAY_DAMAGE = 35;
    private static final double BOSS_SPEED = 70.0;
    private static final double RAY_SPEED = 20.0;
    private static final int MAX_BOSS_HEALTH = 5000;
    private static final int RAY_DAMAGE_COOLDOWN_MS = 250;

    // =========================================================
    private enum BossState {
        TELEGRAPH, RAY, MOVING
    }

    private BossState state = BossState.TELEGRAPH;
    private long stateStartMs = 0;

    private double aimAngle = 0; // Dirección hacia jugador mientras telegraph
    private double fixedRayAngle = 0; // Dirección del rayo
    private double rayX, rayY; // Punta del rayo

    private long lastRayDamageTimeJugador = 0;
    private long lastRayDamageTimeEnemigos = 0;

    // =========================================================
    public MiniBoss() {
        super();
        setAncho(40);
        setAlto(40);
        this.spriteAncho = 60;
        this.spriteAlto = 60;
    }

    private int getCenterX() {
        return getX() + getAncho() / 2;
    }

    private int getRayOriginY() {
        return getY() + getAlto() / 2 + RAY_ORIGIN_Y_OFFSET;
    }

    // =========================================================
    @Override
    public void reset(int x, int y, int ronda,
            ArrayList<Enemigo> enemigos,
            ArrayList<PowerUp> powers,
            Jugador jugador) {
        super.reset(x, y, ronda, enemigos, powers, jugador);
        this.setVida(MAX_BOSS_HEALTH);
        this.velocidad = BOSS_SPEED;

        state = BossState.TELEGRAPH;
        stateStartMs = System.currentTimeMillis();

        rayX = getCenterX();
        rayY = getRayOriginY();

        lastRayDamageTimeJugador = 0;
        lastRayDamageTimeEnemigos = 0;
    }

    // =========================================================
    public void updateBoss(Jugador jugador, Render render, double deltaTime, ArrayList<Enemigo> enemigos) {
        if (!isActivo() || jugador == null)
            return;
        long now = System.currentTimeMillis();

        // Actualiza la pupila solo si no estamos disparando
        if (state != BossState.RAY) {
            aimAngle = Math.atan2(
                    jugador.getY() + jugador.getAlto() / 2 - getRayOriginY(),
                    jugador.getX() + jugador.getAncho() / 2 - getCenterX());
        }

        switch (state) {
            case TELEGRAPH -> {
                if (now - stateStartMs >= TELEGRAPH_MS) {
                    state = BossState.RAY;
                    stateStartMs = now;
                    fixedRayAngle = aimAngle; // fijar la dirección del rayo
                    rayX = getCenterX();
                    rayY = getRayOriginY();
                    if (render != null)
                        render.startShake(200, 12);
                }
            }

            case RAY -> {
                moveRay();
                aplicarDanoConRayo(jugador);
                aplicarDanoEnemigos(enemigos);
                if (now - stateStartMs >= RAY_MS) {
                    state = BossState.MOVING;
                    stateStartMs = now;
                }
            }

            case MOVING -> {
                seguirJugador(jugador, deltaTime);
                if (now - stateStartMs >= MOVE_MS) {
                    state = BossState.TELEGRAPH;
                    stateStartMs = now;
                }
            }
        }
    }

    private void moveRay() {
        rayX += Math.cos(fixedRayAngle) * RAY_SPEED;
        rayY += Math.sin(fixedRayAngle) * RAY_SPEED;
    }

    // =============================
    private void aplicarDanoConRayo(Jugador jugador) {
        long now = System.currentTimeMillis();
        if (now - lastRayDamageTimeJugador < RAY_DAMAGE_COOLDOWN_MS)
            return;

        int cx = getCenterX();
        int cy = getRayOriginY();
        int jx = jugador.getX() + jugador.getAncho() / 2;
        int jy = jugador.getY() + jugador.getAlto() / 2;

        double dx = rayX - cx;
        double dy = rayY - cy;
        double lenSq = dx * dx + dy * dy;
        if (lenSq < 0.01)
            return;

        double t = ((jx - cx) * dx + (jy - cy) * dy) / lenSq;
        t = Math.max(0, Math.min(1, t));
        double closestX = cx + dx * t;
        double closestY = cy + dy * t;

        double hitRadius = 12 + RAY_THICKNESS / 2.0;
        double distSq = Math.pow(closestX - jx, 2) + Math.pow(closestY - jy, 2);

        if (distSq <= hitRadius * hitRadius) {
            jugador.recibirDanio(RAY_DAMAGE);
            lastRayDamageTimeJugador = now;
        }
    }

    // =============================
    private void aplicarDanoEnemigos(ArrayList<Enemigo> enemigos) {
        if (enemigos == null || enemigos.isEmpty())
            return;

        long now = System.currentTimeMillis();
        if (now - lastRayDamageTimeEnemigos < RAY_DAMAGE_COOLDOWN_MS)
            return;

        int cx = getCenterX();
        int cy = getRayOriginY();

        double dx = rayX - cx;
        double dy = rayY - cy;
        double lenSq = dx * dx + dy * dy;
        if (lenSq < 0.01)
            return;

        ArrayList<Enemigo> copia;
        synchronized (enemigos) {
            copia = new ArrayList<>(enemigos);
        }

        for (Enemigo e : copia) {
            if (e == null || !e.isActivo() || e == this)
                continue;

            int ex = e.getX() + e.getAncho() / 2;
            int ey = e.getY() + e.getAlto() / 2;

            double t = ((ex - cx) * dx + (ey - cy) * dy) / lenSq;
            t = Math.max(0, Math.min(1, t));
            double closestX = cx + dx * t;
            double closestY = cy + dy * t;

            double hitRadius = Math.max(e.getAncho(), e.getAlto()) / 2.0 + RAY_THICKNESS / 2.0;
            double distSq = Math.pow(closestX - ex, 2) + Math.pow(closestY - ey, 2);

            if (distSq <= hitRadius * hitRadius) {
                e.recibirDanio(RAY_DAMAGE);
            }
        }

        lastRayDamageTimeEnemigos = now;
    }

    // =========================================================
    @Override
    public void drawEnemigo(Graphics g) {
        if (!isActivo())
            return;

        int cx = getCenterX();
        int cy = getRayOriginY();

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // =========================
        // Dibujar ojo y pupila
        double dx = Math.cos(aimAngle);
        double dy = Math.sin(aimAngle);
        double maxDist = (spriteAncho / 2.0) - (CANNON_DRAW_SIZE / 2.0);
        int pupilX = (int) (cx + dx * maxDist - CANNON_DRAW_SIZE / 2);
        int pupilY = (int) (cy + dy * maxDist - CANNON_DRAW_SIZE / 2);

        g2.setColor(new Color(150, 0, 0));
        g2.fillOval(cx - spriteAncho / 2, cy - spriteAlto / 2, spriteAncho, spriteAlto);

        g2.setColor(Color.WHITE);
        g2.fillOval(pupilX, pupilY, CANNON_DRAW_SIZE, CANNON_DRAW_SIZE);

        // =========================
        // Telegraph
        if (state == BossState.TELEGRAPH) {
            Stroke dashed = new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    10, new float[] { 10, 10 }, 0);
            g2.setStroke(dashed);
            g2.setColor(new Color(255, 255, 140, 160));
            int ex = (int) (cx + Math.cos(aimAngle) * 1200);
            int ey = (int) (cy + Math.sin(aimAngle) * 1200);
            g2.drawLine(cx, cy, ex, ey);
        }

        // =========================
        // Rayo
        if (state == BossState.RAY) {
            g2.setStroke(new BasicStroke(RAY_THICKNESS, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(255, 255, 100));
            g2.drawLine(cx, cy, (int) rayX, (int) rayY);
        }

        // =========================
        // Barra de vida
        int barraAncho = 80;
        int barraX = cx - barraAncho / 2;
        int barraY = getY() - 12;
        double pct = getVida() / (double) MAX_BOSS_HEALTH;
        g2.setColor(Color.DARK_GRAY);
        g2.fillRect(barraX, barraY, barraAncho, 5);
        g2.setColor(pct > 0.6 ? Color.GREEN : pct > 0.3 ? Color.ORANGE : Color.RED);
        g2.fillRect(barraX, barraY, (int) (barraAncho * pct), 5);
        g2.setColor(Color.GRAY);
        g2.drawRect(barraX, barraY, barraAncho, 5);

        g2.dispose();
    }
}
