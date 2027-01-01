package com.ast.ouyalaunch;

import android.view.View;
import android.view.animation.AnimationUtils;
import androidx.recyclerview.widget.RecyclerView;

/**
 * Drives {@link TileSway} for the attached tiles, once per display frame. It only changes the
 * tiles' rotation, never their layout, scale or translation, so row scrolling, focus zoom and
 * the page entrance stay untouched. Nothing is scheduled while the effect is off or hidden.
 */
final class TileWobbler implements Runnable {
    private final RecyclerView recycler;
    private final AppAdapter adapter;
    private final float[] angles = new float[3];
    private boolean enabled;
    private boolean visible;
    private boolean running;
    private long startedAt;

    TileWobbler(RecyclerView recycler, AppAdapter adapter) {
        this.recycler = recycler;
        this.adapter = adapter;
    }

    void setEnabled(boolean value) {
        enabled = value;
        update();
    }

    /** False while the launcher is in the background or its page is hidden/being replaced. */
    void setVisible(boolean value) {
        visible = value;
        update();
    }

    boolean isRunning() { return running; }

    private void update() {
        boolean wanted = enabled && visible;
        if (wanted == running) return;
        running = wanted;
        recycler.removeCallbacks(this);
        if (running) {
            startedAt = AnimationUtils.currentAnimationTimeMillis();
            recycler.postOnAnimation(this);
        } else adapter.resetTileRotation();
    }

    @Override public void run() {
        if (!running) return;
        long now = AnimationUtils.currentAnimationTimeMillis();
        float strength = TileSway.easeIn((now - startedAt) / 1000f);
        // Wrap the clock well below float's millisecond precision limit.
        float seconds = (now % 3600000L) / 1000f;
        RecyclerView.LayoutManager layout = recycler.getLayoutManager();
        int columns = layout instanceof ControllerGridLayoutManager
                ? Math.max(1, ((ControllerGridLayoutManager) layout).getSpanCount()) : 1;
        for (int i = 0; i < recycler.getChildCount(); i++) {
            View tile = recycler.getChildAt(i);
            int position = recycler.getChildAdapterPosition(tile);
            if (position == RecyclerView.NO_POSITION) continue;
            TileSway.at(seconds, position % columns, position / columns, position, angles);
            tile.setRotationY(angles[0] * strength);
            tile.setRotationX(angles[1] * strength);
            tile.setRotation(angles[2] * strength);
        }
        recycler.postOnAnimation(this);
    }
}
