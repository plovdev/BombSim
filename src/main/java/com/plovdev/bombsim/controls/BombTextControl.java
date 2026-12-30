package com.plovdev.bombsim.controls;

import com.jme3.asset.AssetManager;
import com.jme3.font.BitmapFont;
import com.jme3.font.BitmapText;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.ViewPort;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.control.AbstractControl;
import com.jme3.texture.Texture;
import org.jspecify.annotations.NonNull;

public class BombTextControl extends AbstractControl {
    private final BitmapText text;
    private Spatial display;
    private final Node displayNode = new Node("DisplayNode");
    private final StringBuilder characters = new StringBuilder();

    private Node model;
    private boolean isLocked = false;

    private int visibleChars = 9;
    private int start = 0;
    private int end = 0;

    public BombTextControl(@NonNull AssetManager assetManager) {
        BitmapFont font = assetManager.loadFont("assets/Interface/Fonts/DS_Digi.fnt");
        for (int i = 0; i < font.getPageSize(); i++) {
            Material pageMat = font.getPage(i);
            pageMat.getAdditionalRenderState().setPolyOffset(-1f, -1f);
            pageMat.setFloat("AlphaDiscardThreshold", 0.5f);// И здесь же настройка фильтрации текстуры от мерцания под углом:
            Texture tex = pageMat.getTextureParam("ColorMap").getTextureValue();
            tex.setMinFilter(Texture.MinFilter.Trilinear);
            tex.setMagFilter(Texture.MagFilter.Bilinear);
            tex.setAnisotropicFilter(8);
        }
        font.setRightToLeft(false);
        text = new BitmapText(font);
        text.setSize(0.366f);
        text.setQueueBucket(RenderQueue.Bucket.Transparent);
        text.setColor(ColorRGBA.Black);
    }

    @Override
    public void setSpatial(Spatial spatial) {
        super.setSpatial(spatial);
        if (spatial == null) {
            model.detachChild(displayNode);
            return;
        }
        if (spatial instanceof Node bM) {
            model = bM;
            display = model.getChild("Display");
            model.attachChild(displayNode);

            displayNode.attachChild(text);
            displayNode.setLocalTranslation(calculateTextPosition());
            end = Math.min(visibleChars, characters.length());
        }
    }

    private @NonNull Vector3f calculateTextPosition() {
        Vector3f textPos = display.getLocalTranslation();
        float x = textPos.x - 1f;
        float y = textPos.y + 1.025f;
        float z = textPos.z + 0.73f;
        return new Vector3f(x, y, z);
    }

    public void setVisibleChars(int visibleChars) {
        this.visibleChars = Math.max(1, visibleChars);
        updateBombText();
    }

    public void addText(@NonNull String text) {
        if (isLocked) return;
        characters.append(text);
        if (characters.length() <= visibleChars) {
            start = 0;
            end = characters.length();
        } else {
            if (end == characters.length() - text.length()) {
                start = Math.max(0, characters.length() - visibleChars);
                end = characters.length();
            }
        }
        updateBombText();
    }

    public String getChars() {
        return characters.toString();
    }

    public void clear() {
        if (isLocked) return;
        characters.setLength(0);
        start = 0;
        end = 0;
        updateBombText();
    }

    private void updateBombText() {
        if (isLocked) return;
        if (characters.isEmpty()) {
            text.setText("");
            return;
        }

        start = Math.max(0, Math.min(start, characters.length() - 1));
        end = Math.min(start + visibleChars, characters.length());

        String visibleText = characters.substring(start, end);
        text.setText(visibleText);
    }

    public boolean isLocked() {
        return isLocked;
    }

    public void setLocked(boolean locked) {
        isLocked = locked;
    }

    @Override
    protected void controlUpdate(float v) {
    }

    @Override
    protected void controlRender(RenderManager renderManager, ViewPort viewPort) {
    }
}