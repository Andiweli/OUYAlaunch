package com.ast.ouyalaunch;

import android.content.Context;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.RadioButton;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.LooperMode;
import org.robolectric.shadows.ShadowDialog;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import static org.junit.Assert.*;

/** Version 2.0: header zones, settings pages, selectable tile views and Wobbly Grid-Tile. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = {16, 28}, qualifiers = "w1920dp-h1080dp-land-mdpi")
@LooperMode(LooperMode.Mode.PAUSED)
public class DesignRegressionTest {
    private Context context;

    @Before public void setUp() {
        context = RuntimeEnvironment.getApplication();
        org.robolectric.shadows.ShadowChoreographer.setPaused(true);
        org.robolectric.shadows.ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(16));
    }

    @Test public void missingDesignKeepsTheOldLookAndChoicesPersist() throws Exception {
        DesignSettings first = DesignSettings.load(context);
        assertSame(GridMode.LARGE, first.gridMode);
        assertFalse(first.wobblyTiles);
        assertFalse(first.zoomTiles);
        assertTrue("The help was part of the old backdrop", first.showHelp);
        assertNull(first.activeBackground());
        new DesignSettings(GridMode.TALL, false, true, false, true, "background_12.jpg", "Urlaub.png").save(context);
        DesignSettings full = DesignSettings.load(context);
        assertTrue(full.zoomTiles);
        assertFalse(full.showHelp);
        assertEquals("background_12.jpg", full.activeBackground());
        assertEquals("Urlaub.png", full.backgroundName);
        // A picture stays known while it is switched off; foreign paths are never accepted.
        assertNull(new DesignSettings(GridMode.TALL, false, true, false, false, "background_12.jpg", "x").activeBackground());
        assertNull(new DesignSettings(GridMode.TALL, false, true, false, true, "../apps.json", "x").activeBackground());
        for (GridMode mode : GridMode.values()) {
            new DesignSettings(mode, true).save(context);
            assertSame(mode, DesignSettings.load(context).gridMode);
            assertTrue(DesignSettings.load(context).wobblyTiles);
        }
    }

    @Test public void unknownTileViewFallsBackAndBrokenFileIsNotOverwritten() throws Exception {
        write("{\"tileView\":\"9x9\",\"wobblyTiles\":true}");
        assertSame(GridMode.LARGE, DesignSettings.load(context).gridMode);
        assertTrue(DesignSettings.load(context).wobblyTiles);
        write("{broken");
        assertSame(GridMode.LARGE, DesignSettings.load(context).gridMode);
        assertFalse(DesignSettings.load(context).wobblyTiles);
        assertEquals(7L, new File(context.getFilesDir(), "design.json").length());
    }

    @Test public void swayStaysGentleAndDiffersBetweenNeighbours() {
        float[] a = new float[3], b = new float[3];
        float strongest = 0f, difference = 0f;
        for (int tile = 0; tile < 48; tile++) for (float time = 0f; time < 60f; time += .05f) {
            TileSway.at(time, tile % 4, tile / 4, tile, a);
            TileSway.at(time, (tile + 1) % 4, (tile + 1) / 4, tile + 1, b);
            assertTrue(Math.abs(a[0]) <= TileSway.MAX_YAW && Math.abs(a[1]) <= TileSway.MAX_PITCH
                    && Math.abs(a[2]) <= TileSway.MAX_ROLL);
            strongest = Math.max(strongest, Math.abs(a[0]));
            difference = Math.max(difference, Math.abs(a[0] - b[0]));
            TileSway.at(time + 1 / 60f, tile % 4, tile / 4, tile, b);
            assertTrue("No visible jump between two frames", Math.abs(a[0] - b[0]) < .25f);
        }
        assertTrue(strongest > TileSway.MAX_YAW * .7f);
        assertTrue(difference > TileSway.MAX_YAW * .7f);
        assertEquals(0f, TileSway.easeIn(0f), 0f);
        assertEquals(1f, TileSway.easeIn(TileSway.EASE_IN_SECONDS), 0f);
        assertEquals(1f, TileSway.easeIn(99f), 0f);
    }

    @Test public void ouyaButtonHasNoFunctionAndTriggersReachTheirOwnHeaderSide() throws Exception {
        ActivityController<MainActivity> owner = start(DesignSettings.defaults());
        MainActivity activity = owner.get();
        try {
            for (int key : new int[] {KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_BUTTON_MODE, KeyEvent.KEYCODE_HOME}) {
                assertTrue(activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key)));
                assertTrue(activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key)));
                frames(activity, 2);
                assertNull(ShadowDialog.getLatestDialog());
                assertEquals("TILES", zone(activity));
            }
            press(activity, KeyEvent.KEYCODE_BUTTON_L2);
            assertEquals("LOGO", zone(activity));
            press(activity, KeyEvent.KEYCODE_BUTTON_R1);
            assertEquals("The logo is alone on its side", "LOGO", zone(activity));
            assertEquals(0, field(activity, "currentTab"));
            press(activity, KeyEvent.KEYCODE_BUTTON_R2);
            assertEquals("SYSTEM", zone(activity));
            assertEquals(0, field(activity, "headerActionIndex"));
            for (int expected : new int[] {1, 2, 2}) {
                press(activity, KeyEvent.KEYCODE_BUTTON_R1);
                assertEquals(expected, field(activity, "headerActionIndex"));
            }
            for (int expected : new int[] {1, 0, 0}) {
                press(activity, KeyEvent.KEYCODE_BUTTON_L1);
                assertEquals("R2 never leads to the logo", expected, field(activity, "headerActionIndex"));
                assertEquals("SYSTEM", zone(activity));
            }
            press(activity, KeyEvent.KEYCODE_BUTTON_R2);
            assertEquals("TILES", zone(activity));
            press(activity, KeyEvent.KEYCODE_BUTTON_L2);
            press(activity, KeyEvent.KEYCODE_BUTTON_L2);
            assertEquals("TILES", zone(activity));
            // Both triggers together still rescan and never move the cursor.
            activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_L2));
            activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_R2));
            assertEquals(true, field(activity, "scanInProgress"));
            assertEquals("TILES", zone(activity));
        } finally { owner.pause().stop().destroy(); }
    }

    @Test public void settingsPagesSwitchWithShouldersAndSaveTheDesign() throws Exception {
        ActivityController<MainActivity> owner = start(DesignSettings.defaults());
        MainActivity activity = owner.get();
        try {
            AlertDialog dialog = openSettings(activity);
            View favorites = dialog.findViewById(0x00f10000);
            assertTrue(favorites.isShown());
            RadioButton compact = dialog.findViewById(CategoryDialog.TILE_VIEW_ID + GridMode.COMPACT.ordinal());
            CheckBox wobbly = dialog.findViewById(CategoryDialog.WOBBLY_ID);
            assertFalse(compact.isShown());
            press(dialog, KeyEvent.KEYCODE_BUTTON_L1);
            assertTrue("No wrapping at the first page", favorites.isShown());
            press(dialog, KeyEvent.KEYCODE_BUTTON_R1);
            assertFalse(favorites.isShown());
            assertTrue(compact.isShown());
            assertTrue(wobbly.isShown());
            press(dialog, KeyEvent.KEYCODE_BUTTON_R1);
            assertTrue("No wrapping at the last page", compact.isShown());
            press(dialog, KeyEvent.KEYCODE_MENU);
            press(dialog, KeyEvent.KEYCODE_BUTTON_MODE);
            assertTrue("The OUYA button has no function here either", dialog.isShowing());
            compact.performClick();
            wobbly.performClick();
            assertTrue(compact.isChecked());
            assertTrue(wobbly.isChecked());
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            for (int i = 0; i < 400 && dialog.isShowing(); i++) { frames(activity, 1); Thread.sleep(2); }
            assertFalse(dialog.isShowing());
            assertSame(GridMode.COMPACT, DesignSettings.load(context).gridMode);
            assertTrue(DesignSettings.load(context).wobblyTiles);
            awaitSettled(activity);
            assertEquals(4, grid(activity).getSpanCount());
            assertTrue(((TileWobbler) field(activity, "wobbler")).isRunning());

            dialog = openSettings(activity);
            ((CheckBox) dialog.findViewById(CategoryDialog.WOBBLY_ID)).performClick();
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
            frames(activity, 4);
            assertTrue("Cancel discards the change", DesignSettings.load(context).wobblyTiles);
            assertTrue(((TileWobbler) field(activity, "wobbler")).isRunning());
        } finally { owner.pause().stop().destroy(); }
    }

    @Test public void fourByFourFillsTheOldPageExactly() throws Exception {
        verifyRaster(GridMode.COMPACT, 4, 4, 1440);
    }

    @Test public void threeByFourKeepsTheSmallTilesInThreeColumns() throws Exception {
        verifyRaster(GridMode.TALL, 3, 4, 1080);
    }

    @Test public void fourByThreeFitsFourLargeTilesInARow() throws Exception {
        verifyRaster(GridMode.WIDE, 4, 3, 1856);
    }

    /** The selected tile must not touch its neighbours in the widest view, however they sway. */
    @Test public void swayingTilesNeverOverlapInTheWideView() {
        int columns = GridMode.WIDE.columns, width = GridMode.WIDE.tileWidth(context.getResources());
        int height = GridMode.WIDE.tileHeight(context.getResources());
        int gap = GridMode.WIDE.spacing(context.getResources());
        float[] a = new float[3], b = new float[3];
        double side = gap, below = gap;
        for (float time = 0; time < 900; time += .1f) for (int tile = 0; tile < 16; tile++) {
            TileSway.at(time, tile % columns, tile / columns, tile, a);
            for (int edge = -1; edge <= 1; edge += 2) for (int selected = 0; selected < 2; selected++) {
                float scaleA = selected == 0 ? AppAdapter.FOCUS_SCALE : 1f, scaleB = selected == 1 ? AppAdapter.FOCUS_SCALE : 1f;
                if (tile % columns < columns - 1) {
                    TileSway.at(time, tile % columns + 1, tile / columns, tile + 1, b);
                    side = Math.min(side, gap + width + corner(b, width, height, -1, edge, scaleB)[0]
                            - corner(a, width, height, 1, edge, scaleA)[0]);
                }
                TileSway.at(time, tile % columns, tile / columns + 1, tile + columns, b);
                below = Math.min(below, gap + height + corner(b, width, height, edge, -1, scaleB)[1]
                        - corner(a, width, height, edge, 1, scaleA)[1]);
            }
        }
        assertTrue("Side by side: " + side, side > 0);
        assertTrue("One below the other: " + below, below > 0);
    }

    /** Screen position of a tile corner relative to the tile's centre, as android.graphics.Camera draws it. */
    private static double[] corner(float[] sway, int width, int height, int right, int down, float scale) {
        double yaw = Math.toRadians(sway[0]), pitch = Math.toRadians(sway[1]), roll = Math.toRadians(sway[2]);
        double x = right * width / 2.0 * scale, y = down * height / 2.0 * scale;
        double rolledX = x * Math.cos(roll) - y * Math.sin(roll), rolledY = x * Math.sin(roll) + y * Math.cos(roll);
        double depth = -rolledX * Math.sin(yaw);
        double turnedY = rolledY * Math.cos(pitch) - depth * Math.sin(pitch);
        depth = rolledY * Math.sin(pitch) + depth * Math.cos(pitch);
        double distance = AppTileView.VIEWER_DISTANCE * width, zoom = distance / (distance + depth);
        return new double[] {rolledX * Math.cos(yaw) * zoom, turnedY * zoom};
    }

    @Test public void viewsAreOfferedInTheRequestedOrderAndTheWideOneHidesTheHelp() throws Exception {
        StringBuilder order = new StringBuilder();
        for (GridMode mode : GridMode.values()) order.append(mode.key).append(' ');
        assertEquals("3x3 3x4 4x3 4x4 ", order.toString());
        ActivityController<MainActivity> owner = start(new DesignSettings(GridMode.WIDE, false));
        MainActivity activity = owner.get();
        try {
            View help = activity.findViewById(R.id.help);
            assertEquals("No half covered help", View.GONE, help.getVisibility());
            apply(activity, DesignSettings.defaults());
            assertEquals(View.VISIBLE, help.getVisibility());
            apply(activity, new DesignSettings(GridMode.WIDE, false));
            assertEquals(View.GONE, help.getVisibility());
            assertTrue("The choice itself stays", ((DesignSettings) field(activity, "design")).showHelp);
        } finally { owner.pause().stop().destroy(); }
    }

    /** Inflating a page of new tiles on every tab change is a visible delay on the OUYA. */
    @Test public void tabChangesReuseTheTilesOfTheLargestView() throws Exception {
        ActivityController<MainActivity> owner = start(new DesignSettings(GridMode.COMPACT, true));
        MainActivity activity = owner.get();
        try {
            java.util.Set<View> known = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
            int[] keys = {KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_BUTTON_L1};
            for (int change = 0; change <= keys.length; change++) {
                int created = 0;
                for (int i = 0; i < recycler(activity).getChildCount(); i++) {
                    if (known.add(recycler(activity).getChildAt(i))) created++;
                }
                assertTrue("A full page is shown", recycler(activity).getChildCount() >= 16);
                if (change > 0) assertTrue("New tiles after tab change " + change + ": " + created, created <= 4);
                if (change == keys.length) break;
                press(activity, keys[change]);
                awaitSettled(activity);
                frames(activity, 24);
            }
        } finally { owner.pause().stop().destroy(); }
    }

    private void verifyRaster(GridMode mode, int columns, int rows, int rowWidth) throws Exception {
        int width = mode == GridMode.WIDE ? 416 : 330, height = mode == GridMode.WIDE ? 234 : 186;
        int gap = mode == GridMode.WIDE ? 48 : 30;
        ActivityController<MainActivity> owner = start(new DesignSettings(mode, false));
        MainActivity activity = owner.get();
        try {
            RecyclerView recycler = recycler(activity);
            GridLayoutManager grid = grid(activity);
            assertEquals(columns, grid.getSpanCount());
            View first = grid.findViewByPosition(0);
            assertEquals(width, first.getWidth());
            assertEquals(height, first.getHeight());
            assertEquals(6, grid.getDecoratedTop(first));
            assertEquals(gap, grid.findViewByPosition(1).getLeft() - first.getRight());
            View last = grid.findViewByPosition(columns - 1);
            assertEquals(rowWidth - gap, last.getRight() - first.getLeft());
            assertEquals("Centred", first.getLeft() + recycler.getLeft(), 1920 - last.getRight() - recycler.getLeft());
            View tabs = activity.findViewById(R.id.tab_scroll);
            assertEquals("Tabs are as wide as the tile row", rowWidth - gap, tabs.getWidth());
            assertEquals("All labels fit", tabs.getWidth(), activity.findViewById(R.id.tab_container).getWidth());
            View lastRow = grid.findViewByPosition((rows - 1) * columns);
            assertEquals(gap, lastRow.getTop() - grid.findViewByPosition((rows - 2) * columns).getBottom());
            assertTrue(grid.getDecoratedBottom(lastRow) <= recycler.getHeight() - recycler.getPaddingBottom());
            first.requestFocus();
            for (int row = 1; row < rows; row++) {
                press(activity, KeyEvent.KEYCODE_DPAD_DOWN);
                frames(activity, 20);
                assertEquals(row * columns, focused(activity));
                assertEquals("A full page needs no scrolling", 0, recycler.computeVerticalScrollOffset());
            }
            press(activity, KeyEvent.KEYCODE_DPAD_DOWN);
            frames(activity, 40);
            assertEquals(rows * columns, focused(activity));
            assertEquals(columns, grid.findFirstCompletelyVisibleItemPosition());
            assertEquals("Row raster", 6, grid.getDecoratedTop(grid.findViewByPosition(columns)));
            for (int i = 0; i < recycler.getChildCount(); i++) {
                View tile = recycler.getChildAt(i);
                int row = recycler.getChildAdapterPosition(tile) / columns;
                assertEquals("Only whole rows of the page are drawn, row " + row, row < 1 || row > rows,
                        ((RowAlignedRecyclerView) recycler).isOutsidePage(tile));
            }
        } finally { owner.pause().stop().destroy(); }
    }

    @Test public void changingTheViewKeepsTheFocusedGame() throws Exception {
        ActivityController<MainActivity> owner = start(DesignSettings.defaults());
        MainActivity activity = owner.get();
        try {
            grid(activity).findViewByPosition(1).requestFocus();
            for (int i = 0; i < 6; i++) { press(activity, KeyEvent.KEYCODE_DPAD_DOWN); frames(activity, 20); }
            assertEquals(19, focused(activity));
            for (GridMode mode : new GridMode[] {GridMode.COMPACT, GridMode.TALL, GridMode.WIDE,
                    GridMode.LARGE, GridMode.WIDE, GridMode.COMPACT}) {
                Method apply = MainActivity.class.getDeclaredMethod("applyLauncherSettings",
                        CategorySettings.class, DesignSettings.class);
                apply.setAccessible(true);
                apply.invoke(activity, CategorySettings.defaults(), new DesignSettings(mode, false));
                awaitSettled(activity);
                frames(activity, 20);
                GridLayoutManager grid = grid(activity);
                assertEquals(mode.columns, grid.getSpanCount());
                assertEquals(mode + " focus", 19, focused(activity));
                int top = grid.findFirstCompletelyVisibleItemPosition();
                assertEquals(0, top % mode.columns);
                assertEquals(mode + " row raster", 6, grid.getDecoratedTop(grid.findViewByPosition(top)));
                for (int i = 0; i < recycler(activity).getChildCount(); i++) {
                    assertEquals(mode.tileWidth(activity.getResources()), recycler(activity).getChildAt(i).getWidth());
                }
            }
        } finally { owner.pause().stop().destroy(); }
    }

    @Test public void wobbleOnlyRotatesAndRestsWhenHiddenOrDisabled() throws Exception {
        ActivityController<MainActivity> owner = start(new DesignSettings(GridMode.COMPACT, true));
        MainActivity activity = owner.get();
        try {
            TileWobbler wobbler = (TileWobbler) field(activity, "wobbler");
            RecyclerView recycler = recycler(activity);
            assertTrue(wobbler.isRunning());
            frames(activity, 80);
            View first = recycler.getChildAt(0), second = recycler.getChildAt(1);
            int left = second.getLeft(), top = second.getTop();
            float yaw = first.getRotationY();
            assertTrue(Math.abs(first.getRotationY()) + Math.abs(first.getRotationX()) > .05f);
            assertNotEquals(first.getRotationY(), second.getRotationY(), .01f);
            frames(activity, 20);
            assertNotEquals("The tile keeps moving", yaw, first.getRotationY(), .001f);
            assertEquals(left, second.getLeft());
            assertEquals(top, second.getTop());
            assertEquals(0f, second.getTranslationX(), 0f);
            assertEquals(0f, second.getTranslationY(), 0f);
            assertEquals(View.LAYER_TYPE_HARDWARE, first.getLayerType());

            owner.pause();
            assertFalse(wobbler.isRunning());
            assertEquals(0f, first.getRotationY(), 0f);
            frames(activity, 5);
            assertEquals(0f, first.getRotationY(), 0f);
            owner.resume();
            assertTrue(wobbler.isRunning());

            press(activity, KeyEvent.KEYCODE_BUTTON_R1);
            assertFalse("The leaving page rests", wobbler.isRunning());
            awaitSettled(activity);
            assertTrue("The new genre page sways", wobbler.isRunning());

            wobbler.setEnabled(false);
            ((AppAdapter) field(activity, "adapter")).setSwaying(false);
            frames(activity, 3);
            for (int i = 0; i < recycler.getChildCount(); i++) {
                View tile = recycler.getChildAt(i);
                assertEquals(0f, tile.getRotationX(), 0f);
                assertEquals(0f, tile.getRotationY(), 0f);
                assertEquals(0f, tile.getRotation(), 0f);
                assertEquals(View.LAYER_TYPE_NONE, tile.getLayerType());
            }
        } finally { owner.stop().destroy(); }
    }

    @Test public void zoomTilesShrinkAllButTheSelectedOne() throws Exception {
        ActivityController<MainActivity> owner = start(new DesignSettings(GridMode.LARGE, false, true, true, false, null, null));
        MainActivity activity = owner.get();
        try {
            RecyclerView recycler = recycler(activity);
            View first = grid(activity).findViewByPosition(0), second = grid(activity).findViewByPosition(1);
            int left = second.getLeft();
            assertEquals(AppAdapter.FOCUS_SCALE, first.getScaleX(), .001f);
            assertEquals(AppAdapter.ZOOM_NORMAL_SCALE, second.getScaleX(), .001f);
            second.requestFocus();
            frames(activity, 20);
            assertEquals(AppAdapter.ZOOM_NORMAL_SCALE, first.getScaleY(), .001f);
            assertEquals(AppAdapter.FOCUS_SCALE, second.getScaleY(), .001f);
            assertEquals("The raster stays as it is", left, second.getLeft());
            ((AppAdapter) field(activity, "adapter")).setZoomTiles(false);
            assertEquals(1f, first.getScaleX(), 0f);
            assertEquals(AppAdapter.FOCUS_SCALE, second.getScaleX(), .001f);
            assertEquals(440, recycler.getChildAt(0).getWidth());
        } finally { owner.pause().stop().destroy(); }
    }

    @Test public void helpFollowsItsSwitchAndKeepsTheLowerLeftCorner() throws Exception {
        ActivityController<MainActivity> owner = start(DesignSettings.defaults());
        MainActivity activity = owner.get();
        try {
            ImageView help = activity.findViewById(R.id.help);
            assertEquals(View.VISIBLE, help.getVisibility());
            assertNotNull(help.getDrawable());
            assertNull(help.getBackground());
            assertEquals(0, help.getLeft());
            assertEquals(1080, help.getBottom());
            assertEquals(244, help.getWidth());
            assertEquals(304, help.getHeight());
            apply(activity, new DesignSettings(GridMode.LARGE, false, false, false, false, null, null));
            assertEquals(View.GONE, help.getVisibility());
            assertNull(help.getDrawable());
            apply(activity, DesignSettings.defaults());
            assertEquals(View.VISIBLE, help.getVisibility());
            owner.pause().stop();
            assertNull("Hidden launcher holds no pictures", help.getDrawable());
            owner.restart().start().resume().visible();
            assertNotNull(help.getDrawable());
        } finally { owner.pause().stop().destroy(); }
    }

    @Test public void ownBackgroundReplacesTheBuiltInOneAndAMissingFileFallsBack() throws Exception {
        // Robolectric cannot decode/encode JPG files; the import itself is checked on devices.
        String stored = "background_5.jpg";
        try (java.io.InputStream in = context.getResources().openRawResource(R.drawable.ouya_title);
                FileOutputStream out = new FileOutputStream(CustomBackground.file(context, stored))) {
            byte[] buffer = new byte[8192];
            for (int read; (read = in.read(buffer)) >= 0; ) out.write(buffer, 0, read);
        }
        ActivityController<MainActivity> owner = start(DesignSettings.defaults());
        MainActivity activity = owner.get();
        try {
            ImageView backdrop = activity.findViewById(R.id.bg);
            android.graphics.drawable.Drawable builtIn = backdrop.getDrawable();
            assertNotNull(builtIn);
            apply(activity, new DesignSettings(GridMode.LARGE, false, false, true, true, stored, "own.png"));
            android.graphics.drawable.Drawable own = backdrop.getDrawable();
            assertNotSame(builtIn, own);
            assertNotNull("Help stays readable on bright pictures", activity.findViewById(R.id.help).getBackground());
            apply(activity, new DesignSettings(GridMode.LARGE, true, false, true, true, stored, "own.png"));
            assertSame("Other changes do not decode it again", own, backdrop.getDrawable());
            apply(activity, new DesignSettings(GridMode.LARGE, false, false, true, true, "background_1.jpg", "gone.png"));
            assertNotNull("A missing picture falls back to the built-in one", backdrop.getDrawable());
        } finally { owner.pause().stop().destroy(); }
    }

    @Test public void otherFilesAreRejectedAndUnusedCopiesAreRemoved() throws Exception {
        File text = new File(context.getCacheDir(), "fake.jpg");
        try (FileOutputStream stream = new FileOutputStream(text)) { stream.write("no image".getBytes("UTF-8")); }
        try {
            CustomBackground.importFile(context, text);
            fail("A text file is no image");
        } catch (CustomBackground.UnsupportedImageException expected) { }
        String first = "background_6.jpg";
        assertTrue(CustomBackground.file(context, first).createNewFile());
        new File(context.getFilesDir(), "background_7.jpg").createNewFile();
        new File(context.getFilesDir(), "background_notes.txt").createNewFile();
        CustomBackground.deleteUnused(context, first);
        assertTrue(CustomBackground.file(context, first).exists());
        assertFalse(new File(context.getFilesDir(), "background_7.jpg").exists());
        assertTrue("Foreign files stay", new File(context.getFilesDir(), "background_notes.txt").exists());
        assertTrue(CustomBackground.isImageName("A.JPEG") && CustomBackground.isImageName("b.Png"));
        assertFalse(CustomBackground.isImageName("c.gif") || CustomBackground.isImageName("jpg"));
    }

    @Test public void browserListsFoldersFirstAndOnlySupportedImages() throws Exception {
        File root = new File(context.getCacheDir(), "browser");
        for (String folder : new String[] {"zoo", "Bilder", ".hidden"}) assertTrue(new File(root, folder).mkdirs());
        for (String file : new String[] {"b.PNG", "a.jpg", "c.txt", ".d.jpg", "E.jpeg"}) assertTrue(new File(root, file).createNewFile());
        StringBuilder names = new StringBuilder();
        for (ImageBrowser.Entry entry : ImageBrowser.entries(root)) names.append(entry.label).append(' ');
        assertEquals("Bilder zoo a.jpg b.PNG E.jpeg ", names.toString());
        assertTrue(ImageBrowser.entries(new File(root, "missing")).isEmpty());
    }

    private static void apply(MainActivity activity, DesignSettings design) throws Exception {
        Method apply = MainActivity.class.getDeclaredMethod("applyLauncherSettings",
                CategorySettings.class, DesignSettings.class);
        apply.setAccessible(true);
        apply.invoke(activity, CategorySettings.defaults(), design);
        awaitSettled(activity);
    }

    private ActivityController<MainActivity> start(DesignSettings design) throws Exception {
        CategorySettings.defaults().save(context);
        design.save(context);
        List<AppEntry> entries = new ArrayList<>();
        for (int tab = 1; tab <= 2; tab++) for (int i = 0; i < 32; i++) {
            entries.add(new AppEntry("design.test." + tab + "." + i, String.format(Locale.ROOT, "Game %d-%02d", tab, i),
                    MainActivity.GENRES.get(tab), true, null));
        }
        new DataStore(context).save(entries);
        ActivityController<MainActivity> owner = Robolectric.buildActivity(MainActivity.class).setup().visible();
        try {
            awaitSettled(owner.get());
            frames(owner.get(), 24);
            return owner;
        } catch (Exception | AssertionError error) {
            owner.pause().stop().destroy();
            throw error;
        }
    }

    private static AlertDialog openSettings(MainActivity activity) {
        if (!"LOGO".equals(zone(activity))) press(activity, KeyEvent.KEYCODE_BUTTON_L2);
        press(activity, KeyEvent.KEYCODE_BUTTON_A);
        frames(activity, 3); // OnShow arrives only after the first frame of the dialog.
        AlertDialog dialog = (AlertDialog) ShadowDialog.getLatestDialog();
        assertNotNull(dialog);
        assertTrue(dialog.isShowing());
        return dialog;
    }

    private void write(String text) throws Exception {
        try (FileOutputStream stream = new FileOutputStream(new File(context.getFilesDir(), "design.json"))) {
            stream.write(text.getBytes("UTF-8"));
        }
    }

    private static int focused(MainActivity activity) {
        View tile = recycler(activity).getFocusedChild();
        assertNotNull(tile);
        return recycler(activity).getChildAdapterPosition(tile);
    }

    private static RecyclerView recycler(MainActivity activity) { return activity.findViewById(R.id.recycler); }
    private static GridLayoutManager grid(MainActivity activity) {
        return (GridLayoutManager) recycler(activity).getLayoutManager();
    }

    private static String zone(MainActivity activity) { return String.valueOf(field(activity, "zone")); }

    private static Object field(MainActivity activity, String name) {
        try {
            Field field = MainActivity.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(activity);
        } catch (ReflectiveOperationException error) { throw new AssertionError(error); }
    }

    private static void press(android.view.Window.Callback target, int key) {
        target.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        target.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
    }

    private static void awaitSettled(MainActivity activity) throws Exception {
        for (int i = 0; i < 400; i++) {
            frames(activity, 1);
            if (Boolean.TRUE.equals(field(activity, "loaded")) && Boolean.FALSE.equals(field(activity, "preparingPage"))
                    && Boolean.FALSE.equals(field(activity, "pageEntering"))
                    && Boolean.FALSE.equals(field(activity, "pageNeedsReload"))) return;
            Thread.sleep(2);
        }
        fail("Page did not settle");
    }

    private static void frames(MainActivity activity, int count) {
        for (int i = 0; i < count; i++) {
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(20, TimeUnit.MILLISECONDS);
            View root = activity.getWindow().getDecorView();
            root.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, 1920, 1080);
            root.getViewTreeObserver().dispatchOnGlobalLayout();
            root.getViewTreeObserver().dispatchOnPreDraw();
        }
    }
}
