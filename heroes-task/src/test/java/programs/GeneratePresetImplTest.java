package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneratePresetImplTest {

    private final GeneratePresetImpl generator = new GeneratePresetImpl();

    private static Unit createTemplate(String type, int health, int attack, int cost, String attackType) {
        Map<String, Double> atk = new HashMap<>();
        atk.put("Knight", 1.1);
        Map<String, Double> def = new HashMap<>();
        def.put("Archer", 0.9);
        return new Unit(type, type, health, attack, cost, attackType, atk, def, 0, 0);
    }

    @Test
    void standardPresetRespectsConstraintsAndEfficiencyOrder() {
        List<Unit> templates = List.of(
                createTemplate("Archer", 10, 2, 20, "Ranged combat"),
                createTemplate("Pikeman", 15, 3, 30, "Close combat"),
                createTemplate("Swordsman", 20, 4, 40, "Close combat"),
                createTemplate("Knight", 30, 5, 50, "Close combat")
        );

        Army army = generator.generate(templates, 1500);
        List<Unit> units = army.getUnits();

        assertFalse(units.isEmpty());
        assertTrue(army.getPoints() <= 1500);

        int sumCost = 0;
        Map<String, Integer> counts = new HashMap<>();
        Set<String> names = new HashSet<>();
        Set<String> coords = new HashSet<>();

        for (Unit u : units) {
            assertTrue(u.isAlive());
            sumCost += u.getCost();
            counts.merge(u.getUnitType(), 1, Integer::sum);

            assertTrue(names.add(u.getName()), "Duplicate name: " + u.getName());
            String[] parts = u.getName().split(" ");
            assertTrue(parts.length >= 2, "Unit name must contain space for GameScreen: " + u.getName());
            assertDoesNotThrow(() -> parts[1]);

            assertTrue(u.getxCoordinate() >= 0 && u.getxCoordinate() <= 2);
            assertTrue(u.getyCoordinate() >= 0 && u.getyCoordinate() <= 20);
            assertTrue(coords.add(u.getxCoordinate() + ":" + u.getyCoordinate()),
                    "Duplicate coordinate for unit " + u.getName());
        }

        assertEquals(sumCost, army.getPoints());
        for (int c : counts.values()) {
            assertTrue(c <= 11, "Exceeded max 11 per type: " + c);
        }

        assertEquals(11, counts.get("Knight"));
        assertEquals(11, counts.get("Swordsman"));
        assertEquals(11, counts.get("Pikeman"));
        assertEquals(9, counts.get("Archer"));
        assertEquals(1500, army.getPoints());
    }

    @Test
    void prioritizesAttackOverCostThenHealthOverCost() {
        List<Unit> templates = List.of(
                createTemplate("Tank", 100, 1, 50, "Close combat"),
                createTemplate("Glass", 10, 5, 50, "Ranged combat"),
                createTemplate("Balanced", 40, 5, 50, "Close combat")
        );

        Army army = generator.generate(templates, 600);
        Map<String, Integer> counts = new HashMap<>();
        for (Unit u : army.getUnits()) {
            counts.merge(u.getUnitType(), 1, Integer::sum);
        }

        assertEquals(11, counts.get("Balanced"));
        assertEquals(1, counts.get("Glass"));
        assertEquals(0, counts.getOrDefault("Tank", 0));
        assertEquals(600, army.getPoints());
    }

    @Test
    void handlesEdgeCasesAndCapsSingleTypeAtEleven() {
        Army emptyNull = generator.generate(null, 1500);
        assertTrue(emptyNull.getUnits().isEmpty());
        assertEquals(0, emptyNull.getPoints());

        Army emptyList = generator.generate(Collections.emptyList(), 1500);
        assertTrue(emptyList.getUnits().isEmpty());
        assertEquals(0, emptyList.getPoints());

        Unit knight = createTemplate("Knight", 30, 5, 50, "Close combat");
        Army zeroBudget = generator.generate(List.of(knight), 0);
        assertTrue(zeroBudget.getUnits().isEmpty());
        assertEquals(0, zeroBudget.getPoints());

        Army tinyBudget = generator.generate(List.of(knight), 49);
        assertTrue(tinyBudget.getUnits().isEmpty());
        assertEquals(0, tinyBudget.getPoints());

        Army capped = generator.generate(List.of(knight), 1500);
        assertEquals(11, capped.getUnits().size());
        assertEquals(550, capped.getPoints());

        Army withNullTemplate = generator.generate(Arrays.asList(null, knight), 100);
        assertEquals(2, withNullTemplate.getUnits().size());
        assertEquals(100, withNullTemplate.getPoints());
    }

    @Test
    void copiesBonusesWithoutSharingMutableMaps() {
        Unit template = createTemplate("Knight", 30, 5, 50, "Close combat");
        Army army = generator.generate(List.of(template), 100);
        template.getAttackBonuses().put("Extra", 99.0);
        assertFalse(army.getUnits().get(0).getAttackBonuses().containsKey("Extra"));
    }

    @Test
    void generatesUniqueNamesAndCoordinatesEvenWithDuplicateTypes() {
        Unit k1 = createTemplate("Knight", 30, 5, 50, "Close combat");
        Unit k2 = createTemplate("Knight", 35, 6, 50, "Close combat");
        Army army = generator.generate(List.of(k1, k2), 1100);

        Set<String> names = new HashSet<>();
        Set<String> coords = new HashSet<>();
        for (Unit u : army.getUnits()) {
            assertTrue(names.add(u.getName()));
            assertTrue(coords.add(u.getxCoordinate() + ":" + u.getyCoordinate()));
            assertEquals(2, u.getName().split(" ").length);
        }
        assertEquals(22, army.getUnits().size());
        assertEquals(1100, army.getPoints());
    }
}
