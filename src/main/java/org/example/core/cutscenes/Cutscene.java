package org.example.core.cutscenes;

import java.util.LinkedList;
import java.util.Queue;

public class Cutscene {
    private Queue<CutsceneAction> actions = new LinkedList<>();
    private CutsceneAction currentAction;

    public void addAction(CutsceneAction action) {
        actions.add(action);
    }

    public void update(double deltaTime) {
        if (currentAction == null && !actions.isEmpty()) {
            currentAction = actions.poll();
            if (currentAction != null) {
                currentAction.start();
            }
        }

        if (currentAction != null) {
            currentAction.update(deltaTime);
            if (currentAction.isFinished()) {
                currentAction = null;
            }
        }
    }

    public boolean isFinished() {
        return actions.isEmpty() && currentAction == null;
    }
}
