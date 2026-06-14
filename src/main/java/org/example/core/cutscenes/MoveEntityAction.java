package org.example.core.cutscenes;

import org.example.entities.Jugador;
import org.example.entities.enemies.Enemigo;

public class MoveEntityAction implements CutsceneAction {
    private final Jugador jugador;
    private Enemigo enemigo;
    private final Enemigo[] enemigoRef;
    private double startX, startY;
    private final double targetX, targetY, durationSecs;
    private double elapsedSecs;

    public MoveEntityAction(Jugador jugador, double targetX, double targetY, double durationSecs) {
        this.jugador = jugador;
        this.enemigo = null;
        this.enemigoRef = null;
        this.targetX = targetX;
        this.targetY = targetY;
        this.durationSecs = durationSecs;
    }

    public MoveEntityAction(Enemigo enemigo, double targetX, double targetY, double durationSecs) {
        this.jugador = null;
        this.enemigo = enemigo;
        this.enemigoRef = null;
        this.targetX = targetX;
        this.targetY = targetY;
        this.durationSecs = durationSecs;
    }

    public MoveEntityAction(Enemigo[] enemigoRef, double targetX, double targetY, double durationSecs) {
        this.jugador = null;
        this.enemigo = null;
        this.enemigoRef = enemigoRef;
        this.targetX = targetX;
        this.targetY = targetY;
        this.durationSecs = durationSecs;
    }

    @Override
    public void start() {
        if (enemigoRef != null && enemigoRef[0] != null)
            this.enemigo = enemigoRef[0];

        if (jugador != null) {
            startX = jugador.getX();
            startY = jugador.getY();
        } else if (enemigo != null) {
            startX = enemigo.getX();
            startY = enemigo.getY();
            enemigo.detenerAnimacionTimer();          // ← detener Timer de Swing
            enemigo.estadoAnimacion = Enemigo.Estado.CAMINANDO;
            enemigo.frameActual = 0;
        }
        elapsedSecs = 0;
    }

    @Override
    public void update(double deltaTime) {
        elapsedSecs += deltaTime;
        double t = Math.min(elapsedSecs / durationSecs, 1.0);

        double currentX = startX + (targetX - startX) * t;
        double currentY = startY + (targetY - startY) * t;

        if (jugador != null) {
            jugador.setX((int) Math.round(currentX));
            jugador.setY((int) Math.round(currentY));
            jugador.setEstadoAnimacion(t < 1.0
                    ? Jugador.EstadoAnimacion.CAMINANDO
                    : Jugador.EstadoAnimacion.IDLE);

        } else if (enemigo != null) {
            if (t < 1.0) {
                // Moviéndose: actualizar posición y dirección
                enemigo.setX((int) Math.round(currentX));
                enemigo.setY((int) Math.round(currentY));
                enemigo.setMirandoDerecha(targetX > startX);
            }
            // t == 1.0: posición fija, animacionTimer sigue solo
        }
    }

    @Override
    public boolean isFinished() {
        return elapsedSecs >= durationSecs;
    }
}