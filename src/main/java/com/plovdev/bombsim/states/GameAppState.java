package com.plovdev.bombsim.states;

import com.jme3.anim.Joint;
import com.jme3.anim.SkinningControl;
import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.bullet.BulletAppState;
import com.jme3.bullet.animation.DynamicAnimControl;
import com.jme3.bullet.animation.RangeOfMotion;
import com.jme3.bullet.joints.Point2PointJoint;
import com.jme3.bullet.objects.PhysicsRigidBody;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.plovdev.bombsim.controls.BombControl;
import de.lessvoid.nifty.Nifty;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

public class GameAppState extends BaseAppState {
    private static final Logger log = LoggerFactory.getLogger(GameAppState.class);

    private SimpleApplication application;
    private BombControl bombControl;
    private final Node bombNode;
    private final Nifty nifty;

    private BulletAppState state;
    private DynamicAnimControl dac;
    private Point2PointJoint bottomAnchor;

    public GameAppState(Node bombNode, Nifty nifty) {
        this.bombNode = bombNode;
        this.nifty = nifty;
    }

    @Override
    protected void initialize(@NonNull Application app) {
        this.application = (SimpleApplication) app;

        this.bombControl = new BombControl(application);
        bombControl.setEnabled(false);
        bombNode.addControl(bombControl);

        this.state = app.getStateManager().getState(BulletAppState.class);
        if (this.state == null) {
            this.state = new BulletAppState();
            app.getStateManager().attach(this.state);
        }
    }

    private boolean physicsInitialized = false;
    private boolean ragdollActivated = false;
    private final List<String> wireBoneNames = new ArrayList<>();

    private void setupWirePhysics() {
        SkinningControl skinControl = findValidSkinningControl(application.getRootNode());
        if (skinControl == null) {
            log.warn("SkinningControl not found");
            return;
        }

        Spatial riggedNode = skinControl.getSpatial();
        this.dac = new DynamicAnimControl();
        RangeOfMotion rom = new RangeOfMotion(0.12f, -0.12f, 0.12f, -0.12f, 0.12f, -0.12f);

        wireBoneNames.clear();
        for (Joint joint : skinControl.getArmature().getJointList()) {
            String name = joint.getName();
            if (name.startsWith("Wire_") && !name.equals("Wire_1")) {
                wireBoneNames.add(name);
                dac.link(name, 0.15f, rom);
            }
        }

        dac.setIgnoredHops(2);
        dac.setDamping(0.85f);
        dac.setGravity(new Vector3f(0f, -3f, 0f));

        riggedNode.addControl(dac);
        state.getPhysicsSpace().add(dac);
    }

    @Override
    public void update(float tpf) {
        super.update(tpf);

        if (!physicsInitialized && isEnabled() && state != null && state.getPhysicsSpace() != null) {
            physicsInitialized = true;
            setupWirePhysics();
            return;
        }

        if (physicsInitialized && !ragdollActivated && dac != null && dac.isReady()) {
            ragdollActivated = true;
            Vector3f gravity = new Vector3f(0, -9.81f, 0);

            for (String boneName : wireBoneNames) {
                var link = dac.findBoneLink(boneName);
                if (link != null) {
                    link.setDynamic(gravity);
                    link.getRigidBody().setDamping(0.3f, 0.3f);
                }
            }

            if (!wireBoneNames.isEmpty()) {
                String lastBoneName = wireBoneNames.getLast();
                PhysicsRigidBody baseBody = dac.getTorsoLink().getRigidBody();
                var lastLink = dac.findBoneLink(lastBoneName);
                if (lastLink != null) {
                    PhysicsRigidBody bottomWireBody = lastLink.getRigidBody();
                    Vector3f pivotInBase = bottomWireBody.getPhysicsLocation().subtract(baseBody.getPhysicsLocation());
                    this.bottomAnchor = new Point2PointJoint(
                            baseBody,
                            bottomWireBody,
                            pivotInBase,
                            Vector3f.ZERO
                    );
                    state.getPhysicsSpace().add(bottomAnchor);
                    log.info("Физика провода запущена!");
                }
            }
        }
    }

    private @Nullable SkinningControl findValidSkinningControl(@NonNull Spatial spatial) {
        SkinningControl sc = spatial.getControl(SkinningControl.class);
        if (sc != null && sc.getArmature() != null && sc.getArmature().getJointCount() > 0) {
            return sc;
        }
        if (spatial instanceof Node node) {
            for (Spatial child : node.getChildren()) {
                SkinningControl found = findValidSkinningControl(child);
                if (found != null) return found;
            }
        }
        return null;
    }

    @Override
    protected void cleanup(Application application) {
        if (state != null && state.getPhysicsSpace() != null) {
            if (bottomAnchor != null) {
                state.getPhysicsSpace().remove(bottomAnchor);
                bottomAnchor = null;
            }
            if (dac != null) {
                state.getPhysicsSpace().remove(dac);
                dac.getSpatial().removeControl(dac);
                dac = null;
            }
        }
        if (bombControl != null && bombNode != null) {
            bombNode.removeControl(bombControl);
            bombControl = null;
        }
    }

    public void reset() {
        application.enqueue(bombControl::reset);
    }

    @Override
    protected void onEnable() {
        if (bombControl != null && bombNode != null) {
            application.enqueue(() -> {
                nifty.gotoScreen("main");
                bombControl.setEnabled(true);
                log.info("BombControl enabled to the bomb");
            });
        }
    }

    @Override
    protected void onDisable() {
        if (bombControl != null && bombNode != null) {
            application.enqueue(() -> {
                bombControl.setEnabled(false);
                log.info("BombControl disabled from the bomb");
            });
        }
    }
}