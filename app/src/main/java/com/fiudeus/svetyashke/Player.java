package com.fiudeus.svetyashke;

import android.app.Application;
import android.content.SharedPreferences;
import android.os.SystemClock;

import java.util.ArrayList;

import static com.fiudeus.svetyashke.MatrixEngine.Scene;

/** Shared by the activity and the system-bound toy in the same process, on the main thread. */
public final class Player extends Application {
    static final int PERIOD_MS = 40;
    private static final Scene[] SCENES = Scene.values();
    private final ArrayList<Runnable> listeners = new ArrayList<>();
    private SharedPreferences prefs;
    private Scene scene = Scene.HORIZON;
    private int brightness;
    private long started;
    private GlyphSession.State toy = GlyphSession.State.IDLE;

    @Override public void onCreate() {
        super.onCreate();
        started = SystemClock.elapsedRealtime();
        prefs = getSharedPreferences("player", MODE_PRIVATE);
        String saved = prefs.getString("scene", Scene.HORIZON.name());
        for (Scene candidate : SCENES) {
            if (candidate.name().equals(saved)) scene = candidate;
        }
        brightness = Math.min(100, Math.max(5, prefs.getInt("brightness", 75)));
    }

    void render(MatrixEngine engine, int[] frame) {
        engine.draw(scene, (SystemClock.elapsedRealtime() - started) * 0.001, brightness, frame);
    }

    Scene scene() { return scene; }
    int brightness() { return brightness; }
    GlyphSession.State toy() { return toy; }
    boolean toyActive() { return toy != GlyphSession.State.IDLE; }

    void select(int index) {
        Scene next = SCENES[Math.floorMod(index, SCENES.length)];
        if (scene == next) return;
        scene = next;
        started = SystemClock.elapsedRealtime();
        prefs.edit().putString("scene", scene.name()).apply();
        notifyChanged();
    }

    void next() { select(scene.ordinal() + 1); }

    void setBrightness(int value) {
        int level = Math.min(100, Math.max(5, value));
        if (level == brightness) return;
        brightness = level;
        prefs.edit().putInt("brightness", level).apply();
        notifyChanged();
    }

    // Only the selection and brightness survive process death. The OS owns the binding.
    void setToy(GlyphSession.State state) {
        if (toy == state) return;
        toy = state;
        notifyChanged();
    }

    void observe(Runnable listener) { listeners.add(listener); }
    void removeObserver(Runnable listener) { listeners.remove(listener); }

    private void notifyChanged() {
        for (Runnable listener : listeners) listener.run();
    }
}
