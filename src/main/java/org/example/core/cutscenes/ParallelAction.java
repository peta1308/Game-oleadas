package org.example.core.cutscenes;

import java.util.Arrays;
import java.util.List;

public class ParallelAction implements CutsceneAction {
    private final List<CutsceneAction> acciones;

    public ParallelAction(CutsceneAction... acciones) {
        this.acciones = Arrays.asList(acciones);
    }

    @Override
    public void start() {
        for (CutsceneAction a : acciones)
            a.start();
    }

    @Override
    public void update(double deltaTime) {
        for (CutsceneAction a : acciones)
            if (!a.isFinished())
                a.update(deltaTime);
    }

    @Override
    public boolean isFinished() {
        return acciones.stream().allMatch(CutsceneAction::isFinished);
    }
}
