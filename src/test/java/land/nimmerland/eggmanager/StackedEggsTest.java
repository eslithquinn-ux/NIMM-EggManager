package land.nimmerland.eggmanager;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class StackedEggsTest {
    private static StackedEggs.Entry egg(String text) { return new StackedEggs.Entry(Optional.of(text), Optional.empty()); }

    private static final StackedEggs PILE = new StackedEggs(List.of(egg("a"), egg("b"), egg("a"),
        new StackedEggs.Entry(Optional.empty(), Optional.of("riolu shiny=no"))));

    @Test void savingKeepsEveryEggInOrder() {
        var saved = StackedEggs.CODEC.encodeStart(JsonOps.INSTANCE, PILE).getOrThrow();
        assertEquals(PILE, StackedEggs.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());
    }

    @Test void sendingKeepsEveryEggInOrder() {
        var buffer = Unpooled.buffer();
        StackedEggs.STREAM_CODEC.encode(buffer, PILE);
        assertEquals(PILE, StackedEggs.STREAM_CODEC.decode(buffer));
        assertEquals(0, buffer.readableBytes());
    }

    @Test void oversizedPilesFromTheNetworkAreRefused() {
        var many = new ArrayList<StackedEggs.Entry>();
        for (int i = 0; i <= StackedEggs.HARD_LIMIT; i++) many.add(egg("x"));
        var pile = new StackedEggs(many);
        assertThrows(RuntimeException.class, () -> StackedEggs.STREAM_CODEC.encode(Unpooled.buffer(), pile));
    }

    @Test void pilesCannotBeChangedFromOutside() {
        var list = new ArrayList<>(List.of(egg("a")));
        var pile = new StackedEggs(list);
        list.clear();
        assertEquals(1, pile.size());
    }
}
