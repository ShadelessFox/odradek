package sh.adelessfox.odradek.game.decima;

import sh.adelessfox.odradek.serialization.Codec;
import sh.adelessfox.odradek.serialization.Codecs;

public record ObjectId(int groupId, int objectIndex) implements Comparable<ObjectId> {
    public static final Codec<ObjectId> CODEC = Codecs.STRING.map(ObjectId::valueOf, ObjectId::toString);

    public static ObjectId valueOf(String value) {
        var parts = value.split(":");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Expected object id to be in form of groupId:objectIndex");
        }
        return new ObjectId(
            Integer.parseUnsignedInt(parts[0]),
            Integer.parseUnsignedInt(parts[1])
        );
    }

    @Override
    public int compareTo(ObjectId o) {
        int result = Integer.compareUnsigned(groupId, o.groupId);
        if (result != 0) {
            return result;
        }
        return Integer.compareUnsigned(objectIndex, o.objectIndex);
    }

    @Override
    public String toString() {
        return groupId + ":" + objectIndex;
    }
}
