package com.heroes_task.programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.stream.Stream;

public class SimulateBattleImpl implements SimulateBattle {
    private static final Comparator<Unit> BY_ATTACK = Comparator.comparingInt(Unit::getBaseAttack).reversed();

    private PrintBattleLog printBattleLog = (attacker, target) -> {};

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        Deque<Unit> player = livingCombatants(playerArmy);
        Deque<Unit> computer = livingCombatants(computerArmy);
        while (!player.isEmpty() && !computer.isEmpty()) {
            List<UnitState> startState = snapshot(player, computer);
            Deque<Unit> playerTurns = roundTurns(player);
            Deque<Unit> computerTurns = roundTurns(computer);
            boolean playerTurn = true;
            while (!playerTurns.isEmpty() || !computerTurns.isEmpty()) {
                if (Thread.interrupted()) {
                    throw new InterruptedException();
                }
                Deque<Unit> turns = playerTurn ? playerTurns : computerTurns;
                if (turns.isEmpty()) {
                    turns = playerTurn ? computerTurns : playerTurns;
                }
                Unit attacker = turns.removeFirst();
                Unit target = attacker.getProgram().attack();
                printBattleLog.printBattleLog(attacker, target);

                discardFallen(player);
                discardFallen(computer);
                if (player.isEmpty() || computer.isEmpty()) {
                    return;
                }
                discardFallen(playerTurns);
                discardFallen(computerTurns);
                playerTurn = !playerTurn;
            }
            if (startState.equals(snapshot(player, computer))) {
                return;
            }
            player.removeIf(unit -> !unit.isAlive());
            computer.removeIf(unit -> !unit.isAlive());
        }
    }

    private static Deque<Unit> livingCombatants(Army army) {
        Deque<Unit> units = new ArrayDeque<>();
        for (Unit unit : army.getUnits()) {
            if (unit.isAlive() && unit.getProgram() != null) {
                units.addLast(unit);
            }
        }
        return units;
    }

    private static Deque<Unit> roundTurns(Deque<Unit> units) {
        List<Unit> sorted = units.stream().sorted(BY_ATTACK).toList();
        return new ArrayDeque<>(sorted);
    }

    private static void discardFallen(Deque<Unit> units) {
        while (!units.isEmpty() && !units.getFirst().isAlive()) {
            units.removeFirst();
        }
    }

    private static List<UnitState> snapshot(Deque<Unit> player, Deque<Unit> computer) {
        return Stream.concat(player.stream(), computer.stream())
                .filter(Unit::isAlive)
                .map(unit -> new UnitState(unit, unit.getHealth(), unit.getBaseAttack(),
                        unit.getxCoordinate(), unit.getyCoordinate()))
                .toList();
    }

    private record UnitState(Unit unit, int health, int attack, int x, int y) {}
}
