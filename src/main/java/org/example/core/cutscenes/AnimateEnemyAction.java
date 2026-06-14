package org.example.core.cutscenes;

import org.example.entities.enemies.Enemigo;

public class AnimateEnemyAction implements CutsceneAction {
    private final Enemigo[] ref;
    private Enemigo enemigo;
    private final double duracion;
    private double elapsed;

    public AnimateEnemyAction(Enemigo[] ref, double duracion) {
        this.ref = ref;
        this.duracion = duracion;
    }

    @Override
    public void start() {
        if (ref[0] != null) {
            enemigo = ref[0];
            if (enemigo.estadoAnimacion != Enemigo.Estado.CAMINANDO)
                enemigo.iniciarAnimacion(Enemigo.Estado.CAMINANDO);
        }
        elapsed = 0;
    }

    @Override
    public void update(double deltaTime) {
        elapsed += deltaTime;
    }

    @Override
    public boolean isFinished() {
        return elapsed >= duracion;
    }
}