package sh.adelessfox.odradek.ui.tools;

import javax.swing.*;
import java.awt.*;
import java.util.Optional;

public interface ToolManager {
    /**
     * Returns the main container for tool panels.
     *
     * @return main component
     */
    JComponent getComponent();

    /**
     * Sets the central component.
     *
     * @param component central component
     */
    void setCenter(JComponent component);

    /**
     * Registers a new tool panel using the given provider.
     *
     * @param provider provider of the tool panel
     */
    void addPanel(ToolPanel.Provider provider);

    /**
     * Opens the tool panel with the given ID.
     *
     * @param id    ID of the tool panel
     * @param focus whether to focus the panel component after opening
     */
    void openPanel(String id, boolean focus);

    /**
     * Closes the tool panel with the given ID.
     *
     * @param id ID of the tool panel
     */
    void closePanel(String id);

    /**
     * Moves the tool panel with the given ID to a new anchor position.
     *
     * @param id        ID of the tool panel
     * @param placement new placement of the tool panel
     * @param index     index of the panel in the new anchor position
     */
    void movePanel(String id, ToolPanel.Placement placement, int index);

    /**
     * Returns the ID of the open tool panel containing the component, if any.
     *
     * @param component component to search for
     * @return ID of the tool panel containing the component, or {@link Optional#empty() empty} if not found
     */
    Optional<String> findPanelId(Component component);

    /**
     * Focuses the given tool panel if it is registered and open.
     *
     * @param id ID of the tool panel to focus
     */
    void focusPanel(String id);

    /**
     * Returns a snapshot of the current state of all tool panels,
     * including their visibility, placement, and order.
     *
     * @return current state of the tool panels
     */
    ToolState getState();

    /**
     * Restores the state of all tool panels from the given snapshot.
     *
     * @param state snapshot of the tool panels' state to restore
     */
    void setState(ToolState state);

    /**
     * Sets the weight of the splitter for the given anchor position.
     *
     * @param weight weight of the splitter (0.0 to 1.0)
     */
    void setWeight(ToolPanel.Placement.Anchor anchor, double weight);

    /**
     * Sets whether the names of the tool panels should be visible.
     *
     * @param visible true to show tool names, false to hide them
     */
    void setToolNamesVisible(boolean visible);
}
