package programs;

import com.battle.heroes.army.Unit;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SuitableForAttackUnitsFinderImplTest {

    private final SuitableForAttackUnitsFinderImpl finder = new SuitableForAttackUnitsFinderImpl();

    private static Unit unit(String name, int x, int y, boolean alive) {
        Unit u = new Unit(name, "Knight", 30, 5, 50, "Close combat",
                new HashMap<>(), new HashMap<>(), x, y);
        u.setAlive(alive);
        return u;
    }

    @Test
    void leftArmyTargetUsesRightmostColumnAsFrontAndBlocksImmediatelyBehind() {
        Unit a = unit("A 1", 0, 0, true);
        Unit b = unit("B 1", 1, 0, true);
        Unit c = unit("C 1", 2, 0, true);
        Unit d = unit("D 1", 0, 1, true);
        Unit f = unit("F 1", 2, 1, true);

        List<List<Unit>> unitsByRow = List.of(
                List.of(a, d),
                List.of(b),
                List.of(c, f)
        );

        Set<String> result = finder.getSuitableUnits(unitsByRow, true)
                .stream().map(Unit::getName).collect(Collectors.toSet());

        assertEquals(Set.of("C 1", "D 1", "F 1"), result);
    }

    @Test
    void rightArmyTargetUsesLeftmostColumnAsFrontAndBlocksImmediatelyBehind() {
        Unit p0 = unit("P 0", 24, 5, true);
        Unit p1 = unit("P 1", 25, 5, true);
        Unit p2 = unit("P 2", 26, 5, true);
        Unit p3 = unit("P 3", 25, 6, true);
        Unit p4 = unit("P 4", 24, 7, true);
        Unit p5 = unit("P 5", 26, 7, true);

        List<List<Unit>> unitsByRow = List.of(
                List.of(p0, p4),
                List.of(p1, p3),
                List.of(p2, p5)
        );

        Set<String> result = finder.getSuitableUnits(unitsByRow, false)
                .stream().map(Unit::getName).collect(Collectors.toSet());

        assertEquals(Set.of("P 0", "P 3", "P 4", "P 5"), result);
    }

    @Test
    void deadUnitsDoNotBlockAndAreNotReturned() {
        Unit back = unit("Back 1", 0, 3, true);
        Unit deadFront = unit("Dead 1", 1, 3, false);

        List<List<Unit>> unitsByRow = List.of(
                List.of(back),
                List.of(deadFront),
                Collections.emptyList()
        );

        List<Unit> suitable = finder.getSuitableUnits(unitsByRow, true);
        assertEquals(1, suitable.size());
        assertEquals("Back 1", suitable.get(0).getName());
    }

    @Test
    void handlesEmptyNullAndAllDeadInputs() {
        assertTrue(finder.getSuitableUnits(null, true).isEmpty());
        assertTrue(finder.getSuitableUnits(Collections.emptyList(), false).isEmpty());

        List<List<Unit>> allDead = List.of(
                List.of(unit("D 1", 0, 0, false)),
                Collections.emptyList(),
                List.of(unit("D 2", 2, 0, false))
        );
        assertTrue(finder.getSuitableUnits(allDead, true).isEmpty());
    }
}
