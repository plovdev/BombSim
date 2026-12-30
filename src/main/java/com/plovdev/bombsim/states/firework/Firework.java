package com.plovdev.bombsim.states.firework;

import com.jme3.audio.AudioNode;
import com.jme3.effect.ParticleEmitter;
import com.jme3.effect.ParticleMesh;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.plovdev.bombsim.audio.AudioManager;
import org.jspecify.annotations.NonNull;

import java.util.concurrent.atomic.AtomicInteger;

public class Firework {
    private static final AtomicInteger TOTAL_FIREWORKS = new AtomicInteger(0);
    private static final float MAX_Y = 13;

    private final Material sparkMat;
    private final ParticleEmitter trail;
    private final Node parentNode;

    private final float direction = FastMath.nextRandomFloat(-1f, 1f);
    private final Vector3f startPosition;
    private final float speed;
    private boolean isActive = true;
    private boolean isReadyToExplode = false;

    private final AudioNode trailAudio;

    public Firework(Material sm, @NonNull AudioManager audioManager, Node parent) {
        this.parentNode = parent;
        this.sparkMat = sm;
        this.startPosition = generateRandomStartPosition();
        this.speed = FastMath.nextRandomFloat(2, 5);
        this.trail = createTrailSparkEmitter("Firework-trail-" + TOTAL_FIREWORKS.incrementAndGet());
        this.trailAudio = audioManager.createTrailAudio(trail);
    }

    public String name() {
        return trail.getName();
    }

    private @NonNull ParticleEmitter createTrailSparkEmitter(String name) {
        ParticleEmitter emitter = new ParticleEmitter(name, ParticleMesh.Type.Triangle, 150);
        emitter.setLocalTranslation(startPosition);
        emitter.setMaterial(sparkMat);
        emitter.setParticlesPerSec(150f);

        emitter.setImagesX(1);
        emitter.setImagesY(1);
        emitter.setSelectRandomImage(true);
        emitter.setRandomAngle(true);
        emitter.setRotateSpeed(5f);

        emitter.getParticleInfluencer().setInitialVelocity(new Vector3f(0f, -2.5f, 0f));
        emitter.getParticleInfluencer().setVelocityVariation(0.15f);
        emitter.setStartColor(new ColorRGBA(1f, 0.95f, 0.6f, 1f));
        emitter.setEndColor(new ColorRGBA(1f, 0.25f, 0f, 0f));

        emitter.setStartSize(0.2f);
        emitter.setEndSize(0.3f);
        emitter.setLowLife(0.3f);
        emitter.setHighLife(0.5f);
        emitter.setFacingVelocity(true);

        parentNode.attachChild(emitter);
        return emitter;
    }

    public boolean isActive() {
        return isActive;
    }

    public void moveUp(float tpf) {
        Vector3f current = trail.getLocalTranslation();
        current.addLocal(tpf * direction, tpf * speed, 0);
        if (current.y - startPosition.y >= MAX_Y) {
            isReadyToExplode = true;
            trailAudio.stop();
            parentNode.detachChild(trailAudio);
        }
        trail.setLocalTranslation(current);
    }

    public boolean isReadyToExplode() {
        return isReadyToExplode;
    }

    public Vector3f getCurrentPosition() {
        return trail.getLocalTranslation();
    }

    public float getSpeed() {
        return speed;
    }

    public void detach() {
        trail.setEnabled(false);
        parentNode.detachChild(trail);
        isReadyToExplode = false;
        isActive = false;
    }

    private static @NonNull Vector3f generateRandomStartPosition() {
        float minX = -8, maxX = 8;
        float minY = -10, maxY = -7;
        float minZ = -2, maxZ = 2;

        float x = FastMath.nextRandomFloat() * (maxX - minX) + minX;
        float y = FastMath.nextRandomFloat() * (maxY - minY) + minY;
        float z = FastMath.nextRandomFloat() * (maxZ - minZ) + minZ;
        return new Vector3f(x, y, z);
    }
}