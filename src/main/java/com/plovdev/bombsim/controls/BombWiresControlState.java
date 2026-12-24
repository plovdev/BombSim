package com.plovdev.bombsim.controls;

import com.jme3.anim.Joint;
import com.jme3.anim.SkinningControl;
import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.bullet.BulletAppState;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.animation.BoneLink;
import com.jme3.bullet.animation.DynamicAnimControl;
import com.jme3.bullet.animation.RangeOfMotion;
import com.jme3.bullet.joints.Point2PointJoint;
import com.jme3.bullet.objects.PhysicsRigidBody;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.plovdev.bombsim.utils.BombUtils;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class BombWiresControlState extends BaseAppState {
    private static final Logger log = LoggerFactory.getLogger(BombWiresControlState.class);
    private static final Vector3f WIRES_GRAVITY = new Vector3f(0, -5f, 0);
    private static final RangeOfMotion WIRES_MOTION_RANGE = new RangeOfMotion(0.2f, -0.2f, 0.2f, -0.2f, 0.2f, -0.2f);

    private SimpleApplication application;
    private final Node bombNode;

    private final AtomicBoolean physicsInitialized = new AtomicBoolean(false);
    private final AtomicBoolean ragdollActivated = new AtomicBoolean(false);
    private final Map<String, List<String>> wireBoneNamesMap = new ConcurrentHashMap<>();

    public BombWiresControlState(Node bombNode) {
        this.bombNode = bombNode;
    }

    private BulletAppState bulletState;
    private DynamicAnimControl animControl;
    private PhysicsSpace physicsSpace;
    private final List<Point2PointJoint> bottomAnchors = new ArrayList<>();

    @Override
    protected void initialize(@NonNull Application application) {
        this.application = (SimpleApplication) application;

        this.bulletState = application.getStateManager().getState(BulletAppState.class);
        if (bulletState == null) {
            this.bulletState = new BulletAppState();
            application.getStateManager().attach(bulletState);
        }
        this.physicsSpace = bulletState.getPhysicsSpace();
        physicsSpace.setSolverNumIterations(20);

        log.info("Bomb wires control state initialize");
    }

    @Override
    protected void cleanup(Application application) {
        wireBoneNamesMap.clear();
        physicsInitialized.set(false);
        ragdollActivated.set(false);

        if (bulletState != null && physicsSpace != null) {
            for (Point2PointJoint bottomAnchor : bottomAnchors) {
                physicsSpace.remove(bottomAnchor);
            }
            bottomAnchors.clear();

            if (animControl != null) {
                if (animControl.getSpatial() != null) {
                    animControl.getSpatial().removeControl(animControl);
                }
                animControl = null;
            }
        }
    }

    private void setupWirePhysics() {
        SkinningControl skinningControl = BombUtils.findValidSkinningControl(application.getRootNode());
        if (skinningControl == null) {
            log.warn("SkinningControl not found");
            return;
        }
        Spatial riggedNode = skinningControl.getSpatial();
        this.animControl = new DynamicAnimControl();
        wireBoneNamesMap.clear();

        for (Joint joint : skinningControl.getArmature().getJointList()) {
            String jointName = joint.getName();
            if (jointName.startsWith("Wire") && (!jointName.endsWith("_1") && !jointName.endsWith("_2"))) {
                String key = jointName.substring(0, jointName.indexOf('_'));
                wireBoneNamesMap.computeIfAbsent(key, k -> new ArrayList<>()).add(jointName);
                animControl.link(jointName, 0.5f, WIRES_MOTION_RANGE);
            }
        }

        animControl.setIgnoredHops(5);
        animControl.setDamping(0.9f);
        animControl.setGravity(new Vector3f(0f, -5f, 0f));

        riggedNode.addControl(animControl);
        physicsSpace.add(animControl);
        log.debug("Wires control has been initialized");
    }

    @Override
    public void update(float tpf) {
        super.update(tpf);
        if (!isEnabled() || (bulletState == null || physicsSpace == null)) {
            return;
        }

        if (physicsInitialized.compareAndSet(false, true)) {
            setupWirePhysics();
        }

        if (physicsInitialized.get() && animControl != null && animControl.isReady()) {
            if (ragdollActivated.compareAndSet(false, true)) {
                if (!wireBoneNamesMap.isEmpty()) {
                    animControl.getTorsoLink().getRigidBody().setContactResponse(false);
                    for (String name : wireBoneNamesMap.keySet()) {
                        List<String> bonesNames = wireBoneNamesMap.get(name);
                        for (String jointName : wireBoneNamesMap.get(name)) {
                            BoneLink link = animControl.findBoneLink(jointName);
                            if (link != null) {
                                link.getRigidBody().setContactResponse(false);
                                link.setDynamic(WIRES_GRAVITY);
                                link.getRigidBody().setDamping(0.95f, 0.98f);
                            }
                        }
                    }
                    log.info("Wires control has been started");
                }
                setupBottomAnchor();
            }
        }
    }

    private void setupBottomAnchor() {
        PhysicsRigidBody baseBody = animControl.getTorsoLink().getRigidBody();

        for (String name : wireBoneNamesMap.keySet()) {
            List<String> bones = wireBoneNamesMap.get(name);
            setupBottomBone(baseBody, bones.getLast());
        }
    }

    private void setupBottomBone(PhysicsRigidBody baseBody, String lastBoneName) {
        BoneLink lastLink = animControl.findBoneLink(lastBoneName);
        if (lastLink != null) {
            PhysicsRigidBody bottomWireBody = lastLink.getRigidBody();
            Vector3f worldPivot = bottomWireBody.getPhysicsLocation(null);
            Vector3f pivotInBase = new Vector3f();
            baseBody.getPhysicsRotation(null).inverse().mult(worldPivot.subtract(baseBody.getPhysicsLocation(null)), pivotInBase);
            Point2PointJoint bottomAnchor = new Point2PointJoint(baseBody, bottomWireBody, pivotInBase, Vector3f.ZERO);
            bulletState.getPhysicsSpace().add(bottomAnchor);
            bottomAnchors.add(bottomAnchor);
        }
    }

    @Override
    protected void onEnable() {
        /* NO OP */
    }

    @Override
    protected void onDisable() {
        /* NO OP */
    }
}