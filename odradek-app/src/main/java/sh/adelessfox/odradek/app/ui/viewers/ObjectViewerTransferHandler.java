package sh.adelessfox.odradek.app.ui.viewers;

import sh.adelessfox.odradek.ui.components.StyledText;
import sh.adelessfox.odradek.ui.components.tree.StructuredTree;

import javax.swing.*;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.util.Optional;

final class ObjectViewerTransferHandler extends TransferHandler {
    @Override
    protected Transferable createTransferable(JComponent c) {
        var tree = (StructuredTree<?>) c;
        if (tree.getSelectionPathComponent() instanceof ObjectStructure node) {
            return getElementTransferable(node).orElse(null);
        }
        return super.createTransferable(c);
    }

    @Override
    public int getSourceActions(JComponent c) {
        return COPY;
    }

    private static Optional<Transferable> getElementTransferable(ObjectStructure s) {
        return ObjectViewerLabelProvider.valueTextBuilder(s, false)
            .map(b -> b.apply(StyledText.builder()))
            .flatMap(StyledText.Builder::build)
            .map(StyledText::toString)
            .map(StringSelection::new);
    }
}
