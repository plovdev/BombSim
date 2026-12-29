package com.plovdev.bombsim.controls.gui;

import de.lessvoid.nifty.elements.Element;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class SettingsScreenControl extends BaseScreenController {
    private Element contentArea;
    private final Map<String, Element> tabs = new HashMap<>();
    private Element currentTab;

    public void back() {
        nifty.gotoScreen(getLastScreen());
    }

    @Override
    protected void init() {
        contentArea = screen.findElementById("content_area");
        if (contentArea == null) return;
        for (Element element : contentArea.getChildren()) {
            String id = Objects.requireNonNull(element.getId()).replace("tab_", "");
            tabs.put(id, element);
        }
    }

    public void switchTab(String name) {
        Element toOpen = tabs.get(name);
        if (toOpen == null || toOpen == currentTab) {
            return;
        }

        if (currentTab != null) {
            currentTab.setVisible(false);
        }

        toOpen.setVisible(true);
        currentTab = toOpen;
    }

    @Override
    public void onStartScreen() {
        switchTab("main");
    }
}