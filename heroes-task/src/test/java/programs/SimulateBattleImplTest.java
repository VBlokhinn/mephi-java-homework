package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.Program;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulateBattleImplTest {

    private static Unit unit(String name, int health, int attack, Army ally, Army enemy,
                             Supplier<Unit> attackAction) {
        Unit u = new Unit(name, "Knight", health, attack, 50, "Close combat",
                new HashMap<>(), new HashMap<>(), 0, 0);
        u.setAlive(true);
        u.setProgram(new Program(u, ally, enemy, null) {
            @Override
            public Unit attack() {
                return attackAction.get();
            }
        });
        return u;
    }

    private static Unit standardAttack(Unit attacker, Army enemy) {
        for (Unit candidate : enemy.getUnits()) {
            if (candidate.isAlive()) {
                candidate.setHealth(candidate.getHealth() - attacker.getBaseAttack());
                if (candidate.getHealth() <= 0) {
                    candidate.setAlive(false);
                }
                return candidate;
            }
        }
        return null;
    }

    @Test
    void attacksInDescendingOrderAlternatingAndSkipsKilledUnits() throws InterruptedException {
        Army player = new Army(new ArrayList<>());
        Army computer = new Army(new ArrayList<>());
        List<String> turnOrder = new ArrayList<>();
        List<String> logEntries = new ArrayList<>();

        Unit[] pUnits = new Unit[2];
        Unit[] cUnits = new Unit[2];

        pUnits[0] = unit("P High", 100, 100, player, computer, () -> {
            turnOrder.add("P High");
            return standardAttack(pUnits[0], computer);
        });
        pUnits[1] = unit("P Low", 100, 20, player, computer, () -> {
            turnOrder.add("P Low");
            return standardAttack(pUnits[1], computer);
        });
        cUnits[0] = unit("C High", 50, 90, computer, player, () -> {
            turnOrder.add("C High");
            return standardAttack(cUnits[0], player);
        });
        cUnits[1] = unit("C Low", 100, 10, computer, player, () -> {
            turnOrder.add("C Low");
            return standardAttack(cUnits[1], player);
        });

        player.getUnits().addAll(List.of(pUnits));
        computer.getUnits().addAll(List.of(cUnits));

        PrintBattleLog logger = (atk, tgt) ->
                logEntries.add(atk.getName() + "->" + (tgt == null ? "null" : tgt.getName()));

        SimulateBattleImpl sim = new SimulateBattleImpl(logger);
        sim.simulate(player, computer);

        assertFalse(turnOrder.contains("C High"), "Dead unit must be skipped from turn queue");
        assertEquals("P High", turnOrder.get(0));
        assertEquals("C Low", turnOrder.get(1));
        assertEquals("P Low", turnOrder.get(2));
        assertEquals(turnOrder.size(), logEntries.size());
        assertFalse(cUnits[0].isAlive());
        assertFalse(cUnits[1].isAlive());
        assertTrue(pUnits[0].isAlive());
    }

    @Test
    void terminatesCleanlyWhenUnitsReturnNullOrSelf() {
        Army player = new Army(new ArrayList<>());
        Army computer = new Army(new ArrayList<>());

        Unit[] pRef = new Unit[1];
        Unit p = unit("P 1", 10, 5, player, computer, () -> pRef[0]);
        pRef[0] = p;
        Unit c = unit("C 1", 10, 5, computer, player, () -> null);

        player.getUnits().add(p);
        computer.getUnits().add(c);

        List<String> logged = new ArrayList<>();
        SimulateBattleImpl sim = new SimulateBattleImpl((a, t) -> logged.add(a.getName()));

        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> sim.simulate(player, computer));
        assertEquals(List.of("P 1", "C 1"), logged);
    }

    @Test
    void handlesAsymmetricArmiesAndEmptyInputs() throws InterruptedException {
        Army empty1 = new Army(new ArrayList<>());
        Army empty2 = new Army(new ArrayList<>());
        new SimulateBattleImpl().simulate(empty1, empty2);
        new SimulateBattleImpl().simulate(null, empty2);

        Army player = new Army(new ArrayList<>());
        Army computer = new Army(new ArrayList<>());
        List<String> turns = new ArrayList<>();

        for (int i = 0; i < 3; i++) {
            String name = "P " + i;
            Unit[] ref = new Unit[1];
            ref[0] = unit(name, 100, 10 + i, player, computer, () -> {
                turns.add(name);
                return standardAttack(ref[0], computer);
            });
            player.getUnits().add(ref[0]);
        }

        Unit[] cRef = new Unit[1];
        cRef[0] = unit("C 0", 100, 5, computer, player, () -> {
            turns.add("C 0");
            return standardAttack(cRef[0], player);
        });
        computer.getUnits().add(cRef[0]);

        new SimulateBattleImpl().simulate(player, computer);
        assertFalse(cRef[0].isAlive());
        assertEquals("P 2", turns.get(0));
        assertEquals("C 0", turns.get(1));
        assertEquals("P 1", turns.get(2));
        assertEquals("P 0", turns.get(3));
    }

    @Test
    void handlesHighLoadBattleWithoutDegradation() {
        int size = 1000;
        Army player = new Army(new ArrayList<>(size));
        Army computer = new Army(new ArrayList<>(size));
        int[] pCursor = {0};
        int[] cCursor = {0};

        for (int i = 0; i < size; i++) {
            int atk = 100 + (i % 50);
            Unit[] pu = new Unit[1];
            pu[0] = unit("P " + i, 50, atk, player, computer, () -> {
                while (cCursor[0] < computer.getUnits().size() && !computer.getUnits().get(cCursor[0]).isAlive()) {
                    cCursor[0]++;
                }
                if (cCursor[0] >= computer.getUnits().size()) {
                    return null;
                }
                Unit target = computer.getUnits().get(cCursor[0]);
                target.setHealth(target.getHealth() - pu[0].getBaseAttack());
                if (target.getHealth() <= 0) {
                    target.setAlive(false);
                }
                return target;
            });
            player.getUnits().add(pu[0]);

            Unit[] cu = new Unit[1];
            cu[0] = unit("C " + i, 50, atk, computer, player, () -> {
                while (pCursor[0] < player.getUnits().size() && !player.getUnits().get(pCursor[0]).isAlive()) {
                    pCursor[0]++;
                }
                if (pCursor[0] >= player.getUnits().size()) {
                    return null;
                }
                Unit target = player.getUnits().get(pCursor[0]);
                target.setHealth(target.getHealth() - cu[0].getBaseAttack());
                if (target.getHealth() <= 0) {
                    target.setAlive(false);
                }
                return target;
            });
            computer.getUnits().add(cu[0]);
        }

        assertTimeoutPreemptively(Duration.ofSeconds(3), () -> new SimulateBattleImpl().simulate(player, computer));
        boolean playerAlive = player.getUnits().stream().anyMatch(Unit::isAlive);
        boolean computerAlive = computer.getUnits().stream().anyMatch(Unit::isAlive);
        assertTrue(playerAlive ^ computerAlive, "Exactly one army must remain alive");
    }
}
