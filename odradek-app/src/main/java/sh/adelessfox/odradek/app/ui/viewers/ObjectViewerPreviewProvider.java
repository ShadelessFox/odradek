package sh.adelessfox.odradek.app.ui.viewers;

import sh.adelessfox.odradek.app.ui.component.PreviewManager;
import sh.adelessfox.odradek.app.ui.settings.ApplicationSettings;
import sh.adelessfox.odradek.game.ObjectHolder;
import sh.adelessfox.odradek.rtti.TypeInfo;
import sh.adelessfox.odradek.rtti.data.TypedObject;
import sh.adelessfox.odradek.settings.Settings;

import javax.swing.*;
import java.util.Optional;

record ObjectViewerPreviewProvider(Settings settings) implements PreviewManager.ObjectProvider {
    @Override
    public Optional<TypeInfo> getType(JTree tree, Object value) {
        if (!settings.get(ApplicationSettings.SHOW_OBJECT_PREVIEW).value()) {
            return Optional.empty();
        }
        return getTypedObject(value).map(TypedObject::getType);
    }

    @Override
    public Optional<TypedObject> getObject(JTree tree, Object value) {
        return getTypedObject(value);
    }

    private static Optional<TypedObject> getTypedObject(Object value) {
        if (value instanceof ObjectStructure node) {
            Object object = node.value();
            if (object instanceof ObjectHolder<?> holder) {
                // Should this be done here?
                object = holder.get();
            }
            if (object instanceof TypedObject typed) {
                return Optional.of(typed);
            }
        }
        return Optional.empty();
    }
}
