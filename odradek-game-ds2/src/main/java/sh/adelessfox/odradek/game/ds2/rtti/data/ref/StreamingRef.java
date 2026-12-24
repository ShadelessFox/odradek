package sh.adelessfox.odradek.game.ds2.rtti.data.ref;

import sh.adelessfox.odradek.game.decima.ObjectId;
import sh.adelessfox.odradek.game.decima.ObjectIdHolder;
import sh.adelessfox.odradek.game.ds2.rtti.DS2;

@SuppressWarnings("unused")
public sealed interface StreamingRef<T> {
    DS2.GGUUID handle();

    record WithId<T>(DS2.GGUUID handle, ObjectId objectId) implements StreamingRef<T>, ObjectIdHolder {
        @Override
        public String toString() {
            return "<streaming ref to %s (%s)>".formatted(handle().toDisplayString(), objectId);
        }
    }

    record UuidOnly<T>(DS2.GGUUID handle) implements StreamingRef<T> {
        @Override
        public String toString() {
            return "<streaming ref to %s>".formatted(handle().toDisplayString());
        }
    }
}
