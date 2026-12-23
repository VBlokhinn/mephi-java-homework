package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {

    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        if (unitsByRow == null || unitsByRow.isEmpty()) {
            return Collections.emptyList();
        }

        int rowCount = unitsByRow.size();
        List<Set<Integer>> aliveYByRow = new ArrayList<>(rowCount);

        for (List<Unit> row : unitsByRow) {
            if (row == null || row.isEmpty()) {
                aliveYByRow.add(Collections.emptySet());
                continue;
            }
            Set<Integer> aliveYs = new HashSet<>(row.size() * 2);
            for (Unit unit : row) {
                if (unit != null && unit.isAlive()) {
                    aliveYs.add(unit.getyCoordinate());
                }
            }
            aliveYByRow.add(aliveYs);
        }

        int frontRow = isLeftArmyTarget ? rowCount - 1 : 0;
        int blockingOffset = isLeftArmyTarget ? 1 : -1;

        List<Unit> suitableUnits = new ArrayList<>();
        for (int r = 0; r < rowCount; r++) {
            List<Unit> row = unitsByRow.get(r);
            if (row == null || row.isEmpty()) {
                continue;
            }

            int blockingRow = r + blockingOffset;
            Set<Integer> blockingYs = (r == frontRow || blockingRow < 0 || blockingRow >= rowCount)
                    ? Collections.emptySet()
                    : aliveYByRow.get(blockingRow);

            for (Unit unit : row) {
                if (unit != null && unit.isAlive() && !blockingYs.contains(unit.getyCoordinate())) {
                    suitableUnits.add(unit);
                }
            }
        }

        return suitableUnits;
    }
}
