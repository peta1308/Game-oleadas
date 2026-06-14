package org.example.core.cutscenes;

import org.example.core.GameLoop;
import javax.sound.sampled.*;
import java.io.BufferedInputStream;
import java.io.InputStream;

public class CutsceneManager {
    private Cutscene currentCutscene;
    public GameLoop gameLoop;

    // For dialog
    public String currentDialog = "";
    public String visibleDialog = "";
    public int charIndex = 0;
    public double timeSinceLastChar = 0;
    public boolean dialogFinished = false;
    public boolean showingDialog = false;
    
    // For camera
    public boolean cameraOverride = false;
    public double cameraTargetX = 0;
    public double cameraTargetY = 0;
    public double cameraZoom = 1.0;

    // For props
    public boolean isWeaponOnFloor = false;
    public double weaponX = 0, weaponY = 0;

    // Sound
    private Clip[] clips;
    private int clipIndex = 0;
    private final int TOTAL_CLIPS = 5;

    public CutsceneManager(GameLoop gameLoop) {
        this.gameLoop = gameLoop;
        cargarRecursosSonido();
    }

    private void cargarRecursosSonido() {
        try {
            clips = new Clip[TOTAL_CLIPS];
            for (int i = 0; i < TOTAL_CLIPS; i++) {
                InputStream is = getClass().getResourceAsStream("/click2.wav");
                if (is == null) return;
                
                AudioInputStream as = AudioSystem.getAudioInputStream(new BufferedInputStream(is));
                AudioFormat baseFormat = as.getFormat();
                AudioFormat targetFormat = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED, 44100, 16, 
                    baseFormat.getChannels(), baseFormat.getChannels() * 2, 44100, false
                );
                
                AudioInputStream finalStream = AudioSystem.getAudioInputStream(targetFormat, as);
                clips[i] = AudioSystem.getClip();
                clips[i].open(finalStream);
            }
        } catch (Exception e) {
            System.err.println("Error cargando sonido de typing: " + e.getMessage());
        }
    }

    private void sonarTyping() {
        if (clips == null) return;
        Clip p = clips[clipIndex];
        if (p != null) {
            p.setFramePosition(0);
            p.start();
        }
        clipIndex = (clipIndex + 1) % TOTAL_CLIPS;
    }

    public void startCutscene(Cutscene cutscene) {
        this.currentCutscene = cutscene;
    }

    public void update(double deltaTime) {
        if (currentCutscene != null) {
            currentCutscene.update(deltaTime);
            if (currentCutscene.isFinished()) {
                currentCutscene = null;
                gameLoop.enCinematica = false;
                cameraOverride = false;
                showingDialog = false;
                isWeaponOnFloor = false;
            }
        }

        if (showingDialog && charIndex < currentDialog.length()) {
            timeSinceLastChar += deltaTime;
            if (timeSinceLastChar > 0.05) { // 50ms per character
                char letra = currentDialog.charAt(charIndex);
                visibleDialog += letra;
                charIndex++;
                timeSinceLastChar = 0;
                
                if (letra != ' ') sonarTyping();
            }
            if (charIndex >= currentDialog.length()) {
                dialogFinished = true;
            }
        }
    }

    public void startDialog(String text) {
        this.currentDialog = text;
        this.visibleDialog = "";
        this.charIndex = 0;
        this.timeSinceLastChar = 0;
        this.dialogFinished = false;
        this.showingDialog = true;
    }

    public void endDialog() {
        this.showingDialog = false;
        this.dialogFinished = false;
    }
    
    public boolean isCutsceneActive() {
        return currentCutscene != null;
    }
    
    // For fast-forwarding dialog with Space
    public void skipDialog() {
        if (showingDialog && !dialogFinished) {
            visibleDialog = currentDialog;
            charIndex = currentDialog.length();
            dialogFinished = true;
        }
    }
}
