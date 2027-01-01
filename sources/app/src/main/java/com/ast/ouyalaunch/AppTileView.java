package com.ast.ouyalaunch;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.View;
import android.widget.FrameLayout;

/** One grid tile. While it sways it is drawn as a single texture with soft edges. */
public final class AppTileView extends FrameLayout {
    /** Distance of the viewer in tile widths; smaller values exaggerate the perspective. */
    private static final float VIEWER_DISTANCE = 1.35f;
    private boolean swaying;

    public AppTileView(Context context, AttributeSet attrs) { super(context, attrs); }

    void setSwaying(boolean value) {
        if (swaying == value) return;
        swaying = value;
        // The layer keeps image, title and border together while they are tilted and lets the
        // GPU move one finished texture per tile instead of redrawing four views.
        setLayerType(value ? View.LAYER_TYPE_HARDWARE : View.LAYER_TYPE_NONE, null);
        if (!value) resetRotation();
        updateViewerDistance();
        invalidate();
    }

    void resetRotation() {
        setRotationX(0f);
        setRotationY(0f);
        setRotation(0f);
    }

    private void updateViewerDistance() {
        if (!swaying || getWidth() <= 0) return;
        // View expects the distance scaled by the density; Camera works with 72 units per inch.
        setCameraDistance(VIEWER_DISTANCE * getWidth()
                * getResources().getDisplayMetrics().densityDpi / 72f);
    }

    @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        updateViewerDistance();
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        if (!swaying) { super.dispatchDraw(canvas); return; }
        // A tilted texture has jagged edges unless its outermost pixels are transparent. The
        // (invisible) fill makes old Android versions include that rim in the texture at all.
        canvas.drawColor(0x01000000);
        int save = canvas.save();
        canvas.clipRect(1, 1, getWidth() - 1, getHeight() - 1);
        super.dispatchDraw(canvas);
        canvas.restoreToCount(save);
    }
}
