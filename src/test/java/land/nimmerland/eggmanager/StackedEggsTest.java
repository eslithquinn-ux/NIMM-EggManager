package land.nimmerland.eggmanager;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class StackedEggsTest {
    private static StackedEggs.Under egg(String text, int later) {
        return new StackedEggs.Under(new StackedEggs.Entry(Optional.of(text), Optional.empty()), later);
    }

    private static final StackedEggs PILE = new StackedEggs(List.of(egg("a", 0), egg("b", 20), egg("a", 20),
        new StackedEggs.Under(new StackedEggs.Entry(Optional.empty(), Optional.of("riolu shiny=no")), 12000)));

    @Test void savingKeepsEveryEggInOrder() {
        var saved = StackedEggs.CODEC.encodeStart(JsonOps.INSTANCE, PILE).getOrThrow();
        assertEquals(PILE, StackedEggs.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());
    }

    @Test void eggsStackedByTheOldVersionStillLoad() {
        var old = JsonParser.parseString("[{\"info\":\"a\"},{\"info\":\"b\"}]");
        assertEquals(new StackedEggs(List.of(egg("a", 0), egg("b", 0))), StackedEggs.CODEC.parse(JsonOps.INSTANCE, old).getOrThrow());
    }

    @Test void sendingKeepsEveryEggInOrder() {
        var buffer = Unpooled.buffer();
        StackedEggs.STREAM_CODEC.encode(buffer, PILE);
        assertEquals(PILE, StackedEggs.STREAM_CODEC.decode(buffer));
        assertEquals(0, buffer.readableBytes());
    }

    @Test void oversizedPilesFromTheNetworkAreRefused() {
        var many = new ArrayList<StackedEggs.Under>();
        for (int i = 0; i <= StackedEggs.HARD_LIMIT; i++) many.add(egg("x", 0));
        var pile = new StackedEggs(many);
        assertThrows(RuntimeException.class, () -> StackedEggs.STREAM_CODEC.encode(Unpooled.buffer(), pile));
    }

    @Test void pilesCannotBeChangedFromOutside() {
        var list = new ArrayList<>(List.of(egg("a", 0)));
        var pile = new StackedEggs(list);
        list.clear();
        assertEquals(1, pile.size());
    }
}
