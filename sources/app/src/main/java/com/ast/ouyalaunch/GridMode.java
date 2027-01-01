package com.ast.ouyalaunch;

import android.content.res.Resources;

/** One selectable tile raster, in the order of the settings page. Every size is a fixed pixel size; all modes keep the 16:9 tile format. */
enum GridMode {
    /** The original 3 x 3 view: 3 * (440 + 40) by 3 * (248 + 40) pixels. */
    LARGE("3x3", 3, R.string.tile_view_large, R.dimen.tile_width_px, R.dimen.tile_height_px,
            R.dimen.grid_spacing_px, R.dimen.title_bar_height_px, R.dimen.tile_title_size,
            R.dimen.tab_side_padding_px, false),
    /** Small tiles (75 %) in three columns and four rows, centred with wide side margins. */
    TALL("3x4", 3, R.string.tile_view_tall, R.dimen.compact_tile_width_px,
            R.dimen.compact_tile_height_px, R.dimen.compact_grid_spacing_px,
            R.dimen.compact_title_bar_height_px, R.dimen.compact_tile_title_size,
            R.dimen.narrow_tab_side_padding_px, false),
    /** The large tiles in four columns with narrow gaps: 4 * (440 + 24) = 1856 pixels wide. */
    WIDE("4x3", 4, R.string.tile_view_wide, R.dimen.tile_width_px, R.dimen.tile_height_px,
            R.dimen.wide_grid_spacing_px, R.dimen.title_bar_height_px, R.dimen.tile_title_size,
            R.dimen.tab_side_padding_px, true),
    /** 4 x 4 small tiles. They fill exactly the same 1440 x 864 pixels as the 3 x 3 view. */
    COMPACT("4x4", 4, R.string.tile_view_compact, R.dimen.compact_tile_width_px,
            R.dimen.compact_tile_height_px, R.dimen.compact_grid_spacing_px,
            R.dimen.compact_title_bar_height_px, R.dimen.compact_tile_title_size,
            R.dimen.tab_side_padding_px, false);

    /** Columns x rows at 1080p. Stable value in design.json; never rename it. */
    final String key;
    final int columns;
    final int label;
    /** No room is left beside the tiles for the button help in the lower left corner. */
    final boolean coversHelp;
    private final int tileWidth, tileHeight, spacing, titleBarHeight, titleSize, tabPadding;

    GridMode(String key, int columns, int label, int tileWidth, int tileHeight, int spacing,
            int titleBarHeight, int titleSize, int tabPadding, boolean coversHelp) {
        this.key = key;
        this.columns = columns;
        this.label = label;
        this.tileWidth = tileWidth;
        this.tileHeight = tileHeight;
        this.spacing = spacing;
        this.titleBarHeight = titleBarHeight;
        this.titleSize = titleSize;
        this.tabPadding = tabPadding;
        this.coversHelp = coversHelp;
    }

    int tileWidth(Resources resources) { return resources.getDimensionPixelSize(tileWidth); }
    int tileHeight(Resources resources) { return resources.getDimensionPixelSize(tileHeight); }
    int spacing(Resources resources) { return resources.getDimensionPixelSize(spacing); }
    int titleBarHeight(Resources resources) { return resources.getDimensionPixelSize(titleBarHeight); }
    float titleSize(Resources resources) { return resources.getDimension(titleSize); }
    /** The genre tabs are exactly as wide as the tile row; a narrow row needs narrow tabs. */
    int tabPadding(Resources resources) { return resources.getDimensionPixelSize(tabPadding); }
    int rowHeight(Resources resources) { return tileHeight(resources) + spacing(resources); }

    static GridMode fromKey(String key) {
        for (GridMode mode : values()) if (mode.key.equals(key)) return mode;
        return LARGE;
    }
}
