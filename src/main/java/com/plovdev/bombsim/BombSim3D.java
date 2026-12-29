package com.plovdev.bombsim;

import com.jme3.app.SimpleApplication;
import com.jme3.niftygui.NiftyJmeDisplay;
import com.jme3.post.FilterPostProcessor;
import com.jme3.post.filters.FadeFilter;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import com.plovdev.bombsim.audio.AudioManager;
import com.plovdev.bombsim.controls.BombControl;
import com.plovdev.bombsim.controls.BombTimerControl;
import com.plovdev.bombsim.controls.BombWiresControlState;
import com.plovdev.bombsim.events.BombModelChangeEvent;
import com.plovdev.bombsim.events.CloseSplashScreen;
import com.plovdev.bombsim.events.GlobalEventManager;
import com.plovdev.bombsim.states.*;
import com.plovdev.bombsim.utils.BombUtils;
import com.plovdev.bombsim.utils.PreferencesStorage;
import de.lessvoid.nifty.Nifty;
import org.jspecify.annotations.NonNull;
import org.plovdev.eda.reflect.Subscribe;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicBoolean;

public class BombSim3D extends SimpleApplication {
    private static final Logger log = LoggerFactory.getLogger(BombSim3D.class);

    public static final AtomicBoolean CAN_CONTROL = new AtomicBoolean(true);

    private final FadeFilter statesFade = new FadeFilter(1);
    private Nifty nifty;
    private NiftyJmeDisplay display;
    private Node bombModel;
    private FilterPostProcessor fpp;

    private MenuAppState menuAppState;
    private GameAppState gameAppState;
    private BombPlantedAppState plantedAppState;
    private BombWiresControlState wiresControlState;
    private ExplosioinAppState explosioinState;

    public BombSim3D(AppSettings settings) {
        setSettings(settings);
    }

    @Override
    public void simpleInitApp() {
        fpp = new FilterPostProcessor(assetManager);
        fpp.addFilter(statesFade);
        viewPort.addProcessor(fpp);
        reattachBomb(new BombModelChangeEvent(PreferencesStorage.get("current-model", "assets/Models/bomb-model_default.glb")));

        display = NiftyJmeDisplay.newNiftyJmeDisplay(assetManager, inputManager, audioRenderer, guiViewPort);
        nifty = display.getNifty();
        guiViewPort.addProcessor(display);
        BombSimInitializer.init(this, fpp, nifty);

        // Init states
        BombTimerControl bombTimerControl = new BombTimerControl(assetManager);
        bombTimerControl.setEnabled(false);
        bombModel.addControl(bombTimerControl);

        menuAppState = new MenuAppState(bombModel, nifty);
        gameAppState = new GameAppState(bombModel, nifty);
        plantedAppState = new BombPlantedAppState(bombModel, nifty);
        wiresControlState = new BombWiresControlState(bombModel);
        explosioinState = new ExplosioinAppState();

        stateManager.attach(menuAppState);
        stateManager.attach(gameAppState);
        stateManager.attach(plantedAppState);
        stateManager.attach(wiresControlState);
        stateManager.attach(explosioinState);

        GameScreensUpdaterState gameScreensUpdaterState = new GameScreensUpdaterState(nifty, statesFade);
        GlobalEventManager.registerListener(gameScreensUpdaterState);
        stateManager.attach(gameScreensUpdaterState);
        stateManager.attach(new AudioManager());

        // Post init
        GlobalEventManager.broadcastEvent(new CloseSplashScreen());
    }

    @Subscribe(channel = GlobalEventManager.BOMB_MODEL_CHANGE_EVENT)
    private void reattachBomb(@NonNull BombModelChangeEvent event) {
        String path = event.getNewModel();
        log.debug("Loading bomb model: {}", path);
        try {
            if (bombModel != null) {
                bombModel.removeControl(BombControl.class);
                bombModel.removeFromParent();
            }
            Spatial bombSpatial = assetManager.loadModel(path);
            bombModel = (Node) bombSpatial;
            if (bombModel != null) {
                rootNode.attachChild(bombModel);
                BombUtils.prepareModel(bombModel, assetManager);
            }
        } catch (Exception e) {
            log.error("Error to load bomb model: {}", path, e);
        }
    }

    @Override
    public void destroy() {
        log.info("Stopping engine. Saving settings and cleanup resources...");
        PreferencesStorage.savePreferences();
        super.destroy();
    }
}