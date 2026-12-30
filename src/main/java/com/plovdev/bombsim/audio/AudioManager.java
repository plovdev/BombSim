package com.plovdev.bombsim.audio;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.audio.AudioData;
import com.jme3.audio.AudioNode;
import com.jme3.effect.ParticleEmitter;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import org.jspecify.annotations.NonNull;

import static com.plovdev.bombsim.audio.AudioPlayerUtils.play;

public class AudioManager extends BaseAppState { // Single usage!
    private AssetManager assetManager;
    private Node rootNode;
    private AudioNode backgroundSound;

    public void playPlant(Node root) {
        if (assetManager == null) throw new IllegalStateException("AssetManager is null");
        play(assetManager, root, null, null, "assets/Sounds/planted.wav", AudioData.DataType.Buffer, false, 1);
    }

    public void playADefuse(Node root) {
        if (assetManager == null) throw new IllegalStateException("AssetManager is null");
        play(assetManager, root, null, null, "assets/Sounds/a-defused.wav", AudioData.DataType.Buffer, false, 1);
    }

    public void playDDefuse(Node root) {
        if (assetManager == null) throw new IllegalStateException("AssetManager is null");
        play(assetManager, root, null, null, "assets/Sounds/d-defused.wav", AudioData.DataType.Buffer, false, 1);
    }

    public AudioNode playTick(@NonNull Node bomb) {
        if (assetManager == null) throw new IllegalStateException("AssetManager is null");
        return play(assetManager, bomb, bomb.getLocalTranslation(), null, "assets/Sounds/bomb-tick.wav", AudioData.DataType.Buffer, false, 1);
    }

    public void playButtonClick(@NonNull Spatial button) {
        if (assetManager == null) throw new IllegalStateException("AssetManager is null");
        play(assetManager, (Node) button, button.getLocalTranslation(), null, "assets/Sounds/button-pressed.wav", AudioData.DataType.Buffer, false, 1);
    }

    public void playExplode(@NonNull Node bomb) {
        play(assetManager, bomb, bomb.getLocalTranslation(), null, "assets/Sounds/explode.wav", AudioData.DataType.Buffer, false, 1);
    }

    public AudioNode createTrailAudio(@NonNull ParticleEmitter trail) {
        return play(assetManager, trail.getParent(), trail.getLocalTranslation(), null, "assets/Sounds/firework-start.wav", AudioData.DataType.Buffer, false, 0.67f);
    }

    public AudioNode createFireworkExplosion(@NonNull ParticleEmitter expl) {
        return play(assetManager, expl.getParent(), expl.getLocalTranslation(), null, "assets/Sounds/firework-explosion.wav", AudioData.DataType.Buffer, false, 1);
    }

    @Override
    protected void initialize(@NonNull Application application) {
        this.assetManager = application.getAssetManager();
        SimpleApplication sa = (SimpleApplication) application;
        rootNode = sa.getRootNode();
        backgroundSound = AudioPlayerUtils.play(assetManager, rootNode, null, null, "assets/Sounds/bomb-playback.wav", AudioData.DataType.Stream, true, 0.2f);
    }

    @Override
    protected void cleanup(Application application) {
        backgroundSound.stop();
        rootNode.detachChild(backgroundSound);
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