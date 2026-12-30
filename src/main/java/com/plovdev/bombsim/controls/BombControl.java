package com.plovdev.bombsim.controls;

import com.jme3.anim.AnimComposer;
import com.jme3.app.Application;
import com.jme3.app.state.AppStateManager;
import com.jme3.asset.AssetManager;
import com.jme3.audio.AudioNode;
import com.jme3.collision.CollisionResults;
import com.jme3.input.InputManager;
import com.jme3.input.MouseInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.AnalogListener;
import com.jme3.input.controls.MouseAxisTrigger;
import com.jme3.input.controls.MouseButtonTrigger;
import com.jme3.math.Quaternion;
import com.jme3.math.Ray;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.ViewPort;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.control.AbstractControl;
import com.plovdev.bombsim.audio.AudioManager;
import com.plovdev.bombsim.events.GlobalEventManager;
import com.plovdev.bombsim.events.SensitivityChangeEvent;
import com.plovdev.bombsim.states.BombPlantedAppState;
import com.plovdev.bombsim.utils.Globals;
import com.plovdev.bombsim.utils.PreferencesStorage;
import org.jspecify.annotations.NonNull;
import org.plovdev.eda.reflect.Subscribe;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.plovdev.bombsim.BombSim3D.CAN_CONTROL;

public class BombControl extends AbstractControl {
    private static final Logger log = LoggerFactory.getLogger(BombControl.class);

    private Node bombModel;
    private BombTimerControl bombTimerControl;
    private float distance = 10f;
    private float rotationX = 0;
    private float rotationY = 0;
    private float lastX, lastY;
    private boolean rotating = false;
    private boolean buttonPressed = false;
    private String bombText;
    private Quaternion bombRotation;

    private final InputManager inputManager;
    private final AudioManager audioManager;

    private final BombTextControl textControl;
    private final Camera cam;
    private final BombPlantedAppState plantedAppState;

    private float rotateSensitivity = PreferencesStorage.getFloat(PreferencesStorage.ROTATE_SENSITIVITY, 0.005f);
    private float zoomSensitivity = PreferencesStorage.getFloat(PreferencesStorage.ZOOM_SENSITIVITY, 0.25f);

    private final ActionListener actionListener;
    private final AnalogListener analogListener;

    private final CollisionResults results = new CollisionResults();
    private final Ray clickRay = new Ray();
    private final Vector3f clickPosition = new Vector3f();
    private final Vector3f clickDirection = new Vector3f();

    private final Application application;

    public BombControl(@NonNull Application application) {
        this.application = application;
        AssetManager assetManager = application.getAssetManager();
        this.inputManager = application.getInputManager();
        AppStateManager stateManager = application.getStateManager();
        this.cam = application.getCamera();

        this.textControl = new BombTextControl(assetManager);
        this.plantedAppState = stateManager.getState(BombPlantedAppState.class);
        this.audioManager = stateManager.getState(AudioManager.class);

        actionListener = (s, isPressed, v) -> {
            if (!isEnabled() || !CAN_CONTROL.get()) return;
            if (s.equals("BombInteract")) {
                rotating = isPressed;
                buttonPressed = isPressed;
                if (isPressed) {
                    Vector2f cursor = inputManager.getCursorPosition();
                    lastX = cursor.x;
                    lastY = cursor.y;
                }
            }
        };
        analogListener = (s, b, v) -> {
            if (!isEnabled() || !CAN_CONTROL.get()) return;
            if (s.equals("ZoomIn")) {
                updateDistance(distance - zoomSensitivity);
                updateCamera();
            } else if (s.equals("ZoomOut")) {
                updateDistance(distance + zoomSensitivity);
                updateCamera();
            }
        };

        inputManager.addMapping("BombInteract", new MouseButtonTrigger(MouseInput.BUTTON_LEFT));
        inputManager.addMapping("ZoomIn", new MouseAxisTrigger(MouseInput.AXIS_WHEEL, false));
        inputManager.addMapping("ZoomOut", new MouseAxisTrigger(MouseInput.AXIS_WHEEL, true));

        inputManager.addListener(actionListener, "BombInteract");
        inputManager.addListener(analogListener, "ZoomIn", "ZoomOut");
    }

    private void updateDistance(float newDistance) {
        distance = Math.max(2, Math.min(newDistance, 20));
    }

    public void resetCameraDistanceAndRotation(float newDistance) {
        if (newDistance > 2) {
            distance = newDistance;
        }
        rotationX = 0;
        rotationY = 0;

        rotating = false;
        bombRotation.set(new Quaternion().fromAngles(0, 0, 0));
        bombModel.setLocalRotation(bombRotation);
        updateCamera();
    }

    @Override
    public void setSpatial(Spatial spatial) {
        super.setSpatial(spatial);
        if (spatial == null) {
            inputManager.removeListener(actionListener);
            inputManager.removeListener(analogListener);
            return;
        }
        if (spatial instanceof Node bM) {
            bombModel = bM;
            bombModel.addControl(textControl);
            bombTimerControl = bombModel.getControl(BombTimerControl.class);
            bombText = "";
            bombRotation = new Quaternion().fromAngles(0, 0, 0);
            bombRotation.set(Quaternion.IDENTITY);
            rotationX = 0;
            rotationY = 0;
            updateCamera();
        }
    }

