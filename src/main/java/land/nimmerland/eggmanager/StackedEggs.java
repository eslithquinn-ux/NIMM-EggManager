package land.nimmerland.eggmanager;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The eggs lying under the visible one. The item itself is always the first egg, so an egg without
 * this component is a plain Cobbreeding egg.
 */
public record StackedEggs(List<Under> eggs) {
    /** Upper bound for the setting. Keeps one item far below the packet and chunk size limits. */
    public static final int HARD_LIMIT = 64;

    /** Cobbreeding's own data of one egg, carried over untouched. */
    public record Entry(Optional<String> info, Optional<String> properties) {
        static final StreamCodec<ByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8), Entry::info,
            ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8), Entry::properties, Entry::new);
    }

    /**
     * An egg with its timer, stored as the ticks it needs after the visible egg. Only the visible egg has
     * to count down, and all others keep their own time. Eggs stacked by 0.2.0 have no such value.
     */
    public record Under(Entry egg, int later) {
        static final Codec<Under> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("info").forGetter(u -> u.egg.info),
            Codec.STRING.optionalFieldOf("properties").forGetter(u -> u.egg.properties),
            Codec.INT.optionalFieldOf("later", 0).forGetter(Under::later))
            .apply(i, (info, properties, later) -> new Under(new Entry(info, properties), later)));
        static final StreamCodec<ByteBuf, Under> STREAM_CODEC = StreamCodec.composite(
            Entry.STREAM_CODEC, Under::egg, ByteBufCodecs.VAR_INT, Under::later, Under::new);
    }

    public static final StackedEggs NONE = new StackedEggs(List.of());
    public static final Codec<StackedEggs> CODEC = Under.CODEC.listOf().xmap(StackedEggs::new, StackedEggs::eggs);
    public static final StreamCodec<ByteBuf, StackedEggs> STREAM_CODEC =
        Under.STREAM_CODEC.apply(ByteBufCodecs.list(HARD_LIMIT)).map(StackedEggs::new, StackedEggs::eggs);

    public StackedEggs { eggs = List.copyOf(eggs); }

    int size() { return eggs.size(); }
}
