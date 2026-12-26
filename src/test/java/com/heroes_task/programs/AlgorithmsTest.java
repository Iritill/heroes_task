package com.heroes_task.programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.Program;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

class AlgorithmsTest {
    @Test
    void recruitsByAttackThenHealthWithinBudgetAndTypeLimit() {
        Unit cheap = template("Cheap", 8, 2, 10, "Ranged combat");
        Unit tough = template("Tough", 20, 2, 10, "Close combat");
        Unit strong = template("Strong", 5, 3, 10, "Close combat");
        Army army = new GeneratePresetImpl().generate(List.of(cheap, tough, strong), 235);
        assertEquals(230, army.getPoints());
        assertEquals(army.getPoints(), army.getUnits().stream().mapToInt(Unit::getCost).sum());
        assertEquals(11, count(army, "Strong"));
        assertEquals(11, count(army, "Tough"));
        assertEquals(1, count(army, "Cheap"));
        assertEquals(23, army.getUnits().stream().map(Unit::getName).distinct().count());
        assertEquals(23, army.getUnits().stream()
                .map(unit -> List.of(unit.getxCoordinate(), unit.getyCoordinate())).distinct().count());
        assertEquals(0, army.getUnits().getLast().getxCoordinate());
        assertNotSame(strong, army.getUnits().getFirst());
        assertEquals(0, strong.getxCoordinate());
        assertTrue(new GeneratePresetImpl().generate(List.of(cheap), 9).getUnits().isEmpty());
    }

    @Test
    void choosesFrontAtEachYOnBothSidesAndIgnoresDeadUnits() {
        Unit back = unit("back", 0, 7);
        Unit middle = unit("middle", 1, 7);
        Unit fallen = unit("fallen", 2, 7);
        Unit alone = unit("alone", 2, 20);
        fallen.setAlive(false);
        var left = List.of(List.of(fallen, alone), List.of(back), List.of(middle));
        Unit rightBack = unit("rightBack", 26, 7);
        Unit rightFront = unit("rightFront", 24, 7);
        var finder = new SuitableForAttackUnitsFinderImpl();
        assertEquals(List.of(middle, alone), finder.getSuitableUnits(left, true));
        assertEquals(List.of(rightFront), finder.getSuitableUnits(
                List.of(List.of(rightBack), List.of(), List.of(rightFront)), false));
        assertTrue(finder.getSuitableUnits(List.of(List.of(fallen), List.of()), true).isEmpty());
    }

    @Test
    void includesEndpointsAndUsesDiagonalShortestDetour() {
        Unit start = unit("start", 0, 0);
        Unit target = unit("target", 2, 0);
        Unit obstacle = unit("obstacle", 1, 0);
        var finder = new UnitTargetPathFinderImpl();
        List<Edge> path = finder.getTargetPath(start, target, List.of(start, target, obstacle));
        assertEquals(List.of(List.of(0, 0), List.of(1, 1), List.of(2, 0)),
                path.stream().map(edge -> List.of(edge.getX(), edge.getY())).toList());
        assertEquals(1, finder.getTargetPath(start, start, List.of(start)).size());
    }

    @Test
    void detectsAnEnclosedStartAndAllowsMovingThroughCorpses() {
        Unit start = unit("start", 0, 0);
        Unit target = unit("target", 2, 2);
        Unit diagonal = unit("diagonal", 1, 1);
        var blockers = List.of(unit("east", 1, 0), unit("south", 0, 1), diagonal);
        var finder = new UnitTargetPathFinderImpl();
        assertTrue(finder.getTargetPath(start, target, blockers).isEmpty());
        diagonal.setAlive(false);
        assertEquals(3, finder.getTargetPath(start, target, blockers).size());
    }

