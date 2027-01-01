package com.ast.ouyalaunch;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Controller-friendly image choice for Android versions without a system file picker (OUYA):
 * storages, folders and JPG/PNG files on the left, a preview of the selected image on the right.
 */
final class ImageBrowser {
    static final int LIST_ID = 0x00f50000;
    private static final long PREVIEW_DELAY_MS = 180L;

    interface Listener {
        /** Null if the user left without choosing. */
        void onClosed(File image);
    }

    static final class Entry {
        final File file;
        final String label;
        final boolean folder;
        Entry(File file, String label, boolean folder) { this.file = file; this.label = label; this.folder = folder; }
    }

    private final Context context;
    private final List<Entry> storages;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final CategoryDialogSizing sizing;
    private final TextView path;
    private final TextView empty;
    private final ListView list;
    private final ImageView preview;
    private final AlertDialog dialog;
    private final Entries adapter = new Entries();
    /** Null while the storages themselves are listed. */
    private File folder;
    private int listing;
    private volatile int previewing;
    private File chosen;

    static AlertDialog show(Context context, List<Entry> storages, Listener listener) {
        return new ImageBrowser(context, storages, listener).dialog;
    }

    private ImageBrowser(Context context, List<Entry> storages, Listener listener) {
        this.context = context;
        this.storages = storages;
        this.listener = listener;
        DisplayMetrics metrics = context.getResources().getDisplayMetrics();
        sizing = CategoryDialogSizing.forDisplay(metrics.widthPixels, metrics.heightPixels,
                metrics.density, metrics.scaledDensity);
        int width = Math.min(sizing.px(620), Math.round(metrics.widthPixels * .84f));
        int height = sizing.px(300);

        LinearLayout title = new LinearLayout(context);
        title.setOrientation(LinearLayout.VERTICAL);
        title.setPadding(sizing.px(16), sizing.px(12), sizing.px(16), sizing.px(8));
        TextView heading = text(18, Color.WHITE);
        heading.setText(R.string.choose_image);
        title.addView(heading);
        path = text(12, 0xffb0b0b0);
        path.setEllipsize(TextUtils.TruncateAt.START);
        path.setPadding(0, sizing.px(4), 0, 0);
        title.addView(path);

        list = new ListView(context);
        list.setId(LIST_ID);
        list.setDivider(null);
        list.setSelector(new ColorDrawable(context.getResources().getColor(R.color.gray_selected)));
        list.setAdapter(adapter);
        empty = text(14, 0xffb0b0b0);
        empty.setText(R.string.no_images_here);
        empty.setSingleLine(false);
        empty.setGravity(Gravity.CENTER);
        empty.setVisibility(View.GONE);
        android.widget.FrameLayout left = new android.widget.FrameLayout(context);
        left.addView(list, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        left.addView(empty, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        preview = new ImageView(context);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout columns = new LinearLayout(context);
        columns.setOrientation(LinearLayout.HORIZONTAL);
        columns.setPadding(sizing.px(16), 0, sizing.px(16), 0);
        columns.addView(left, new LinearLayout.LayoutParams(0, height, 1.15f));
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(0, height, 1f);
        previewParams.leftMargin = sizing.px(12);
        columns.addView(preview, previewParams);

        LinearLayout contents = new LinearLayout(context);
        contents.setOrientation(LinearLayout.VERTICAL);
        contents.addView(columns);
        TextView keys = text(12, 0xffb0b0b0);
        keys.setText(R.string.image_browser_keys);
        keys.setPadding(sizing.px(16), sizing.px(8), sizing.px(16), sizing.px(12));
        contents.addView(keys);

        list.setOnItemClickListener((parent, view, position, id) -> open(position));
        list.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                showPreview(adapter.getItem(position));
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { showPreview(null); }
        });
        dialog = new AlertDialog.Builder(context).setCustomTitle(title).setView(contents, 0, 0, 0, 0).create();
        dialog.setOnKeyListener((d, key, event) -> onKey(key, event));
        dialog.setOnDismissListener(d -> {
            listing++;
            previewing++;
            preview.setImageDrawable(null);
            listener.onClosed(chosen);
        });
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setGravity(Gravity.CENTER);
        }
        // With a single storage its content is what the user is looking for.
        if (storages.size() == 1) list(storages.get(0).file, null);
        else showStorages(null);
    }

    private boolean onKey(int key, KeyEvent event) {
        boolean first = event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0;
        switch (key) {
            case KeyEvent.KEYCODE_BUTTON_A:
                if (first && list.getSelectedItemPosition() >= 0) open(list.getSelectedItemPosition());
                return true;
            case KeyEvent.KEYCODE_BUTTON_B:
            case KeyEvent.KEYCODE_BACK:
                if (first) goBack();
                return true;
            case KeyEvent.KEYCODE_BUTTON_L1:
            case KeyEvent.KEYCODE_BUTTON_R1:
                if (first && adapter.getCount() > 0) list.setSelection(Math.max(0, Math.min(adapter.getCount() - 1,
                        list.getSelectedItemPosition() + (key == KeyEvent.KEYCODE_BUTTON_L1 ? -7 : 7))));
                return true;
            case KeyEvent.KEYCODE_MENU:
            case KeyEvent.KEYCODE_BUTTON_MODE:
                return true; // The OUYA button has no function.
            default: return false;
        }
    }

    private void open(int position) {
        if (position >= adapter.getCount()) return;
        Entry entry = adapter.getItem(position);
        if (entry.folder) list(entry.file, null);
        else {
            chosen = entry.file;
            dialog.dismiss();
        }
    }

    private void goBack() {
        if (folder == null) { dialog.dismiss(); return; }
        for (Entry storage : storages) if (storage.file.equals(folder)) {
            if (storages.size() == 1) dialog.dismiss();
            else showStorages(folder);
            return;
        }
        list(folder.getParentFile(), folder);
    }

    private void showStorages(File selected) {
        listing++;
        folder = null;
        path.setText(R.string.choose_storage);
        show(storages, selected);
    }

    /** USB drives may need seconds to spin up, so never list them on the main thread. */
    private void list(File directory, File selected) {
        final int ticket = ++listing;
        folder = directory;
        path.setText(directory.getPath());
        show(new ArrayList<>(), null);
        empty.setVisibility(View.GONE);
        DataStore.execute(() -> {
            List<Entry> found = entries(directory);
            main.post(() -> { if (ticket == listing && dialog.isShowing()) show(found, selected); });
        });
    }

    private void show(List<Entry> entries, File selected) {
        showPreview(null);
        adapter.entries = entries;
        adapter.notifyDataSetChanged();
        empty.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
        int position = 0;
        for (int i = 0; i < entries.size(); i++) if (entries.get(i).file.equals(selected)) position = i;
        list.requestFocus();
        if (!entries.isEmpty()) {
            list.setSelection(position);
            showPreview(entries.get(position));
        }
    }

    private void showPreview(Entry entry) {
        final int ticket = ++previewing;
        preview.setImageDrawable(null);
        if (entry == null || entry.folder) return;
        main.postDelayed(() -> {
            if (ticket != previewing || !dialog.isShowing()) return;
            DataStore.execute(() -> {
                if (ticket != previewing) return;
                Bitmap image = CustomBackground.preview(entry.file, 480, 270);
                main.post(() -> { if (ticket == previewing && dialog.isShowing()) preview.setImageBitmap(image); });
            });
        }, PREVIEW_DELAY_MS);
    }

    /** Folders first, then JPG/PNG files, both A-Z. Hidden entries are left out. */
    static List<Entry> entries(File directory) {
        List<Entry> result = new ArrayList<>();
        File[] files = directory.listFiles();
        if (files != null) for (File file : files) {
            String name = file.getName();
            if (name.startsWith(".")) continue;
            boolean folder = file.isDirectory();
            if (folder ? file.canRead() : CustomBackground.isImageName(name)) result.add(new Entry(file, name, folder));
        }
        Collections.sort(result, (a, b) -> a.folder != b.folder ? (a.folder ? -1 : 1)
                : a.label.toLowerCase(Locale.ROOT).compareTo(b.label.toLowerCase(Locale.ROOT)));
        return result;
    }

    /** All readable storages. Some OUYA systems mount the USB drive as the primary storage. */
    static List<Entry> storages(Context context) {
        List<File> candidates = new ArrayList<>();
        candidates.add(Environment.getExternalStorageDirectory());
        for (String variable : new String[] {"EXTERNAL_STORAGE", "SECONDARY_STORAGE"}) {
            String value = System.getenv(variable);
            if (value != null) for (String part : value.split(":")) if (part.length() > 0) candidates.add(new File(part));
        }
        for (String parent : new String[] {"/storage", "/mnt"}) {
            File[] mounts = new File(parent).listFiles();
            if (mounts != null) for (File mount : mounts) {
                String name = mount.getName().toLowerCase(Locale.ROOT);
                if (name.startsWith("sdcard") || name.startsWith("usb") || name.startsWith("extsd")
                        || name.matches("[0-9a-f]{4}-[0-9a-f]{4}")) candidates.add(mount);
            }
        }
        List<Entry> result = new ArrayList<>();
        List<String> known = new ArrayList<>();
        for (File candidate : candidates) {
            File real;
            try { real = candidate.getCanonicalFile(); }
            catch (IOException error) { continue; }
            String[] content = real.list();
            if (content == null || content.length == 0 || known.contains(real.getPath())) continue;
            known.add(real.getPath());
            String name = real.getPath().toLowerCase(Locale.ROOT);
            String label = name.contains("usb") ? context.getString(R.string.storage_usb)
                    : name.contains("sdcard0") || name.contains("emulated") || name.endsWith("/sdcard")
                    ? context.getString(R.string.storage_internal) : real.getName();
            result.add(new Entry(real, label, true));
        }
        return result;
    }

    private TextView text(int sp, int color) {
        TextView view = new TextView(context);
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, sizing.textPx(sp));
        view.setTextColor(color);
        view.setIncludeFontPadding(false);
        view.setSingleLine(true);
        return view;
    }

    private final class Entries extends BaseAdapter {
        List<Entry> entries = new ArrayList<>();

        @Override public int getCount() { return entries.size(); }
        @Override public Entry getItem(int position) { return entries.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override public View getView(int position, View recycled, ViewGroup parent) {
            TextView row = recycled instanceof TextView ? (TextView) recycled : text(14, Color.WHITE);
            Entry entry = entries.get(position);
            row.setText(entry.folder ? entry.label + "  \u203a" : entry.label);
            row.setTypeface(null, entry.folder ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
            row.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(sizing.px(8), 0, sizing.px(8), 0);
            row.setLayoutParams(new android.widget.AbsListView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, sizing.px(34)));
            return row;
        }
    }
}
