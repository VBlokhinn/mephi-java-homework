package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {
    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;
    private static final int[] DX = {-1, -1, -1, 0, 0, 1, 1, 1};
    private static final int[] DY = {-1, 0, 1, -1, 1, -1, 0, 1};

    private static final class Node {
        final int x;
        final int y;
        final int g;
        final int f;
        final int h;

        Node(int x, int y, int g, int f, int h) {
            this.x = x;
            this.y = y;
            this.g = g;
            this.f = f;
            this.h = h;
        }
    }

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        if (attackUnit == null || targetUnit == null) {
            return Collections.emptyList();
        }

        int startX = attackUnit.getxCoordinate();
        int startY = attackUnit.getyCoordinate();
        int targetX = targetUnit.getxCoordinate();
        int targetY = targetUnit.getyCoordinate();

        if (!isInside(startX, startY) || !isInside(targetX, targetY)) {
            return Collections.emptyList();
        }

        if (startX == targetX && startY == targetY) {
            return List.of(new Edge(startX, startY));
        }

        boolean[][] blocked = new boolean[WIDTH][HEIGHT];
        if (existingUnitList != null) {
            for (Unit unit : existingUnitList) {
                if (unit == null || !unit.isAlive()) {
                    continue;
                }
                int x = unit.getxCoordinate();
                int y = unit.getyCoordinate();
                if (!isInside(x, y)) {
                    continue;
                }
                if ((x == startX && y == startY) || (x == targetX && y == targetY)) {
                    continue;
                }
                blocked[x][y] = true;
            }
        }

        int[][] gScore = new int[WIDTH][HEIGHT];
        int[][] parentX = new int[WIDTH][HEIGHT];
        int[][] parentY = new int[WIDTH][HEIGHT];
        boolean[][] closed = new boolean[WIDTH][HEIGHT];

        for (int x = 0; x < WIDTH; x++) {
            Arrays.fill(gScore[x], Integer.MAX_VALUE);
            Arrays.fill(parentX[x], -1);
            Arrays.fill(parentY[x], -1);
        }

        PriorityQueue<Node> openSet = new PriorityQueue<>(
                Comparator.<Node>comparingInt(n -> n.f).thenComparingInt(n -> n.h)
        );

        int startH = chebyshev(startX, startY, targetX, targetY);
        gScore[startX][startY] = 0;
        openSet.offer(new Node(startX, startY, 0, startH, startH));

        while (!openSet.isEmpty()) {
            Node current = openSet.poll();
            if (closed[current.x][current.y] || current.g > gScore[current.x][current.y]) {
                continue;
            }

            if (current.x == targetX && current.y == targetY) {
                return reconstructPath(parentX, parentY, startX, startY, targetX, targetY);
            }

            closed[current.x][current.y] = true;

            for (int dir = 0; dir < DX.length; dir++) {
                int nx = current.x + DX[dir];
                int ny = current.y + DY[dir];
                if (!isInside(nx, ny) || blocked[nx][ny] || closed[nx][ny]) {
                    continue;
                }

                int tentativeG = current.g + 1;
                if (tentativeG < gScore[nx][ny]) {
                    gScore[nx][ny] = tentativeG;
                    parentX[nx][ny] = current.x;
                    parentY[nx][ny] = current.y;
                    int h = chebyshev(nx, ny, targetX, targetY);
                    openSet.offer(new Node(nx, ny, tentativeG, tentativeG + h, h));
                }
            }
        }

        return Collections.emptyList();
    }

    private static boolean isInside(int x, int y) {
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT;
    }

    private static int chebyshev(int x1, int y1, int x2, int y2) {
        return Math.max(Math.abs(x1 - x2), Math.abs(y1 - y2));
    }

    private static List<Edge> reconstructPath(
            int[][] parentX,
            int[][] parentY,
            int startX,
            int startY,
            int targetX,
            int targetY
    ) {
        List<Edge> path = new ArrayList<>();
        int cx = targetX;
        int cy = targetY;
        while (cx != -1 && cy != -1) {
            path.add(new Edge(cx, cy));
            if (cx == startX && cy == startY) {
                break;
            }
            int px = parentX[cx][cy];
            int py = parentY[cx][cy];
            cx = px;
            cy = py;
        }
        Collections.reverse(path);
        return path;
    }
}
