package sh.adelessfox.odradek.app.ui.viewers;

import sh.adelessfox.odradek.NotImplementedException;
import sh.adelessfox.odradek.app.ui.settings.ApplicationSettings;
import sh.adelessfox.odradek.game.Game;
import sh.adelessfox.odradek.rtti.*;
import sh.adelessfox.odradek.rtti.data.Value;
import sh.adelessfox.odradek.settings.Settings;
import sh.adelessfox.odradek.ui.Renderer;
import sh.adelessfox.odradek.ui.components.StyledFragment;
import sh.adelessfox.odradek.ui.components.StyledText;
import sh.adelessfox.odradek.ui.components.tree.StyledTreeLabelProvider;
import sh.adelessfox.odradek.ui.util.Fugue;

import javax.swing.*;
import java.awt.*;
import java.util.Optional;
import java.util.function.Function;

record ObjectViewerLabelProvider(Settings settings) implements StyledTreeLabelProvider<ObjectStructure> {
    @Override
    public Optional<StyledText> getStyledText(ObjectStructure element) {
        var builder = StyledText.builder();
        keyTextBuilder(element).ifPresent(b -> b.apply(builder));
        builder.add("{" + element.type() + "} ", StyledFragment.GRAYED);
        valueTextBuilder(element, true).ifPresent(b -> b.apply(builder));
        return builder.build();
    }

    @Override
    public Optional<Icon> getIcon(ObjectStructure element) {
        return Optional.of(Fugue.getIcon("document"));
    }

    @Override
    public Optional<String> getToolTip(ObjectStructure element) {
        if (!(element instanceof ObjectStructure node)) {
            return Optional.empty();
        }
        if (settings.get(ApplicationSettings.SHOW_OBJECT_TYPE_INFORMATION).value()) {
            return Optional.of(getElementToolTip(node));
        }
        return Optional.empty();
    }

    private static Optional<Function<StyledText.Builder, StyledText.Builder>> keyTextBuilder(ObjectStructure s) {
        Function<StyledText.Builder, StyledText.Builder> function = switch (s) {
            // [Attr] =
            case ObjectStructure.Attr(_, _, var attr, _, _) -> b -> b
                .add(attr.name(), StyledFragment.NAME).add(" = ");

            // [Index] =
            case ObjectStructure.Index(_, _, _, int index) -> b -> b
                .add("[" + index + "]", StyledFragment.NAME)
                .add(" = ");

            default -> null;
        };
        return Optional.ofNullable(function);
    }

    static Optional<Function<StyledText.Builder, StyledText.Builder>> valueTextBuilder(
        ObjectStructure node,
        boolean allowStyledText
    ) {
        if (node.value() == null) {
            return Optional.of(b -> b.add("null"));
        }

        var type = node.type();
        var value = node.value();
        var renderer = (sh.adelessfox.odradek.ui.Renderer<Object, Game>) null;

        // Special handling for attributes
        if (node instanceof ObjectStructure.Attr(var game, var clazz, var attr, var object, _)) {
            renderer = sh.adelessfox.odradek.ui.Renderer.renderer(clazz, attr, game).orElse(null);

            // For attribute renderers, the parent type/object is passed
            if (renderer != null) {
                type = clazz;
                value = object;
            }
        }

        // If we couldn't find an attribute-specific renderer, try type-based renderer
        if (renderer == null) {
            renderer = Renderer.renderer(type, node.game()).orElse(null);
        }

        if (renderer != null) {
            if (allowStyledText) {
                var styledText = renderer.styledText(type, value, node.game()).orElse(null);
                if (styledText != null) {
                    return Optional.of(tb -> tb.add(styledText));
                }
            }

            var text = renderer.text(type, value, node.game()).orElse(null);
            if (text != null) {
                return Optional.of(tb -> tb.add(text));
            }

            return Optional.empty();
        }

        if (type instanceof AtomTypeInfo || type instanceof EnumTypeInfo) {
            // Special case for primitive values; SHOULD become a dedicated renderer later
            var text = String.valueOf(value);
            return Optional.of(tb -> tb.add(text));
        }

        // Other types don't deserve a toString representation unless provided explicitly
        return Optional.empty();
    }

