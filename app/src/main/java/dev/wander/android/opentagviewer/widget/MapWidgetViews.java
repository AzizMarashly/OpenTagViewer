package dev.wander.android.opentagviewer.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

import dev.wander.android.opentagviewer.MapsActivity;
import dev.wander.android.opentagviewer.R;
import lombok.Builder;

/** Turns what was drawn and decided into what the home screen is given. */
@Builder
final class MapWidgetViews {
    private static final int IMMUTABLE =
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;

    private static final float STATUS_TEXT_DP = 12.5f;
    private static final float NAME_TEXT_DP = 13f;
    private static final float TIME_TEXT_DP = 11.5f;
    private static final float WIDE_NAME_TEXT_DP = 15f;
    private static final float WIDE_TIME_TEXT_DP = 13f;
    private static final float SINGLE_NAME_TEXT_DP = 17f;
    private static final float SINGLE_TIME_TEXT_DP = 13f;
    private static final float SINGLE_LARGE_NAME_TEXT_DP = 24f;
    private static final float SINGLE_LARGE_TIME_TEXT_DP = 16f;
    private static final int ICON_DP = 26;
    /** The rows have fixed heights, so larger system text is followed only this far. */
    private static final float LARGEST_TEXT = 1.25f;

    @NonNull
    private final Context context;
    private final int widgetId;
    @NonNull
    private final WidgetTexts texts;
    @NonNull
    private final WidgetPlan plan;
    /** One look, or a light and a dark one between which the home screen chooses. */
    @NonNull
    private final List<MapLook> looks;
    /** One for each look, or null to show no picture at all. */
    @Nullable
    private final List<Bitmap> pictures;
    @NonNull
    private final List<TagOnMap> tags;
    @NonNull
    private final String status;
    private final long now;

    RemoteViews build() {
        final RemoteViews views = this.empty();
        this.addPictures(views);
        this.addStatus(views, this.status);
        this.addLegend(views);
        this.addButtons(views);
        return views;
    }

    private boolean followsSystem() {
        return this.looks.size() > 1;
    }

    private RemoteViews empty() {
        final int layout;
        if (this.plan.isBeside()) {
            layout = this.followsSystem()
                    ? R.layout.widget_map_beside_system : R.layout.widget_map_beside_fixed;
        } else {
            layout = this.followsSystem() ? R.layout.widget_map_system : R.layout.widget_map_fixed;
        }
        return new RemoteViews(this.context.getPackageName(), layout);
    }

    private void addPictures(final RemoteViews views) {
        if (!this.followsSystem()) {
            this.useFixedColours(views);
        }
        if (this.pictures == null) {
            // Said and not left out: the launcher keeps the picture it has until told otherwise.
            views.setImageViewResource(
                    R.id.map_widget_picture_day, android.R.color.transparent);
            views.setImageViewResource(
                    R.id.map_widget_picture_night, android.R.color.transparent);
        } else {
            views.setImageViewBitmap(R.id.map_widget_picture_day, this.pictures.get(0));
            if (this.followsSystem()) {
                views.setImageViewBitmap(R.id.map_widget_picture_night, this.pictures.get(1));
            }
        }
        views.setOnClickPendingIntent(R.id.map_widget_map, this.openMap(null));
    }

    private void useFixedColours(final RemoteViews views) {
        final boolean dark = this.looks.get(0).isDark();
        views.setViewVisibility(R.id.map_widget_picture_day, View.VISIBLE);
        views.setViewVisibility(R.id.map_widget_picture_night, View.GONE);
        views.setInt(R.id.map_widget_panel, "setBackgroundColor", this.context.getColor(dark
                ? R.color.map_widget_panel_dark : R.color.map_widget_panel_light));
        views.setTextColor(R.id.map_widget_status, faintColour(this.context, dark));
        views.setInt(R.id.map_widget_buttons, "setBackgroundResource", dark
                ? R.drawable.map_widget_button_dark : R.drawable.map_widget_button_light);
        // A background brings its inset along as padding, and the buttons would push it wider.
        views.setViewPadding(R.id.map_widget_buttons, 0, 0, 0, 0);
        for (final int button : new int[]{R.id.map_widget_refresh, R.id.map_widget_settings}) {
            views.setInt(button, "setColorFilter", this.context.getColor(dark
                    ? R.color.map_widget_accent_dark : R.color.map_widget_accent_light));
        }
    }

