package tv.dumbtv.home;

/** Distributes fixed-size grid columns within the section's existing padding. */
final class GridGeometry {
    private GridGeometry() { }

    /**
     * Keep the outer edges aligned with the title. A row with fewer tiles than columns keeps the
     * columns of a full row, so a short section lines up with the one above it.
     */
    static int columnLeft(int availableWidth, int childWidth, int gap, int columns, int column) {
        if (columns <= 1) return 0;
        int usedWidth = columns * childWidth + (columns - 1) * gap;
        int extra = Math.max(0, availableWidth - usedWidth);
        int spaces = columns - 1;
        return column * (childWidth + gap) + (extra * column + spaces / 2) / spaces;
    }

    /**
     * The top shelf's art size: the largest that fits the box and keeps the aspect ratio, but
     * never past twice the art's own size, so a small TV banner stays sharp. {0, 0} for no art.
     */
    static int[] fit(int artW, int artH, int boxW, int boxH) {
        if (artW <= 0 || artH <= 0 || boxW <= 0 || boxH <= 0) return new int[] {0, 0};
        long w = Math.min(2L * artW, Math.min(boxW, (long) artW * boxH / artH));
        return new int[] {(int) w, (int) Math.min(boxH, Math.round((double) w * artH / artW))};
    }

    /**
     * The top shelf's next height: shrink it by what the apps row runs past the screen bottom
     * (overflow), or grow it into spare room (negative overflow), within min and max. The page
     * then never has to scroll to show an app, so the shelf stays on screen.
     */
    static int shelfHeight(int current, int overflow, int min, int max) {
        return Math.max(min, Math.min(max, current - overflow));
    }

    /**
     * Where art of artW x artH goes in a box, as {left, top, right, bottom}, never stretched:
     * art within 12% of the box's shape fills it, centre-cropped (a TV banner on a 16:9 card);
     * any other shape fits inside, centred. Art without a size fills the box.
     */
    static int[] artRect(int artW, int artH, int boxW, int boxH) {
        if (artW <= 0 || artH <= 0 || boxW <= 0 || boxH <= 0) return new int[] {0, 0, boxW, boxH};
        float sx = boxW / (float) artW, sy = boxH / (float) artH;
        float near = sx / sy;
        float scale = near > 0.88f && near < 1f / 0.88f ? Math.max(sx, sy) : Math.min(sx, sy);
        int w = Math.round(artW * scale), h = Math.round(artH * scale);
        int left = (boxW - w) / 2, top = (boxH - h) / 2;
        return new int[] {left, top, left + w, top + h};
    }
}
