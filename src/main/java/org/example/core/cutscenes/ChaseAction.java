package org.example.core.cutscenes;

import org.example.entities.enemies.Enemigo;

public class ChaseAction implements CutsceneAction {
    private final Enemigo[] ref;
    private Enemigo enemigo;
    private final double targetX, targetY;
    private final double velocidad;
    private final double duracion;
    private double elapsed;

    public ChaseAction(Enemigo[] ref, double targetX, double targetY, double velocidad, double duracion) {
        this.ref = ref;
        this.targetX = targetX;
        this.targetY = targetY;
        this.velocidad = velocidad;
        this.duracion = duracion;
    }

    @Override
    public void start() {
        if (ref != null && ref[0] != null) {
            enemigo = ref[0];
            enemigo.detenerAnimacionTimer();
            enemigo.estadoAnimacion = Enemigo.Estado.CAMINANDO;
            enemigo.frameActual = 0;
        }
        elapsed = 0;
    }

    @Override
    public void update(double deltaTime) {
        elapsed += deltaTime;
        if (enemigo == null) return;

        double dx = targetX - enemigo.getX();
        double dy = targetY - enemigo.getY();
        double dist = Math.hypot(dx, dy);

        if (dist > 2) {
            double move = velocidad * deltaTime;
            enemigo.setX((int) Math.round(enemigo.getX() + (dx / dist) * move));
            enemigo.setY((int) Math.round(enemigo.getY() + (dy / dist) * move));
            enemigo.setMirandoDerecha(dx < 0); // viene desde la derecha hacia el jugador
        }
        // Aunque llegue al destino, elapsed sigue corriendo
        // y el game loop sigue llamando actualizarAnimacionManual — nunca se congela
    }

    @Override
    public boolean isFinished() {
        return elapsed >= duracion;
    }
}