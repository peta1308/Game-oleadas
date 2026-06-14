package org.example.core.cutscenes;

public class FunctionAction implements CutsceneAction {
    private Runnable function;
    private boolean executed = false;

    public FunctionAction(Runnable function) {
        this.function = function;
    }

    @Override
    public void start() {
        if (function != null) {
            function.run();
        }
        executed = true;
    }

    @Override
    public void update(double deltaTime) {
        // Nothing to update
    }

    @Override
    public boolean isFinished() {
        return executed;
    }
}
