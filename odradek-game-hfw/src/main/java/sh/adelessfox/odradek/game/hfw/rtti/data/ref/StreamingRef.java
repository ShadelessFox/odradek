package sh.adelessfox.odradek.game.hfw.rtti.data.ref;

import sh.adelessfox.odradek.game.decima.ObjectId;
import sh.adelessfox.odradek.game.decima.ObjectIdHolder;
import sh.adelessfox.odradek.game.hfw.rtti.HFW;

@SuppressWarnings("unused")
public record StreamingRef<T>(HFW.GGUUID handle, ObjectId objectId) implements ObjectIdHolder {
    @Override
    public String toString() {
        return "<streaming ref to %s (%s)>".formatted(handle.toDisplayString(), objectId);
    }
}
