package com.plovdev.bombsim.controls;

import com.jme3.asset.AssetManager;
import com.jme3.font.BitmapFont;
import com.jme3.font.BitmapText;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.ViewPort;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.control.AbstractControl;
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
    private int tick = 1;

    public BombTextControl(@NonNull AssetManager assetManager) {
        BitmapFont font = assetManager.loadFont("assets/Interface/Fonts/DS_Digi.fnt");
        font.setRightToLeft(false);
        text = new BitmapText(font);
        text.setSize(0.366f);
        text.setQueueBucket(RenderQueue.Bucket.Transparent);
        text.setColor(ColorRGBA.Black);
    }

    @Override
    public void setSpatial(Spatial spatial) {
        model = (Node) spatial;
        display = model.getChild("Display");
        model.attachChild(displayNode);

        displayNode.attachChild(text);
        displayNode.setLocalTranslation(calculateTextPosition());

        end = Math.min(visibleChars, characters.length());
    }

    private @NonNull Vector3f calculateTextPosition() {
        Vector3f textPos = display.getLocalTranslation();
        float x = textPos.x - 1f;
        float y = textPos.y + 1.025f;
        float z = textPos.z + 0.73f;
        return new Vector3f(x, y, z);
    }

    public int getStart() {
        return start;
    }

    public void setStart(int start) {
        this.start = Math.max(0, Math.min(start, characters.length() - 1));
        this.end = Math.min(this.start + visibleChars, characters.length());
    }

    public int getEnd() {
        return end;
    }

    public void setEnd(int end) {
        this.end = Math.max(visibleChars, Math.min(end, characters.length()));
        this.start = Math.max(0, this.end - visibleChars);
    }

    public int getTick() {
        return tick;
    }

    public void setTick(int tick) {
        this.tick = Math.max(1, tick);
    }

    public int getVisibleChars() {
        return visibleChars;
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

    public void removeText(int s, int e) {
        if (isLocked) return;
        characters.delete(s, e);
        start = Math.max(0, Math.min(start, characters.length() - 1));
        end = Math.min(start + visibleChars, characters.length());
        updateBombText();
    }

    public void clear() {
        if (isLocked) return;
        characters.setLength(0);
        start = 0;
        end = 0;
        updateBombText();
    }

    private synchronized void updateBombText() {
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

    public void paginateText() {
        paginateText(start, end);
    }

    public synchronized void paginateText(int start, int end) {
        if (isLocked) return;
        if (characters.isEmpty()) {
            text.setText("");
            return;
        }

        this.start = Math.max(0, Math.min(start, characters.length() - 1));
        this.end = Math.min(this.start + visibleChars, characters.length());

        String chars = characters.substring(this.start, this.end);
        text.setText(chars);
    }

    public void next() {
        if (isLocked) return;
        if (characters.length() <= visibleChars) {
            start = 0;
            end = characters.length();
            updateBombText();
            return;
        }

        int newStart = Math.min(characters.length() - visibleChars, start + tick);
        int newEnd = Math.min(characters.length(), newStart + visibleChars);

        if (newStart >= characters.length() - visibleChars) {
            newStart = characters.length() - visibleChars;
            newEnd = characters.length();
        }

        start = newStart;
        end = newEnd;
        paginateText();
    }

    public void previos() {
        if (isLocked) return;
        if (characters.length() <= visibleChars) {
            start = 0;
            end = characters.length();
            updateBombText();
            return;
        }

        int newStart = Math.max(0, start - tick);
        int newEnd = Math.min(characters.length(), newStart + visibleChars);

        if (newStart == 0) {
            newEnd = visibleChars;
        }

        start = newStart;
        end = newEnd;
        paginateText();
    }

    public synchronized void reverse() {
        if (isLocked) return;
        characters.reverse();
        start = 0;
        end = Math.min(visibleChars, characters.length());
        updateBombText();
    }

    public synchronized void delete() {
        if (isLocked) return;
        if (characters.isEmpty()) return;

        if (characters.length() - 1 < end) {
            end = Math.max(0, end - 1);
            if (start > end) {
                start = Math.max(0, end - visibleChars + 1);
            }
        }

        characters.deleteCharAt(characters.length() - 1);
        updateBombText();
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