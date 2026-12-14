package dev.deutschquest.rogue;

/**
 * Where the next building of a gallery goes: left to right in rows, a new row when the next one would be wider than the row allows, a gap between buildings and room for
 * the name below each row. Coordinates are relative to the gallery's corner. No Minecraft classes, so it can be tested.
 */
final class GalleryPacker {
    final int rowWidth;
    final int gap;
    final int labelRoom;
    /** The cursor: where the next building's corner goes, and how deep the current row is so far. */
    int cx;
    int rowZ;
    int rowDepth;

    GalleryPacker(int rowWidth, int gap, int labelRoom) {
        this.rowWidth = rowWidth;
        this.gap = gap;
        this.labelRoom = labelRoom;
    }

    /** A new row (if the current one has anything in it). */
    void newRow() {
        if (cx > 0 || rowDepth > 0) {
            cx = 0;
            rowZ += rowDepth + gap + labelRoom;
            rowDepth = 0;
        }
    }

    /** Starts a new row if a building of this width no longer fits the current one. */
    void fit(int width) {
        if (cx > 0 && cx + width > rowWidth) {
            newRow();
        }
    }

    /** Reserves room for a building of known size and returns its corner {x, z}. */
    int[] reserve(int width, int depth) {
        fit(width);
        int[] at = {cx, rowZ};
        cx += width + gap;
        rowDepth = Math.max(rowDepth, depth);
        return at;
    }

    /** After a building of unknown size was placed: its real far corner (relative), so that the cursor moves past it. */
    void used(int maxX, int maxZ) {
        cx = Math.max(cx, maxX + 1 + gap);
        rowDepth = Math.max(rowDepth, maxZ - rowZ + 1);
    }
}
