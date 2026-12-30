package com.plovdev.bombsim.audio;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.audio.AudioData;
import com.jme3.audio.AudioNode;
import com.jme3.effect.ParticleEmitter;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import org.jspecify.annotations.NonNull;

import static com.plovdev.bombsim.audio.AudioPlayerUtils.loadSound;
import static com.plovdev.bombsim.audio.AudioPlayerUtils.play;

public class AudioManager extends BaseAppState { // Single usage!
    private AssetManager assetManager;
    private Node rootNode;
    private AudioNode backgroundSound;

    private AudioNode planted;
    private AudioNode dDefused;

    private AudioNode bombTick;
    private AudioNode buttonClick;

    public void playPlant(Node root) {
        if (planted != null) {
            planted.playInstance();
        }
    }

    public void playDDefuse(Node root) {
        if (dDefused != null) {
            dDefused.playInstance();
        }
    }

    public AudioNode playBombWrong(@NonNull Node bomb) {
        checkAssetManager();
        return play(assetManager, bomb, Vector3f.ZERO, null, "assets/Sounds/bomb-tick.wav", AudioData.DataType.Buffer, false, 1);
    }

    public void playTick(@NonNull Node bomb) {
        if (bombTick != null) {
            bombTick.setLocalTranslation(bomb.getWorldTranslation());
            bombTick.playInstance();
        }
    }

    public void playButtonClick(@NonNull Spatial button) {
        if (buttonClick != null) {
            buttonClick.setLocalTranslation(button.getWorldTranslation());
            buttonClick.playInstance();
        }
    }

    public AudioNode createTrailAudio(@NonNull ParticleEmitter trail) {
        checkAssetManager();
        return play(assetManager, trail.getParent(), trail.getLocalTranslation(), null, "assets/Sounds/firework-start.wav", AudioData.DataType.Buffer, false, 0.67f);
    }

    public AudioNode createFireworkExplosion(@NonNull ParticleEmitter expl) {
        checkAssetManager();
        return play(assetManager, expl.getParent(), expl.getLocalTranslation(), null, "assets/Sounds/firework-explosion.wav", AudioData.DataType.Buffer, false, 1);
    }

    @Override
    protected void initialize(@NonNull Application application) {
        this.assetManager = application.getAssetManager();
        SimpleApplication sa = (SimpleApplication) application;
        rootNode = sa.getRootNode();
        backgroundSound = play(assetManager, rootNode, null, null, "assets/Sounds/bomb-playback.wav", AudioData.DataType.Stream, true, 0.2f);

        planted = loadSound(assetManager, null, null, "assets/Sounds/planted.wav", AudioData.DataType.Buffer, false, 1);
        rootNode.attachChild(planted);
        dDefused = loadSound(assetManager, null, null, "assets/Sounds/d-defused.wav", AudioData.DataType.Buffer, false, 1);
        rootNode.attachChild(dDefused);
        bombTick = loadSound(assetManager, rootNode.getLocalTranslation(), null, "assets/Sounds/bomb-tick.wav", AudioData.DataType.Buffer, false, 1);
        rootNode.attachChild(bombTick);
        buttonClick = loadSound(assetManager, rootNode.getLocalTranslation(), null, "assets/Sounds/button-pressed.wav", AudioData.DataType.Buffer, false, 1);
        rootNode.attachChild(buttonClick);
    }

    @Override
    protected void cleanup(Application application) {
        if (backgroundSound != null) {
            backgroundSound.stop();
            rootNode.detachChild(backgroundSound);
        }

        if (planted != null) {
            rootNode.detachChild(planted);
        }
        if (dDefused != null) {
            rootNode.detachChild(dDefused);
        }
        if (bombTick != null) {
            rootNode.detachChild(bombTick);
        }
        if (buttonClick != null) {
            rootNode.detachChild(buttonClick);
        }
    }

    private void checkAssetManager() {
        if (assetManager == null) throw new IllegalStateException("AssetManager is null");
    }

    public AudioNode getBackgroundSound() {
        return backgroundSound;
    }

    public Node getRootNode() {
        return rootNode;
    }

    @Override
    protected void onEnable() {
    }

    @Override
    protected void onDisable() {
    }
}