    @Test
    void alternatesByAttackAndSkipsDeathsBeforeTheirTurns() throws Exception {
        Unit fast = template("fast", 10, 9, 1, "");
        Unit slow = template("slow", 10, 2, 1, "");
        Unit fallen = template("fallen", 10, 8, 1, "");
        Unit survivor = template("survivor", 10, 4, 1, "");
        Unit last = template("last", 10, 1, 1, "");
        setAttack(fast, () -> kill(fallen));
        setAttack(fallen, () -> fail("A fallen unit got a turn"));
        setAttack(survivor, () -> null);
        setAttack(slow, () -> {
            kill(last);
            return kill(survivor);
        });
        setAttack(last, () -> fail("The battle should already be over"));
        List<String> log = new ArrayList<>();
        simulatorWithLog((attacker, target) -> log.add(attacker.getName() + ":"
                + (target == null ? "-" : target.getName())))
                .simulate(new Army(List.of(slow, fast)), new Army(List.of(last, survivor, fallen)));
        assertEquals(List.of("fast:fallen", "survivor:-", "slow:survivor"), log);
    }

    @Test
    void finishesTheLongerQueueAndStartsAnotherRoundAfterDamage() throws Exception {
        Unit player = template("player", 10, 1, 1, "");
        Unit strong = template("strong", 10, 3, 1, "");
        Unit weak = template("weak", 10, 2, 1, "");
        setAttack(player, () -> null);
        setAttack(strong, () -> {
            player.setHealth(player.getHealth() - 6);
            if (player.getHealth() <= 0) {
                kill(player);
            }
            return player;
        });
        setAttack(weak, () -> null);
        List<Unit> turns = new ArrayList<>();
        simulatorWithLog((attacker, target) -> turns.add(attacker))
                .simulate(new Army(List.of(player)), new Army(List.of(weak, strong)));
        assertEquals(List.of(player, strong, weak, player, strong), turns);
    }

    @Test
    void terminatesWhenEveryProgramPassesAndHandlesAnEmptyArmy() throws Exception {
        Unit player = unit("player", 26, 0);
        Unit computer = unit("computer", 0, 0);
        setAttack(player, () -> null);
        setAttack(computer, () -> computer);
        List<Unit> turns = new ArrayList<>();
        var simulator = simulatorWithLog((attacker, target) -> turns.add(attacker));
        assertTimeoutPreemptively(Duration.ofSeconds(2),
                () -> simulator.simulate(new Army(List.of(player)), new Army(List.of(computer))));
        simulator.simulate(new Army(), new Army(List.of(computer)));
        assertEquals(List.of(player, computer), turns);
    }

    @Test
    void supportsFullArmiesWithoutGivingFallenUnitsATurn() throws Exception {
        List<Unit> player = new ArrayList<>();
        List<Unit> computer = new ArrayList<>();
        for (int index = 0; index < 44; index++) {
            Unit playerUnit = unit("player " + index, 26, index % 21);
            Unit computerUnit = unit("computer " + index, 0, index % 21);
            setAttack(playerUnit, () -> kill(computerUnit));
            setAttack(computerUnit, () -> {
                assertTrue(computerUnit.isAlive());
                return null;
            });
            player.add(playerUnit);
            computer.add(computerUnit);
        }
        List<Unit> turns = new ArrayList<>();
        simulatorWithLog((attacker, target) -> turns.add(attacker))
                .simulate(new Army(player), new Army(computer));
        assertEquals(player, turns.stream().filter(player::contains).toList());
        assertEquals(87, turns.size());
        assertTrue(computer.stream().noneMatch(Unit::isAlive));
    }

    private static long count(Army army, String type) {
        return army.getUnits().stream().filter(unit -> type.equals(unit.getUnitType())).count();
    }

    private static Unit template(String type, int health, int attack, int cost, String attackType) {
        return new Unit(type, type, health, attack, cost, attackType, Map.of(), Map.of(), 0, 0);
    }

    private static Unit unit(String name, int x, int y) {
        Unit unit = template(name, 10, 1, 1, "");
        unit.setxCoordinate(x);
        unit.setyCoordinate(y);
        return unit;
    }

    private static Unit kill(Unit unit) {
        unit.setAlive(false);
        return unit;
    }

    private static void setAttack(Unit unit, Supplier<Unit> attack) {
        unit.setProgram(new Program(unit, null, null, null) {
            @Override
            public Unit attack() {
                return attack.get();
            }
        });
    }

    private static SimulateBattleImpl simulatorWithLog(PrintBattleLog logger) throws Exception {
        var simulator = new SimulateBattleImpl();
        var field = SimulateBattleImpl.class.getDeclaredField("printBattleLog");
        field.setAccessible(true);
        field.set(simulator, logger);
        return simulator;
    }
}
