package dev.wander.android.opentagviewer.widget;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * What fits in a widget of a given size, and where.
 *
 * <p>The map on top, below it the status line, below that as many tags as there is room for. A wide
 * and low widget has them beside the map instead, where there is more height for them. One tag alone
 * has its name written large.
 *
 * <p>The sizes are fixed in {@code widget_map_*.xml}, and repeated here because the picture has
 * to be drawn before the launcher lays anything out.
 */
@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
final class WidgetPlan {
    static final int STATUS_DP = 26;
    static final int ENTRY_DP = 40;
    static final int BESIDE_ENTRY_DP = 32;
    static final int SINGLE_DP = 46;
    static final int SINGLE_LARGE_DP = 62;
    /** The panel beside the map. */
    static final int BESIDE_DP = 166;
    private static final int BESIDE_PADDING_DP = 12;
    private static final int LEGEND_PADDING_DP = 4;
    /** Narrower than this and a name is cut to a few letters. */
    private static final int ENTRY_WIDTH_DP = 120;
    /** Name and time on one line need this much. */
    private static final int WIDE_ENTRY_DP = 200;
    private static final int MOST_COLUMNS = 3;
    /** The map stays at least this high, and never less than half of the widget. */
    private static final int LEAST_MAP_DP = 90;
    /** From here on, and this much wider than high, the tags go beside the map. */
    private static final int BESIDE_FROM_DP = 300;
    private static final float BESIDE_SHAPE = 1.3f;
    private static final int ROOMY_DP = 150;

    private final int widthDp;
    private final int heightDp;
    /** Whether the tags are beside the map and not below it. */
    private final boolean beside;
    private final int columns;
    private final int rows;
    private final int entryDp;
    /** How many tags are named. */
    private final int named;
    /** How many are only counted, in the last place: "+3". */
    private final int more;
    /** Whether the only tag there is has its name written large. */
    private final boolean single;

    static WidgetPlan of(final int widthDp, final int heightDp, final int tags) {
        if (tags > 0 && widthDp >= BESIDE_FROM_DP && widthDp >= heightDp * BESIDE_SHAPE) {
            final int room = heightDp - STATUS_DP - LEGEND_PADDING_DP - BESIDE_PADDING_DP;
            final WidgetPlan beside = tags == 1
                    ? single(widthDp, heightDp, true, heightDp >= ROOMY_DP, room)
                    : list(widthDp, heightDp, true, 1, BESIDE_ENTRY_DP, tags, room);
            if (beside.rows > 0) {
                return beside;
            }
        }

        final int spare = heightDp - STATUS_DP - LEGEND_PADDING_DP
                - Math.max(LEAST_MAP_DP, heightDp / 2);
        if (tags == 1) {
            return single(widthDp, heightDp, false,
                    heightDp >= 2 * ROOMY_DP && widthDp >= WIDE_ENTRY_DP, spare);
        }
        // A line for each, as long as all of them have one. More would fit side by side.
        final int columns = widthDp >= WIDE_ENTRY_DP && tags <= spare / ENTRY_DP ? 1
                : Math.max(1, Math.min(MOST_COLUMNS, widthDp / ENTRY_WIDTH_DP));
        return list(widthDp, heightDp, false, columns, ENTRY_DP, tags, spare);
    }

    private static WidgetPlan single(final int widthDp, final int heightDp, final boolean beside,
                                     final boolean large, final int spare) {
        final int entry = large ? SINGLE_LARGE_DP : SINGLE_DP;
        final int rows = spare >= entry ? 1 : 0;
        return new WidgetPlan(widthDp, heightDp, beside, 1, rows, entry, rows, 0, true);
    }

    private static WidgetPlan list(final int widthDp, final int heightDp, final boolean beside,
                                   final int columns, final int entry, final int tags,
                                   final int spare) {
        final int rowsWanted = (tags + columns - 1) / columns;
        final int fitting = Math.max(0, Math.min(rowsWanted, spare / entry));
        // One place for several tags would only say "+5". The map has more use for the height.
        final int rows = fitting * columns < 2 ? 0 : fitting;
        final int places = rows * columns;
        final int named = tags <= places ? tags : Math.max(0, places - 1);
        return new WidgetPlan(widthDp, heightDp, beside, columns, rows, entry, named,
                rows == 0 ? 0 : tags - named, false);
    }

    /** Whether a tag has a line of its own, with the time at its end. */
    boolean isWide() {
        return !this.single && this.columns == 1
                && (this.beside || this.widthDp >= WIDE_ENTRY_DP);
    }

    int mapWidthDp() {
        return this.beside ? this.widthDp - BESIDE_DP : this.widthDp;
    }

    int mapHeightDp() {
        if (this.beside) {
            return this.heightDp;
        }
        final int legend = this.rows == 0 ? 0 : this.rows * this.entryDp + LEGEND_PADDING_DP;
        return Math.max(1, this.heightDp - STATUS_DP - legend);
    }
}
