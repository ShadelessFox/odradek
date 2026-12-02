package sh.adelessfox.odradek.game.ds2.rtti.data;

import sh.adelessfox.odradek.game.ds2.rtti.DS2;

/**
 * Decoded representation of {@link DS2.ShaderTextureBinding#packedData()}
 */
public sealed interface TextureBindingPacking {
    static TextureBindingPacking decode(int packedData) {
        var kind = packedData & 3;
        var textureSetType = DS2.ETextureSetType.valueOf((packedData >>> 2) & 0xF);
        var textureChannel = DS2.ETextureChannel.valueOf((packedData >>> 6) & 0x7);
        return switch (kind) {
            case 0 -> new Empty();
            case 1 -> new Texture(textureChannel);
            case 2 -> new TextureSet(textureSetType);
            case 3 -> new TextureList(textureChannel);
            default -> throw new IllegalStateException("Unexpected binding type: " + kind);
        };
    }

    record Empty() implements TextureBindingPacking {
    }

    record Texture(DS2.ETextureChannel channel) implements TextureBindingPacking {
    }

    record TextureSet(DS2.ETextureSetType type) implements TextureBindingPacking {
    }

    record TextureList(DS2.ETextureChannel channel) implements TextureBindingPacking {
    }
}
