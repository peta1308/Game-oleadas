package org.example.core.cutscenes;

public interface CutsceneAction {
    void start();
    void update(double deltaTime);
    boolean isFinished();
}
