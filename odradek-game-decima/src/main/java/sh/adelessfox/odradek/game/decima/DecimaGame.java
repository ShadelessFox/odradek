package sh.adelessfox.odradek.game.decima;

import sh.adelessfox.odradek.game.Game;
import sh.adelessfox.odradek.rtti.data.TypedObject;
import sh.adelessfox.odradek.rtti.factory.TypeFactory;

import java.io.IOException;
import java.util.List;

public interface DecimaGame extends Game {
    /**
     * Reads a group from the streaming graph by its group ID.
     *
     * @param groupId id of the group
     * @return a list of objects in the group
     * @throws IOException if an I/O error occurs during reading
     */
    default List<TypedObject> readGroup(int groupId) throws IOException {
        return readGroup(groupId, true);
    }

    /**
     * Reads a group from the streaming graph by its group ID.
     *
     * @param groupId       id of the group
     * @param readSubgroups whether to read subgroups of the group
     * @return a list of objects in the group
     * @throws IOException if an I/O error occurs during reading
     */
    List<TypedObject> readGroup(int groupId, boolean readSubgroups) throws IOException;

    default TypedObject readObject(ObjectId objectId) throws IOException {
        return readObject(objectId.groupId(), objectId.objectIndex());
    }

    /**
     * Reads an object from the streaming graph by its group ID and object index.
     *
     * @param groupId     id of the group that contains the object
     * @param objectIndex index of the object within the group
     * @return the typed object
     * @throws IOException if an I/O error occurs during reading
     */
    default TypedObject readObject(int groupId, int objectIndex) throws IOException {
        return readGroup(groupId).get(objectIndex);
    }

    StreamingGraph streamingGraph();

    TypeFactory typeFactory();
}
