package com.ast.ouyalaunch;

import android.content.Context;
import android.widget.Toast;

/** Short messages at the bottom of the screen. */
final class Messages {
    private Messages() { }

    /**
     * Android 4.1 (OUYA) cannot inflate its toast layout with the theme of our activity and crashes.
     * The application context has no such theme, so every message has to go through here.
     */
    static void show(Context context, int message, int duration) {
        Toast.makeText(context.getApplicationContext(), message, duration).show();
    }
}
