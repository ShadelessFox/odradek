package sh.adelessfox.odradek.app.ui.component.main;

import sh.adelessfox.odradek.app.ui.component.common.View;
import sh.adelessfox.odradek.app.ui.settings.ApplicationSettings;
import sh.adelessfox.odradek.app.ui.tools.graph.GraphToolPanel;
import sh.adelessfox.odradek.event.EventBus;
import sh.adelessfox.odradek.settings.SettingsEvent;
import sh.adelessfox.odradek.ui.editors.EditorManager;
import sh.adelessfox.odradek.ui.tools.ToolManager;
import sh.adelessfox.odradek.ui.tools.ToolPanel;

import javax.swing.*;
import java.awt.*;
import java.util.Optional;

public class MainView implements View<JComponent> {
    private final JPanel root;

    public MainView(
        EditorManager editorManager,
        ToolManager toolManager,
        EventBus eventBus
    ) {
        configureTools(toolManager, editorManager.getComponent(), eventBus);

        root = new JPanel(new BorderLayout());
        root.setOpaque(false);
        root.add(toolManager.getComponent(), BorderLayout.CENTER);
        root.add(Box.createVerticalStrut(5), BorderLayout.SOUTH);
    }

    @Override
    public JComponent getRoot() {
        return root;
    }

    private static void configureTools(
        ToolManager toolManager,
        JComponent editorArea,
        EventBus eventBus
    ) {
        ToolPanel.providers().forEach(toolManager::addPanel);
        toolManager.setCenter(editorArea);

        // The initial state
        toolManager.openPanel(GraphToolPanel.ID, true);
        toolManager.setWeight(ToolPanel.Placement.Anchor.LEFT, 0.2);
        toolManager.setWeight(ToolPanel.Placement.Anchor.BOTTOM, 0.6);
        toolManager.setToolNamesVisible(true);

        eventBus.subscribe(MainEvent.ShowPanel.class, event -> toolManager.openPanel(event.id(), event.focus()));
        eventBus.subscribe(SettingsEvent.class, event -> {
            switch (event) {
                case SettingsEvent.AfterLoad(var settings) ->
                    settings.get(ApplicationSettings.TOOLS).value().ifPresent(toolManager::setState);
                case SettingsEvent.BeforeSave(var settings) ->
                    settings.get(ApplicationSettings.TOOLS).set(Optional.of(toolManager.getState()));
            }
        });
    }
}
