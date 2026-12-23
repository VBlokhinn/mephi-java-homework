package programs;

import com.battle.heroes.army.programs.GeneratePreset;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;
import com.battle.heroes.army.programs.UnitTargetPathFinder;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class JarCompatibilityTest {

    @Test
    void allImplementationsExposePublicNoArgConstructors() throws Exception {
        assertInstanceOf(GeneratePreset.class,
                GeneratePresetImpl.class.getDeclaredConstructor().newInstance());
        assertInstanceOf(SimulateBattle.class,
                SimulateBattleImpl.class.getDeclaredConstructor().newInstance());
        assertInstanceOf(SuitableForAttackUnitsFinder.class,
                SuitableForAttackUnitsFinderImpl.class.getDeclaredConstructor().newInstance());
        assertInstanceOf(UnitTargetPathFinder.class,
                UnitTargetPathFinderImpl.class.getDeclaredConstructor().newInstance());
    }

    @Test
    void simulateBattleExposesPrintBattleLogFieldForReflectionInjection() throws Exception {
        Field field = SimulateBattleImpl.class.getDeclaredField("printBattleLog");
        assertEquals(PrintBattleLog.class, field.getType());

        SimulateBattleImpl sim = new SimulateBattleImpl();
        field.setAccessible(true);
        PrintBattleLog injected = (attacker, target) -> { };
        field.set(sim, injected);
        assertEquals(injected, field.get(sim));
    }
}
