package org.example.core.cutscenes;

import java.util.Arrays;
import java.util.List;

public class SlowMotionAction implements CutsceneAction {
    private final List<CutsceneAction> acciones;
    private final double factorVelocidad; // 0.3 = 30% de velocidad normal

    public SlowMotionAction(double factorVelocidad, CutsceneAction... acciones) {
        this.factorVelocidad = factorVelocidad;
        this.acciones = Arrays.asList(acciones);
    }

    @Override
    public void start() {
        for (CutsceneAction a : acciones)
            a.start();
    }

    @Override
    public void update(double deltaTime) {
        double deltaSlow = deltaTime * factorVelocidad;
        for (CutsceneAction a : acciones)
            if (!a.isFinished())
                a.update(deltaSlow);
    }

    @Override
    public boolean isFinished() {
        return acciones.stream().allMatch(CutsceneAction::isFinished);
    }
}