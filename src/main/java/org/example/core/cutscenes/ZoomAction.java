package org.example.core.cutscenes;

public class ZoomAction implements CutsceneAction {
    private CutsceneManager manager;
    private double targetX;
    private double targetY;
    private double targetZoom;
    private double duration;
    
    private double startX;
    private double startY;
    private double startZoom;
    private double timeElapsed;

    public ZoomAction(CutsceneManager manager, double targetX, double targetY, double targetZoom, double duration) {
        this.manager = manager;
        this.targetX = targetX;
        this.targetY = targetY;
        this.targetZoom = targetZoom;
        this.duration = duration;
    }

    @Override
    public void start() {
        if (!manager.cameraOverride) {
            manager.cameraTargetX = manager.gameLoop.jugador.getX() + manager.gameLoop.jugador.getAncho() / 2.0;
            manager.cameraTargetY = manager.gameLoop.jugador.getY() + manager.gameLoop.jugador.getAlto() / 2.0;
        }
        manager.cameraOverride = true;
        startX = manager.cameraTargetX;
        startY = manager.cameraTargetY;
        startZoom = manager.cameraZoom;
        timeElapsed = 0;
    }

    @Override
    public void update(double deltaTime) {
        timeElapsed += deltaTime;
        double t = Math.min(1.0, timeElapsed / duration);
        
        // Smooth step
        t = t * t * (3f - 2f * t);

        manager.cameraTargetX = startX + (targetX - startX) * t;
        manager.cameraTargetY = startY + (targetY - startY) * t;
        manager.cameraZoom = startZoom + (targetZoom - startZoom) * t;
    }

    @Override
    public boolean isFinished() {
        return timeElapsed >= duration;
    }
}
