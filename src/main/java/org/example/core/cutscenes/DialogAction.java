package org.example.core.cutscenes;

public class DialogAction implements CutsceneAction {
    private CutsceneManager manager;
    private String text;
    private double autoCloseDelay;
    private double timeElapsedSinceFinished;
    private boolean finished = false;

    public DialogAction(CutsceneManager manager, String text, double autoCloseDelay) {
        this.manager = manager;
        this.text = text;
        this.autoCloseDelay = autoCloseDelay;
    }

    @Override
    public void start() {
        manager.startDialog(text);
        timeElapsedSinceFinished = 0;
        finished = false;
    }

    @Override
    public void update(double deltaTime) {
        if (finished) return;
        if (manager.dialogFinished) {
            timeElapsedSinceFinished += deltaTime;
        }
    }

    @Override
    public boolean isFinished() {
        if (finished) return true;
        if (manager.dialogFinished && timeElapsedSinceFinished >= autoCloseDelay) {
            manager.endDialog();
            finished = true;
            return true;
        }
        return false;
    }
}
