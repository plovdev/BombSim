package com.plovdev.bombsim.states;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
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
import com.plovdev.bombsim.states.firework.Firework;
import org.jspecify.annotations.NonNull;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Queue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ExplosioinAppState extends BaseAppState {
    private static final int MAXIMUM_FIREWORKS = 5;
    private static final ColorRGBA[] PALLETE = {ColorRGBA.Red, ColorRGBA.Green, ColorRGBA.Blue, ColorRGBA.Yellow, ColorRGBA.Cyan, ColorRGBA.Magenta, ColorRGBA.Orange};
    private static final ScheduledExecutorService explodeDisablerExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "explode-disabler");
        thread.setDaemon(true);
        return thread;
    });

    private final Queue<Firework> activeFireworks;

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
    }

    @Override
    protected void cleanup(Application application) {
        reset();
    }

    @Override
    protected void onEnable() {
        // audioManager.playExplode(rootNode);
    }

    @Override
    protected void onDisable() {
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
        explodeDisablerExecutor.schedule(() -> application.enqueue(() -> {
            explode.killAllParticles();
            rootNode.detachChild(explode);
            explosion.stop();
            rootNode.detachChild(explosion);
        }), (int) Math.ceil(explode.getHighLife()), TimeUnit.SECONDS);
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