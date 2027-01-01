package com.ast.ouyalaunch;

import android.content.Context;
import android.util.Log;
import androidx.core.util.AtomicFile;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/** Choices of the "Design" settings page. Missing/unknown values keep the look of version 1.9. */
final class DesignSettings {
    private static final String FILE_NAME = "design.json";
    final GridMode gridMode;
    final boolean wobblyTiles;
    final boolean zoomTiles;
    /** The button help in the lower left corner; on by default, as it was part of the old backdrop. */
    final boolean showHelp;
    /** True only if a picture was chosen; switching it off keeps the picture for later. */
    final boolean customBackground;
    /** Private copy made by {@link CustomBackground}, or null. */
    final String backgroundFile;
    /** Original file name, only for display. */
    final String backgroundName;

    DesignSettings(GridMode gridMode, boolean wobblyTiles, boolean zoomTiles, boolean showHelp,
            boolean customBackground, String backgroundFile, String backgroundName) {
        if (gridMode == null) throw new IllegalArgumentException("Missing grid mode");
        this.gridMode = gridMode;
        this.wobblyTiles = wobblyTiles;
        this.zoomTiles = zoomTiles;
        this.showHelp = showHelp;
        this.backgroundFile = CustomBackground.isStoredName(backgroundFile) ? backgroundFile : null;
        this.backgroundName = this.backgroundFile == null || backgroundName == null ? "" : backgroundName;
        this.customBackground = customBackground && this.backgroundFile != null;
    }

    /** With the built-in backdrop, full-size tiles and help. */
    DesignSettings(GridMode gridMode, boolean wobblyTiles) {
        this(gridMode, wobblyTiles, false, true, false, null, null);
    }

    static DesignSettings defaults() { return new DesignSettings(GridMode.LARGE, false); }

    /** The picture to show, or null for the built-in backdrop. */
    String activeBackground() { return customBackground ? backgroundFile : null; }

    static DesignSettings load(Context context) {
        File file = new File(context.getFilesDir(), FILE_NAME);
        if (!file.exists() && !new File(file.getPath() + ".bak").exists()) return defaults();
        try {
            JSONObject json = new JSONObject(new String(new AtomicFile(file).readFully(), "UTF-8"));
            return new DesignSettings(GridMode.fromKey(json.optString("tileView")),
                    json.optBoolean("wobblyTiles", false), json.optBoolean("zoomTiles", false),
                    json.optBoolean("showHelp", true),
                    json.optBoolean("customBackground", false), json.optString("backgroundFile"),
                    json.optString("backgroundName"));
        } catch (Exception error) {
            Log.w("OUYAlaunch", "Cannot read design settings; using defaults without overwriting file", error);
            return defaults();
        }
    }

    void save(Context context) throws IOException {
        AtomicFile file = new AtomicFile(new File(context.getFilesDir(), FILE_NAME));
        FileOutputStream stream = null;
        try {
            JSONObject json = new JSONObject();
            json.put("tileView", gridMode.key);
            json.put("wobblyTiles", wobblyTiles);
            json.put("zoomTiles", zoomTiles);
            json.put("showHelp", showHelp);
            json.put("customBackground", customBackground);
            if (backgroundFile != null) {
                json.put("backgroundFile", backgroundFile);
                json.put("backgroundName", backgroundName);
            }
            stream = file.startWrite();
            stream.write(json.toString(2).getBytes("UTF-8"));
            file.finishWrite(stream);
        } catch (Exception error) {
            if (stream != null) file.failWrite(stream);
            throw new IOException("Cannot save design settings", error);
        }
    }
}
