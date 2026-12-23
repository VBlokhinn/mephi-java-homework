package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GeneratePresetImpl implements GeneratePreset {
    private static final int MAX_UNITS_PER_TYPE = 11;
    private static final int ARMY_WIDTH = 3;
    private static final int ARMY_HEIGHT = 21;
    private static final int[] RANGED_COLUMN_ORDER = {0, 1, 2};
    private static final int[] MELEE_COLUMN_ORDER = {2, 1, 0};

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        Army army = new Army();
        List<Unit> selectedUnits = new ArrayList<>();
        army.setUnits(selectedUnits);
        army.setPoints(0);

        if (unitList == null || unitList.isEmpty() || maxPoints <= 0) {
            return army;
        }

        List<Unit> candidates = new ArrayList<>(unitList.size());
        for (Unit unit : unitList) {
            if (unit != null && unit.getCost() > 0) {
                candidates.add(unit);
            }
        }
        if (candidates.isEmpty()) {
            return army;
        }

        candidates.sort((a, b) -> {
            int attackRatioCmp = Long.compare(
                    (long) b.getBaseAttack() * a.getCost(),
                    (long) a.getBaseAttack() * b.getCost()
            );
            if (attackRatioCmp != 0) {
                return attackRatioCmp;
            }
            int healthRatioCmp = Long.compare(
                    (long) b.getHealth() * a.getCost(),
                    (long) a.getHealth() * b.getCost()
            );
            if (healthRatioCmp != 0) {
                return healthRatioCmp;
            }
            int attackCmp = Integer.compare(b.getBaseAttack(), a.getBaseAttack());
            if (attackCmp != 0) {
                return attackCmp;
            }
            return Integer.compare(b.getCost(), a.getCost());
        });

        int remainingPoints = maxPoints;
        int totalPoints = 0;
        int[] nextYPerColumn = new int[ARMY_WIDTH];
        Map<String, Integer> countByType = new HashMap<>();

        for (Unit template : candidates) {
            int cost = template.getCost();
            int countToAdd = Math.min(MAX_UNITS_PER_TYPE, remainingPoints / cost);
            if (countToAdd <= 0) {
                continue;
            }

            boolean isRanged = template.getAttackType() != null
                    && "Ranged combat".equalsIgnoreCase(template.getAttackType());
            int[] preferredColumns = isRanged ? RANGED_COLUMN_ORDER : MELEE_COLUMN_ORDER;

            for (int i = 0; i < countToAdd; i++) {
                int typeIndex = countByType.merge(template.getUnitType(), 1, Integer::sum);

                String unitName = template.getUnitType() + " " + typeIndex;

                int[] coords = allocateCoordinates(nextYPerColumn, preferredColumns, selectedUnits.size());
                Map<String, Double> attackBonuses = template.getAttackBonuses() == null
                        ? new HashMap<>()
                        : new HashMap<>(template.getAttackBonuses());
                Map<String, Double> defenceBonuses = template.getDefenceBonuses() == null
                        ? new HashMap<>()
                        : new HashMap<>(template.getDefenceBonuses());

                Unit unit = new Unit(
                        unitName,
                        template.getUnitType(),
                        template.getHealth(),
                        template.getBaseAttack(),
                        cost,
                        template.getAttackType(),
                        attackBonuses,
                        defenceBonuses,
                        coords[0],
                        coords[1]
                );
                unit.setAlive(true);
                selectedUnits.add(unit);

                remainingPoints -= cost;
                totalPoints += cost;
            }
        }

        army.setUnits(selectedUnits);
        army.setPoints(totalPoints);
        return army;
    }

    private static int[] allocateCoordinates(int[] nextYPerColumn, int[] preferredColumns, int fallbackIndex) {
        for (int col : preferredColumns) {
            if (nextYPerColumn[col] < ARMY_HEIGHT) {
                int y = nextYPerColumn[col]++;
                return new int[]{col, y};
            }
        }
        return new int[]{fallbackIndex / ARMY_HEIGHT, fallbackIndex % ARMY_HEIGHT};
    }
}
