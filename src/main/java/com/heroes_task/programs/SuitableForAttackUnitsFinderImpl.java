package com.heroes_task.programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.List;

public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {
    private static final int HEIGHT = 21;


    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        Unit[] frontByY = new Unit[HEIGHT];
        for (List<Unit> row : unitsByRow) {
            for (Unit unit : row) {
                if (!unit.isAlive()) {
                    continue;
                }
                int y = unit.getyCoordinate();
                Unit front = frontByY[y];
                if (front == null || isCloser(unit, front, isLeftArmyTarget)) {
                    frontByY[y] = unit;
                }
            }
        }

        List<Unit> targets = new ArrayList<>();
        for (Unit unit : frontByY) {
            if (unit != null) {
                targets.add(unit);
            }
        }
        return targets;
    }

    private static boolean isCloser(Unit unit, Unit front, boolean isLeftArmyTarget) {
        return isLeftArmyTarget
                ? unit.getxCoordinate() > front.getxCoordinate()
                : unit.getxCoordinate() < front.getxCoordinate();
    }
}
