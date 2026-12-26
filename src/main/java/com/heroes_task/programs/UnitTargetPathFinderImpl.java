package com.heroes_task.programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {
    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;
    private static final int CELL_COUNT = WIDTH * HEIGHT;
    private static final int UNVISITED = -1;
    private static final int BLOCKED = -2;

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        int startX = attackUnit.getxCoordinate();
        int startY = attackUnit.getyCoordinate();
        int targetX = targetUnit.getxCoordinate();
        int targetY = targetUnit.getyCoordinate();
        if (!isOnBoard(startX, startY) || !isOnBoard(targetX, targetY)) {
            return List.of();
        }
        int start = cellIndex(startX, startY);
        int target = cellIndex(targetX, targetY);
        if (start == target) {
            return List.of(new Edge(startX, startY));
        }

        int[] previous = new int[CELL_COUNT];
        Arrays.fill(previous, UNVISITED);
        for (Unit unit : existingUnitList) {
            int x = unit.getxCoordinate();
            int y = unit.getyCoordinate();
            if (unit.isAlive() && isOnBoard(x, y)) {
                previous[cellIndex(x, y)] = BLOCKED;
            }
        }
        previous[start] = start;
        previous[target] = UNVISITED;

        int[] queue = new int[CELL_COUNT];
        int head = 0;
        int tail = 0;
        queue[tail++] = start;
        while (head < tail) {
            int current = queue[head++];
            int x = current % WIDTH;
            int y = current / WIDTH;
            for (int nextY = Math.max(0, y - 1); nextY <= Math.min(HEIGHT - 1, y + 1); nextY++) {
                for (int nextX = Math.max(0, x - 1); nextX <= Math.min(WIDTH - 1, x + 1); nextX++) {
                    int next = cellIndex(nextX, nextY);
                    if (previous[next] != UNVISITED) {
                        continue;
                    }
                    previous[next] = current;
                    if (next == target) {
                        return buildPath(previous, start, target);
                    }
                    queue[tail++] = next;
                }
            }
        }
        return List.of();
    }

    private static List<Edge> buildPath(int[] previous, int start, int target) {
        List<Edge> path = new ArrayList<>();
        for (int cell = target; cell != start; cell = previous[cell]) {
            path.add(new Edge(cell % WIDTH, cell / WIDTH));
        }
        path.add(new Edge(start % WIDTH, start / WIDTH));
        Collections.reverse(path);
        return path;
    }

    private static int cellIndex(int x, int y) {
        return y * WIDTH + x;
    }

    private static boolean isOnBoard(int x, int y) {
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT;
    }
}
