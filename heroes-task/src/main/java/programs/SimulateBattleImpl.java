package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

public class SimulateBattleImpl implements SimulateBattle {
    private static final Comparator<Unit> BY_ATTACK_DESC =
            Comparator.comparingInt(Unit::getBaseAttack).reversed();

    private PrintBattleLog printBattleLog;

    public SimulateBattleImpl() {
    }

    public SimulateBattleImpl(PrintBattleLog printBattleLog) {
        this.printBattleLog = printBattleLog;
    }

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        if (playerArmy == null || computerArmy == null
                || playerArmy.getUnits() == null || computerArmy.getUnits() == null) {
            return;
        }

        List<Unit> playerAlive = collectAlive(playerArmy.getUnits());
        List<Unit> computerAlive = collectAlive(computerArmy.getUnits());

        if (playerAlive.isEmpty() || computerAlive.isEmpty()) {
            return;
        }

        while (!playerAlive.isEmpty() && !computerAlive.isEmpty()) {
            playerAlive.sort(BY_ATTACK_DESC);
            computerAlive.sort(BY_ATTACK_DESC);

            Set<Unit> playerSet = newIdentitySet(playerAlive);
            Set<Unit> computerSet = newIdentitySet(computerAlive);
            Set<Unit> countedDead = Collections.newSetFromMap(new IdentityHashMap<>());

            int[] aliveCounts = {playerAlive.size(), computerAlive.size()};
            int[] pIdx = {0};
            int[] cIdx = {0};
            boolean playerTurn = playerAlive.get(0).getBaseAttack() >= computerAlive.get(0).getBaseAttack();
            boolean anyEffectiveAttack = false;

            while (aliveCounts[0] > 0 && aliveCounts[1] > 0) {
                Unit attacker;
                if (playerTurn) {
                    attacker = pollNextAlive(playerAlive, pIdx, 0, aliveCounts, countedDead);
                    if (attacker == null) {
                        attacker = pollNextAlive(computerAlive, cIdx, 1, aliveCounts, countedDead);
                    }
                } else {
                    attacker = pollNextAlive(computerAlive, cIdx, 1, aliveCounts, countedDead);
                    if (attacker == null) {
                        attacker = pollNextAlive(playerAlive, pIdx, 0, aliveCounts, countedDead);
                    }
                }

                if (attacker == null || aliveCounts[0] <= 0 || aliveCounts[1] <= 0) {
                    break;
                }

                playerTurn = !playerTurn;

                if (attacker.getProgram() == null) {
                    continue;
                }

                Unit target = attacker.getProgram().attack();
                if (printBattleLog != null) {
                    printBattleLog.printBattleLog(attacker, target);
                }

                if (target != null && target != attacker) {
                    anyEffectiveAttack = true;
                    if (!target.isAlive() && countedDead.add(target)) {
                        if (playerSet.contains(target)) {
                            aliveCounts[0]--;
                        } else if (computerSet.contains(target)) {
                            aliveCounts[1]--;
                        }
                    }
                }
            }

            if (!anyEffectiveAttack) {
                break;
            }

            playerAlive = collectAlive(playerAlive);
            computerAlive = collectAlive(computerAlive);
        }
    }

    private static List<Unit> collectAlive(List<Unit> units) {
        List<Unit> alive = new ArrayList<>(units.size());
        for (Unit unit : units) {
            if (unit != null && unit.isAlive()) {
                alive.add(unit);
            }
        }
        return alive;
    }

    private static Set<Unit> newIdentitySet(List<Unit> units) {
        Set<Unit> set = Collections.newSetFromMap(new IdentityHashMap<>(units.size()));
        set.addAll(units);
        return set;
    }

    private static Unit pollNextAlive(
            List<Unit> units,
            int[] indexHolder,
            int armyIndex,
            int[] aliveCounts,
            Set<Unit> countedDead
    ) {
        while (indexHolder[0] < units.size()) {
            Unit candidate = units.get(indexHolder[0]++);
            if (candidate.isAlive()) {
                return candidate;
            }
            if (countedDead.add(candidate)) {
                aliveCounts[armyIndex]--;
            }
        }
        return null;
    }
}
