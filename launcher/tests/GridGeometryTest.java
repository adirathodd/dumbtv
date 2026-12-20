package tv.dumbtv.home;

/** Run with javac/java; no Android runtime is needed. */
public final class GridGeometryTest {
    private static void equal(int expected, int actual) {
        if (expected != actual) throw new AssertionError("expected " + expected + ", got " + actual);
    }

    private static void check(boolean ok, String name) {
        if (!ok) throw new AssertionError(name);
    }

    public static void main(String[] args) {
        // 1920 px display, 112 px title padding on each side, four 360 px tiles.
        equal(0, GridGeometry.columnLeft(1696, 360, 36, 4, 0));
        equal(445, GridGeometry.columnLeft(1696, 360, 36, 4, 1));
        equal(891, GridGeometry.columnLeft(1696, 360, 36, 4, 2));
        equal(1696, GridGeometry.columnLeft(1696, 360, 36, 4, 3) + 360);
        // A single column starts at the left edge.
        equal(0, GridGeometry.columnLeft(280, 360, 36, 1, 0));
        // When the columns fit exactly, keep the existing minimum spacing.
        equal(396, GridGeometry.columnLeft(1548, 360, 36, 4, 1));
        equal(1548, GridGeometry.columnLeft(1548, 360, 36, 4, 3) + 360);
        // Pixel remainders belong between columns and never add an outer gutter.
        equal(1697, GridGeometry.columnLeft(1697, 360, 36, 4, 3) + 360);
        // Other tile sizes use the same section edges.
        equal(1696, GridGeometry.columnLeft(1696, 288, 36, 5, 4) + 288);
        equal(1696, GridGeometry.columnLeft(1696, 448, 36, 3, 2) + 448);
        check(java.util.Arrays.equals(GridGeometry.fit(320, 180, 900, 500), new int[] {640, 360}), "shelf banner capped at 2x");
        check(java.util.Arrays.equals(GridGeometry.fit(1280, 720, 900, 500), new int[] {888, 500}), "big art fits the box height");
        check(java.util.Arrays.equals(GridGeometry.fit(192, 192, 900, 500), new int[] {384, 384}), "square icon capped at 2x");
        check(java.util.Arrays.equals(GridGeometry.fit(0, 180, 900, 500), new int[] {0, 0}), "missing art draws nothing");
        // shelfHeight(current, overflow, min, max): shrink by what the apps row overflows, grow back when there is room.
        equal(340, GridGeometry.shelfHeight(380, 40, 300, 540));
        equal(300, GridGeometry.shelfHeight(380, 200, 300, 540));
        equal(540, GridGeometry.shelfHeight(380, -400, 300, 540));
        equal(380, GridGeometry.shelfHeight(380, 0, 300, 540));
        // artRect(artW, artH, boxW, boxH): never stretched. Close to the box's shape: fills it, centre-cropped.
        check(java.util.Arrays.equals(GridGeometry.artRect(320, 180, 288, 162), new int[] {0, 0, 288, 162}), "16:9 banner fills a 16:9 card");
        check(java.util.Arrays.equals(GridGeometry.artRect(300, 180, 288, 162), new int[] {0, -5, 288, 168}), "nearly 16:9 fills, cropped top and bottom");
        // A different shape fits inside, centred, at its own proportions.
        check(java.util.Arrays.equals(GridGeometry.artRect(200, 200, 288, 162), new int[] {63, 0, 225, 162}), "square banner fits, not stretched wide");
        check(java.util.Arrays.equals(GridGeometry.artRect(400, 100, 288, 162), new int[] {0, 45, 288, 117}), "very wide art fits, not squashed");
        check(java.util.Arrays.equals(GridGeometry.artRect(-1, -1, 288, 162), new int[] {0, 0, 288, 162}), "art without a size fills the box");
        System.out.println("GridGeometryTest passed");
    }
}