    private static int textColour(final Context context, final boolean dark) {
        return context.getColor(dark ? R.color.map_widget_text_dark : R.color.map_widget_text_light);
    }

    private static int faintColour(final Context context, final boolean dark) {
        return context.getColor(dark
                ? R.color.map_widget_faint_dark : R.color.map_widget_faint_light);
    }

    private void addStatus(final RemoteViews views, final String text) {
        views.setTextViewText(R.id.map_widget_status, text);
        this.setTextSize(views, R.id.map_widget_status, STATUS_TEXT_DP);
        views.setContentDescription(R.id.map_widget_map,
                this.texts.of(R.string.map_widget_map_described, text));
    }

    private void setTextSize(final RemoteViews views, final int id, final float dp) {
        final float scale = Math.min(
                LARGEST_TEXT, this.context.getResources().getConfiguration().fontScale);
        views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, dp * scale);
    }

    private void addLegend(final RemoteViews views) {
        // The launcher reuses the widget it already has, rows included.
        views.removeAllViews(R.id.map_widget_legend);
        views.setViewVisibility(R.id.map_widget_legend,
                this.plan.getRows() == 0 ? View.GONE : View.VISIBLE);
        for (int row = 0; row < this.plan.getRows(); row++) {
            final RemoteViews line = new RemoteViews(
                    this.context.getPackageName(), this.rowLayout());
            for (int column = 0; column < this.plan.getColumns(); column++) {
                line.addView(R.id.map_widget_legend_row,
                        this.entry(row * this.plan.getColumns() + column));
            }
            views.addView(R.id.map_widget_legend, line);
        }
    }

    /** Each is as high as {@link WidgetPlan} says. */
    private int rowLayout() {
        if (this.plan.isSingle()) {
            return this.isLarge()
                    ? R.layout.widget_map_row_single_large : R.layout.widget_map_row_single;
        }
        return this.plan.isBeside()
                ? R.layout.widget_map_row_beside : R.layout.widget_map_legend_row;
    }

    private int entryLayout() {
        if (this.plan.isSingle()) {
            return R.layout.widget_map_entry_single;
        }
        return this.plan.isWide()
                ? R.layout.widget_map_entry_wide : R.layout.widget_map_legend_entry;
    }

    private boolean isLarge() {
        return this.plan.getEntryDp() == WidgetPlan.SINGLE_LARGE_DP;
    }

    private RemoteViews entry(final int place) {
        final RemoteViews entry = new RemoteViews(
                this.context.getPackageName(), this.entryLayout());
        if (!this.followsSystem()) {
            this.useFixedColoursInEntry(entry);
        }
        if (this.plan.isWide()) {
            entry.setViewVisibility(R.id.map_widget_entry_line,
                    place == 0 ? View.INVISIBLE : View.VISIBLE);
        }
        this.setEntryTextSizes(entry);

        if (place < this.plan.getNamed()) {
            this.describe(entry, this.tags.get(place));
        } else if (place == this.plan.getNamed() && this.plan.getMore() > 0) {
            entry.setViewVisibility(R.id.map_widget_entry_dots, View.INVISIBLE);
            entry.setTextViewText(R.id.map_widget_entry_name,
                    this.texts.of(R.string.map_widget_more_tags, this.plan.getMore()));
            entry.setViewVisibility(R.id.map_widget_entry_time, View.GONE);
            entry.setOnClickPendingIntent(R.id.map_widget_entry, this.openMap(null));
        } else {
            entry.setViewVisibility(R.id.map_widget_entry, View.INVISIBLE);
        }
        return entry;
    }

    private void useFixedColoursInEntry(final RemoteViews entry) {
        final boolean dark = this.looks.get(0).isDark();
        entry.setTextColor(R.id.map_widget_entry_name, textColour(this.context, dark));
        entry.setTextColor(R.id.map_widget_entry_time, this.plan.isSingle()
                ? textColour(this.context, dark) : faintColour(this.context, dark));
        if (!this.plan.isSingle()) {
            entry.setViewVisibility(R.id.map_widget_entry_dot_day, View.VISIBLE);
            entry.setViewVisibility(R.id.map_widget_entry_dot_night, View.GONE);
        }
        if (this.plan.isWide()) {
            entry.setInt(R.id.map_widget_entry_line, "setBackgroundColor", this.context.getColor(
                    dark ? R.color.map_widget_line_dark : R.color.map_widget_line_light));
        }
    }

    private void setEntryTextSizes(final RemoteViews entry) {
        final float name;
        final float time;
        if (this.plan.isSingle()) {
            name = this.isLarge() ? SINGLE_LARGE_NAME_TEXT_DP : SINGLE_NAME_TEXT_DP;
            time = this.isLarge() ? SINGLE_LARGE_TIME_TEXT_DP : SINGLE_TIME_TEXT_DP;
        } else if (this.plan.isWide() && !this.plan.isBeside()) {
            name = WIDE_NAME_TEXT_DP;
            time = WIDE_TIME_TEXT_DP;
        } else {
            name = NAME_TEXT_DP;
            time = TIME_TEXT_DP;
        }
        this.setTextSize(entry, R.id.map_widget_entry_name, name);
        this.setTextSize(entry, R.id.map_widget_entry_time, time);
    }

    private void describe(final RemoteViews entry, final TagOnMap tag) {
        entry.setTextViewText(R.id.map_widget_entry_name, tag.getName());
        entry.setTextViewText(R.id.map_widget_entry_time, tag.getNewest() == null
                ? this.texts.of(R.string.map_widget_no_positions)
                : this.texts.time(tag.getNewest().getTime(), this.now));
        if (!this.plan.isSingle()) {
            entry.setImageViewBitmap(R.id.map_widget_entry_dot_day, this.icon(tag, 0));
            if (this.followsSystem()) {
                entry.setImageViewBitmap(R.id.map_widget_entry_dot_night, this.icon(tag, 1));
            }
        }
        entry.setOnClickPendingIntent(R.id.map_widget_entry, this.openMap(tag.getBeaconId()));
    }

    private Bitmap icon(final TagOnMap tag, final int look) {
        return MapPicture.badge(tag, this.looks.get(look), Math.round(ICON_DP
                * this.context.getResources().getDisplayMetrics().density));
    }

    private void addButtons(final RemoteViews views) {
        views.setOnClickPendingIntent(R.id.map_widget_refresh, PendingIntent.getBroadcast(
                this.context, 0, MapWidgetProvider.refreshIntent(this.context, this.widgetId),
                IMMUTABLE));
        views.setOnClickPendingIntent(R.id.map_widget_settings, PendingIntent.getActivity(
                this.context, 0, new Intent(this.context, MapWidgetSettingsActivity.class)
                        .setData(address("settings", String.valueOf(this.widgetId)))
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, this.widgetId)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP),
                IMMUTABLE));
    }

    /**
     * The map, on one tag or as it is.
     *
     * <p>Never the history screen. In a process where the map has not restored the account yet, it
     * marks days as fetched without having asked Apple, and those days then stay empty.
     */
    private PendingIntent openMap(@Nullable final String beaconId) {
        final Intent open = new Intent(this.context, MapsActivity.class)
                .setData(address("map", beaconId == null ? "" : beaconId))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (beaconId != null) {
            open.putExtra(MapsActivity.EXTRA_BEACON_ID, beaconId);
        }
        return PendingIntent.getActivity(this.context, 0, open, IMMUTABLE);
    }

    /**
     * Never opened by anybody. Two pending intents that differ only in their extras are the same
     * one to Android, so each gets an address of its own.
     */
    static Uri address(final String kind, final String id) {
        return new Uri.Builder().scheme("opentagviewer-widget").authority(kind)
                .appendPath(id).build();
    }
}
