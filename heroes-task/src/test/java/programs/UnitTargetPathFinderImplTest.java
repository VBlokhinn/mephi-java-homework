package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Queue;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnitTargetPathFinderImplTest {

    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;
    private static final int[] DX = {-1, -1, -1, 0, 0, 1, 1, 1};
    private static final int[] DY = {-1, 0, 1, -1, 1, -1, 0, 1};

    private final UnitTargetPathFinderImpl pathFinder = new UnitTargetPathFinderImpl();

    private static Unit unit(String name, int x, int y, boolean alive) {
        Unit u = new Unit(name, "Swordsman", 20, 4, 40, "Close combat",
                new HashMap<>(), new HashMap<>(), x, y);
        u.setAlive(alive);
        return u;
    }

    private static void assertValidPath(List<Edge> path, Unit start, Unit target, List<Unit> units) {
        assertFalse(path.isEmpty());
        assertEquals(start.getxCoordinate(), path.get(0).getX());
        assertEquals(start.getyCoordinate(), path.get(0).getY());
        Edge last = path.get(path.size() - 1);
        assertEquals(target.getxCoordinate(), last.getX());
        assertEquals(target.getyCoordinate(), last.getY());

        boolean[][] blocked = new boolean[WIDTH][HEIGHT];
        for (Unit u : units) {
            if (u != null && u.isAlive()) {
                int x = u.getxCoordinate();
                int y = u.getyCoordinate();
                if ((x == start.getxCoordinate() && y == start.getyCoordinate())
                        || (x == target.getxCoordinate() && y == target.getyCoordinate())) {
                    continue;
                }
                blocked[x][y] = true;
            }
        }

        for (int i = 0; i < path.size(); i++) {
            Edge e = path.get(i);
            assertTrue(e.getX() >= 0 && e.getX() < WIDTH && e.getY() >= 0 && e.getY() < HEIGHT);
            assertFalse(blocked[e.getX()][e.getY()], "Path crosses living obstacle at " + e.getX() + "," + e.getY());
            if (i > 0) {
                Edge prev = path.get(i - 1);
                int step = Math.max(Math.abs(e.getX() - prev.getX()), Math.abs(e.getY() - prev.getY()));
                assertEquals(1, step, "Invalid non-adjacent step between consecutive edges");
            }
        }
    }

    private static int bfsDistance(Unit start, Unit target, List<Unit> units) {
        boolean[][] blocked = new boolean[WIDTH][HEIGHT];
        for (Unit u : units) {
            if (u != null && u.isAlive()) {
                int x = u.getxCoordinate();
                int y = u.getyCoordinate();
                if ((x == start.getxCoordinate() && y == start.getyCoordinate())
                        || (x == target.getxCoordinate() && y == target.getyCoordinate())) {
                    continue;
                }
                blocked[x][y] = true;
            }
        }
        int[][] dist = new int[WIDTH][HEIGHT];
        for (int[] row : dist) {
            Arrays.fill(row, -1);
        }
        Queue<int[]> q = new ArrayDeque<>();
        dist[start.getxCoordinate()][start.getyCoordinate()] = 0;
        q.add(new int[]{start.getxCoordinate(), start.getyCoordinate()});
        while (!q.isEmpty()) {
            int[] cur = q.poll();
            if (cur[0] == target.getxCoordinate() && cur[1] == target.getyCoordinate()) {
                return dist[cur[0]][cur[1]];
            }
            for (int d = 0; d < 8; d++) {
                int nx = cur[0] + DX[d];
                int ny = cur[1] + DY[d];
                if (nx >= 0 && nx < WIDTH && ny >= 0 && ny < HEIGHT && !blocked[nx][ny] && dist[nx][ny] == -1) {
                    dist[nx][ny] = dist[cur[0]][cur[1]] + 1;
                    q.add(new int[]{nx, ny});
                }
            }
        }
        return -1;
    }

    @Test
    void findsOptimalDiagonalPathAcrossEmptyBoard() {
        Unit start = unit("A 1", 0, 0, true);
        Unit target = unit("B 1", 26, 20, true);
        List<Unit> all = List.of(start, target);

        List<Edge> path = pathFinder.getTargetPath(start, target, all);
        assertValidPath(path, start, target, all);
        assertEquals(27, path.size());
    }

    @Test
    void routesAroundVerticalWallOfObstaclesAndPassesThroughDeadUnits() {
        Unit start = unit("A 1", 2, 10, true);
        Unit target = unit("B 1", 8, 10, true);
        List<Unit> units = new ArrayList<>();
        units.add(start);
        units.add(target);
        for (int y = 7; y <= 13; y++) {
            units.add(unit("W " + y, 5, y, true));
        }
        units.add(unit("Dead 1", 5, 6, false));

        List<Edge> path = pathFinder.getTargetPath(start, target, units);
        assertValidPath(path, start, target, units);
        assertEquals(bfsDistance(start, target, units) + 1, path.size());
    }

    @Test
    void returnsEmptyListWhenCompletelySurrounded() {
        Unit start = unit("A 1", 0, 0, true);
        Unit target = unit("B 1", 10, 10, true);
        List<Unit> units = new ArrayList<>();
        units.add(start);
        units.add(target);
        for (int d = 0; d < 8; d++) {
            units.add(unit("Wall " + d, 10 + DX[d], 10 + DY[d], true));
        }

        assertTrue(pathFinder.getTargetPath(start, target, units).isEmpty());
    }

    @Test
    void handlesSameCellNullAndOutOfBounds() {
        Unit start = unit("A 1", 5, 5, true);
        Unit same = unit("B 1", 5, 5, true);
        List<Edge> path = pathFinder.getTargetPath(start, same, List.of(start, same));
        assertEquals(1, path.size());
        assertEquals(5, path.get(0).getX());
        assertEquals(5, path.get(0).getY());

        assertTrue(pathFinder.getTargetPath(null, same, List.of()).isEmpty());
        assertTrue(pathFinder.getTargetPath(start, unit("Out 1", 27, 5, true), List.of()).isEmpty());
        assertTrue(pathFinder.getTargetPath(unit("Out 2", -1, 5, true), start, List.of()).isEmpty());
    }

    @Test
    void matchesReferenceBfsOptimalityOnRandomGrids() {
        Random rng = new Random(42L);
        for (int trial = 0; trial < 25; trial++) {
            Unit start = unit("S 1", 1, rng.nextInt(HEIGHT), true);
            Unit target = unit("T 1", 25, rng.nextInt(HEIGHT), true);
            List<Unit> units = new ArrayList<>();
            units.add(start);
            units.add(target);
            for (int x = 0; x < WIDTH; x++) {
                for (int y = 0; y < HEIGHT; y++) {
                    if ((x == start.getxCoordinate() && y == start.getyCoordinate())
                            || (x == target.getxCoordinate() && y == target.getyCoordinate())) {
                        continue;
                    }
                    if (rng.nextDouble() < 0.25) {
                        units.add(unit("O " + x + "_" + y, x, y, true));
                    }
                }
            }

            int expectedDist = bfsDistance(start, target, units);
            List<Edge> actualPath = pathFinder.getTargetPath(start, target, units);
            if (expectedDist == -1) {
                assertTrue(actualPath.isEmpty());
            } else {
                assertValidPath(actualPath, start, target, units);
                assertEquals(expectedDist + 1, actualPath.size());
            }
        }
    }
}
