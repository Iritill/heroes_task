package com.heroes_task.programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GeneratePresetImpl implements GeneratePreset {
    private static final int TYPE_LIMIT = 11;
    private static final int DEPLOYMENT_WIDTH = 3;
    private static final int HEIGHT = 21;
    private static final int DEPLOYMENT_SIZE = DEPLOYMENT_WIDTH * HEIGHT;

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        List<Unit> templates = new ArrayList<>(unitList);
        templates.removeIf(unit -> unit.getCost() < 0);
        templates.sort(GeneratePresetImpl::compareEfficiency);

        List<Unit> recruits = new ArrayList<>();
        Set<String> recruitedTypes = new HashSet<>();
        int remaining = Math.max(0, maxPoints);
        int frontSlot = DEPLOYMENT_SIZE - 1;
        int rearSlot = 0;
        for (Unit template : templates) {
            if (!recruitedTypes.add(template.getUnitType())) {
                continue;
            }
            int cost = template.getCost();
            int affordable = cost == 0 ? TYPE_LIMIT : remaining / cost;
            int count = Math.min(Math.min(TYPE_LIMIT, affordable), frontSlot - rearSlot + 1);
            for (int number = 1; number <= count; number++) {
                int slot = "Ranged combat".equals(template.getAttackType()) ? rearSlot++ : frontSlot--;
                recruits.add(new Unit(template.getUnitType() + " " + number, template.getUnitType(),
                        template.getHealth(), template.getBaseAttack(), cost, template.getAttackType(),
                        copyBonuses(template.getAttackBonuses()), copyBonuses(template.getDefenceBonuses()),
                        slot / HEIGHT, slot % HEIGHT));
            }
            remaining -= count * cost;
        }

        Army army = new Army(recruits);
        army.setPoints(Math.max(0, maxPoints) - remaining);
        return army;
    }

    private static int compareEfficiency(Unit first, Unit second) {
        int firstCost = first.getCost();
        int secondCost = second.getCost();
        if (firstCost == 0 || secondCost == 0) {
            return Integer.compare(firstCost, secondCost);
        }
        int byAttack = Long.compare((long) second.getBaseAttack() * firstCost,
                (long) first.getBaseAttack() * secondCost);
        if (byAttack != 0) {
            return byAttack;
        }
        int byHealth = Long.compare((long) second.getHealth() * firstCost,
                (long) first.getHealth() * secondCost);
        return byHealth != 0 ? byHealth : Integer.compare(firstCost, secondCost);
    }

    private static Map<String, Double> copyBonuses(Map<String, Double> bonuses) {
        return bonuses == null ? new HashMap<>() : new HashMap<>(bonuses);
    }
}
