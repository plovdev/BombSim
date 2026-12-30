package com.plovdev.bombsim.states;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.audio.AudioData;
import com.jme3.audio.AudioNode;
import com.jme3.effect.ParticleEmitter;
import com.jme3.effect.ParticleMesh;
import com.jme3.effect.shapes.EmitterSphereShape;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.plovdev.bombsim.audio.AudioManager;
import com.plovdev.bombsim.audio.AudioPlayerUtils;
import com.plovdev.bombsim.states.firework.Firework;
import com.plovdev.bombsim.utils.Globals;
import org.jspecify.annotations.NonNull;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Queue;

public class ExplosioinAppState extends BaseAppState {
    private static final int MAXIMUM_FIREWORKS = 5;
    private static final ColorRGBA[] PALLETE = {ColorRGBA.Red, ColorRGBA.Green, ColorRGBA.Blue, ColorRGBA.Yellow, ColorRGBA.Cyan, ColorRGBA.Magenta, ColorRGBA.Orange};

    private final Queue<Firework> activeFireworks;
    private AudioNode newYearBackground;

    private Application application;
    private AudioManager audioManager;
    private Node rootNode;
    private Material sparkMat;

    public ExplosioinAppState() {
        activeFireworks = new ArrayDeque<>();
        reset();
    }

    @Override
    protected void initialize(@NonNull Application app) {
        this.application = app;
        this.rootNode = ((SimpleApplication) app).getRootNode();
        this.audioManager = app.getStateManager().getState(AudioManager.class);

        AssetManager assetManager = app.getAssetManager();
        sparkMat = new Material(assetManager, "Common/MatDefs/Misc/Particle.j3md");
        sparkMat.setTexture("Texture", assetManager.loadTexture("assets/Effects/spark.jpg"));
        sparkMat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Additive);

        newYearBackground = AudioPlayerUtils.loadSound(assetManager, null, null, "assets/Sounds/Happy New Year.wav", AudioData.DataType.Buffer, false, 0.2f);
        rootNode.attachChild(newYearBackground);
    }

    @Override
    protected void cleanup(Application application) {
        reset();
        if (newYearBackground != null) {
            newYearBackground.stop();
            rootNode.detachChild(newYearBackground);
        }
    }

    @Override
    protected void onEnable() {
        // audioManager.playExplode(rootNode);
        if (newYearBackground != null) {
            AudioNode background = audioManager.getBackgroundSound();
            background.pause();
            newYearBackground.play();
        }
    }

    @Override
    protected void onDisable() {
        if (newYearBackground != null) {
            newYearBackground.pause();
            AudioNode background = audioManager.getBackgroundSound();
            background.play();
        }
        for (Firework firework : activeFireworks) {
            firework.detach();
        }
        activeFireworks.clear();
    }

    @Override
    public void update(float tpf) {
        if (!isEnabled()) return;

        if (activeFireworks.size() < MAXIMUM_FIREWORKS) {
            while (activeFireworks.size() < MAXIMUM_FIREWORKS) {
                activeFireworks.offer(new Firework(sparkMat, audioManager, rootNode));
            }
        }

        Iterator<Firework> fireworkIterator = activeFireworks.iterator();
        while (fireworkIterator.hasNext()) {
            Firework firework = fireworkIterator.next();

            if (firework.isReadyToExplode()) {
                explodeFirework(firework);
                firework.detach();
                fireworkIterator.remove();
                continue;
            }

            if (firework.isActive()) {
                firework.moveUp(tpf);
            } else {
                firework.detach();
                fireworkIterator.remove();
            }
        }
    }

    public void reset() {
        setEnabled(false);
    }

    private void explodeFirework(@NonNull Firework firework) {
        ParticleEmitter explode = createExplosionEmitter("EXPLODE-" + firework.name(), firework.getCurrentPosition());
        AudioNode explosion = audioManager.createFireworkExplosion(explode);
        Globals.schedule(() -> application.enqueue(() -> {
            explode.killAllParticles();
            rootNode.detachChild(explode);
            explosion.stop();
            rootNode.detachChild(explosion);
        }), explode.getHighLife());
    }

    private @NonNull ParticleEmitter createExplosionEmitter(String name, Vector3f position) {
        ParticleEmitter emitter = new ParticleEmitter(name, ParticleMesh.Type.Triangle, 300);
        emitter.setLocalTranslation(position);
        emitter.setMaterial(sparkMat);
        emitter.setParticlesPerSec(0f);

        emitter.setShape(new EmitterSphereShape(Vector3f.ZERO, 0.15f));
        emitter.getParticleInfluencer().setInitialVelocity(new Vector3f(0f, 7f, 0f));
        emitter.getParticleInfluencer().setVelocityVariation(1.0f);
        emitter.setGravity(0f, 5.5f, 0f);

        ColorRGBA baseColor = PALLETE[FastMath.nextRandomInt(0, PALLETE.length - 1)];
        emitter.setStartColor(baseColor);
        emitter.setEndColor(new ColorRGBA(baseColor.r, baseColor.g, baseColor.b, 0f));

        emitter.setStartSize(0.25f);
        emitter.setEndSize(0.05f);
        emitter.setLowLife(1.0f);
        emitter.setHighLife(1.6f);
        emitter.setFacingVelocity(true);

        rootNode.attachChild(emitter);
        emitter.emitAllParticles();
        return emitter;
    }
}