    private void updateCamera() {
        if (bombModel == null) return;

        Vector3f bombPos = bombModel.getLocalTranslation();
        Vector3f camPos = new Vector3f(0, 0, distance);
        cam.setLocation(camPos);
        cam.lookAt(bombPos, Vector3f.UNIT_Y);
    }

    @Subscribe(channel = GlobalEventManager.SENSITIVITY_CHANGE_EVENT)
    private void updateSensitivity(@NonNull SensitivityChangeEvent event) {
        float newValue = event.getValue();
        switch (event.getSensType()) {
            case ROTATE -> this.rotateSensitivity = newValue;
            case ZOOM -> this.zoomSensitivity = newValue;
        }
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (bombTimerControl != null) {
            bombTimerControl.setEnabled(enabled);
        }

        if (enabled) {
            textControl.addText(bombText);
            bombModel.setLocalRotation(bombRotation);
            updateCamera();
        } else {
            bombText = textControl.getChars();
            boolean isLocked = textControl.isLocked();
            textControl.setLocked(false);
            textControl.clear();
            textControl.setLocked(isLocked);
            if (bombModel != null) {
                bombRotation.set(bombModel.getLocalRotation());
                bombModel.setLocalRotation(Quaternion.IDENTITY);
            }
        }
    }

    public void setVisibleChars(int chars) {
        textControl.setVisibleChars(chars);
    }

    public void updateAndLockText(String txt) {
        textControl.clear();
        textControl.addText(txt);
        textControl.setLocked(true);
    }

    public void reset() {
        CAN_CONTROL.set(true);
        distance = 10;
        rotationX = 0;
        rotationY = 0;

        textControl.setLocked(false);
        textControl.clear();
        textControl.setVisibleChars(9);

        rotating = false;
        bombRotation.set(new Quaternion().fromAngles(0, 0, 0));
        bombModel.setLocalRotation(bombRotation);

        updateCamera();
    }

    @Override
    protected void controlUpdate(float v) {
        if (!isEnabled() || !CAN_CONTROL.get() || bombModel == null || inputManager == null || cam == null) return;

        if (buttonPressed) {
            buttonPressed = false;
            try {
                results.clear();
                Vector2f click = inputManager.getCursorPosition();

                cam.getWorldCoordinates(click, 0f, clickPosition);
                cam.getWorldCoordinates(click, 1f, clickDirection);
                clickDirection.subtractLocal(clickPosition).normalizeLocal();

                clickRay.setOrigin(clickPosition);
                clickRay.setDirection(clickDirection);

                bombModel.getParent().collideWith(clickRay, results);
                if (results.size() > 0) {
                    Geometry clicked = results.getClosestCollision().getGeometry();

                    String name = clicked.getName();
                    if (name.startsWith("Button")) {
                        String cleanName = name.split("_")[0];
                        Spatial buttonNode = bombModel.getChild(cleanName + "Node");
                        if (buttonNode != null) {
                            handleClick(buttonNode);
                        }
                    }
                }
            } catch (Exception e) {
                log.error("Error handling click event: ", e);
            }
        }

        if (rotating) {
            Vector2f cursor = inputManager.getCursorPosition();
            float x = cursor.x;
            float y = cursor.y;

            float dx = x - lastX;
            float dy = y - lastY;

            rotationY += dx * rotateSensitivity;
            rotationX += dy * rotateSensitivity;

            bombRotation.fromAngles(-rotationX, rotationY, 0);
            bombModel.setLocalRotation(bombRotation);

            lastX = x;
            lastY = y;
        }
    }

    private void handleClick(@NonNull Spatial clicked) {
        String num = clicked.getUserData("Number");
        if (num == null) return;

        AnimComposer composer = clicked.getControl(AnimComposer.class);
        if (composer != null) {
            composer.setCurrentAction("Press" + num, AnimComposer.DEFAULT_LAYER, false);
        }

        String inputText = textControl.getChars();
        textControl.addText(num);
        audioManager.playButtonClick(clicked);

        if (num.equals("*") || num.equals("#")) {
            String password = PreferencesStorage.get("password", "7355608");
            textControl.clear();
            if (inputText.equals(password)) {
                switchState(num.equals("#"));
            } else {
                log.warn("Incorrect password entered: {}", inputText);
                bombWrong("BAD_PASS");
            }
        }
    }

    private void bombWrong(String label) {
        if (label != null) {
            textControl.addText(label);
            textControl.setLocked(true);
        }
        AudioNode wrong = audioManager.playBombWrong(bombModel);
        Globals.schedule(() -> application.enqueue(() -> {
            if (label != null) {
                textControl.setLocked(false);
                textControl.clear();
            }
            wrong.stop();
            bombModel.detachChild(wrong);
        }), wrong.getAudioData().getDuration());
    }

    private void switchState(boolean plant) {
        if (plant) {
            if (!plantedAppState.isActive()) {
                plantedAppState.plant();
                textControl.setVisibleChars(7);
            } else {
                log.warn("Bomb already has been planted");
                bombWrong(null);
            }
        } else {
            if (plantedAppState.isActive()) {
                plantedAppState.defuse();
                textControl.setVisibleChars(9);
            } else {
                log.warn("Bomb is not active");
                bombWrong("BAD_STATE");
            }
        }
    }

    @Override
    protected void controlRender(RenderManager rm, ViewPort vp) {
    }
}