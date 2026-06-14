package org.example.core.cutscenes;

public class WaitAction implements CutsceneAction {
    private double duration;
    private double timeElapsed;

    public WaitAction(double duration) {
        this.duration = duration;
    }

    @Override
    public void start() {
        timeElapsed = 0;
    }

    @Override
    public void update(double deltaTime) {
        timeElapsed += deltaTime;
    }

    @Override
    public boolean isFinished() {
        return timeElapsed >= duration;
    }
}
