package com.ast.ouyalaunch;

/** Lets the settings dialog ask for the user's own backdrop without knowing where it comes from. */
interface ImagePicker {
    interface Result {
        /** A file was chosen and is being copied now. */
        void onLoading();
        /** Both null if nothing usable was chosen. Always called once, on the main thread. */
        void onPicked(String storedFile, String name);
    }

    void pick(Result result);
}