    // region Tooltip
    private static String getElementToolTip(ObjectStructure node) {
        var type = node.type();
        var buf = new StringBuilder();

        buf.append("<html><table>");
        switch (type) {
            case AtomTypeInfo i -> {
                appendSection(buf, "Atom");
                appendRow(buf, "Type", getTypeHierarchy(type, false));
                appendRow(buf, "Base", getTypeHierarchy(i.base(), false));
            }

            case EnumTypeInfo i -> {
                var value = (Value<?>) node.value();
                appendSection(buf, "Enum");
                appendRow(buf, "Type", getTypeHierarchy(type, false));
                appendRow(buf, "Size", i.size() == 1 ? "1 byte" : i.size() + " bytes");
                appendRow(buf, "Value", toText(value.value()));
            }
            case ClassTypeInfo i -> {
                appendSection(buf, "Class");
                appendRow(buf, "Type", getTypeHierarchy(type, true));
                appendRow(buf, "Version", toText(i.version()));
                appendRow(buf, "Flags", toText(i.flags()));
            }
            case ContainerTypeInfo i -> {
                appendSection(buf, "Container");
                appendRow(buf, "Type", getTypeHierarchy(type, false));
                appendRow(buf, "Name", i.containerType());
                appendRow(buf, "Item", getTypeHierarchy(i.itemType(), false));
            }
            case PointerTypeInfo i -> {
                appendSection(buf, "Pointer");
                appendRow(buf, "Type", getTypeHierarchy(type, false));
                appendRow(buf, "Name", i.pointerType());
                appendRow(buf, "Item", getTypeHierarchy(i.itemType(), false));
            }
            case BitSetTypeInfo _ -> throw new NotImplementedException(); // TODO
        }
        if (node instanceof ObjectStructure.Attr(_, _, var attr, _, _)) {
            appendSection(buf, "Attribute");
            appendRow(buf, "Offset", toText(attr.offset()));
            appendRow(buf, "Flags", toText(attr.flags()));
            appendRow(buf, "Min value", attr.min().orElse("NOT SET"));
            appendRow(buf, "Max value", attr.max().orElse("NOT SET"));
        }
        buf.append("</table></html>");

        return buf.toString();
    }

    private static String getTypeHierarchy(TypeInfo info, boolean classHierarchy) {
        StringBuilder buf = new StringBuilder(100);
        getTypeHierarchy0(buf, info, classHierarchy ? 0 : -1);
        return buf.toString();
    }

    private static void getTypeHierarchy0(StringBuilder buf, TypeInfo info, int level) {
        if (level > 0) {
            buf.append("<br>&nbsp;");
            buf.repeat("&nbsp;&nbsp;&nbsp;&nbsp;", level - 1);
            buf.append("╰ ");
        }

        buf.append(info.name());
        buf.append(' ').append(toDimmedText("(" + info.type().getName() + ")"));

        if (level >= 0 && info instanceof ClassTypeInfo clazz) {
            for (ClassBaseInfo base : clazz.bases()) {
                getTypeHierarchy0(buf, base.type(), level + 1);
            }
        }
    }

    private static void appendSection(StringBuilder buf, String name) {
        buf.append("<tr><td><b>")
            .append(name)
            .append("</b></td></tr>");
    }

    private static void appendRow(StringBuilder buf, String key, Object value) {
        buf.append("<tr><td valign=\"top\">")
            .append(key)
            .append(":</td><td>")
            .append(value)
            .append("</td></tr>");
    }

    private static String toText(int value) {
        return value + toDimmedText(" (%#x)".formatted(value));
    }

    private static String toDimmedText(String text) {
        Color color = UIManager.getColor("Label.disabledForeground");
        if (color == null) {
            color = UIManager.getColor("Label.disabledText");
        }
        if (color == null) {
            color = Color.GRAY;
        }
        return String.format("<span color=\"#%06x\">%s</span>", color.getRGB() & 0xffffff, text);
    }
}
