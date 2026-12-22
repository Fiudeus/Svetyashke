package com.fiudeus.svetyashke;

import android.content.ComponentName;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.nothing.ketchum.Glyph;
import com.nothing.ketchum.GlyphException;
import com.nothing.ketchum.GlyphMatrixManager;

/** One output channel per session. All transitions run on the main thread. */
final class GlyphSession {
    enum State { IDLE, CONNECTING, READY, PLAYING }
    enum Error { UNAVAILABLE, DISCONNECTED, REJECTED, OUTPUT }
    interface Listener { void onChange(State state, Error error); }

    interface Driver {
        void connect(GlyphMatrixManager.Callback callback);
        boolean register();
        void show(int[] leds) throws GlyphException;
        void close() throws GlyphException;
        void disconnect();
    }

    enum Output { APP, TOY }

    static final class NothingDriver implements Driver, GlyphMatrixManager.Callback {
        private final Context context;
        private final Output output;
        private GlyphMatrixManager manager;
        private GlyphMatrixManager.Callback client;

        NothingDriver(Context context, Output output) {
            this.context = context.getApplicationContext();
            this.output = output;
        }

        @Override public void connect(GlyphMatrixManager.Callback callback) {
            manager = GlyphMatrixManager.getInstance(context);
            client = callback;
            manager.init(this);
        }
        @Override public void onServiceConnected(ComponentName name) {
            if (client != null) client.onServiceConnected(name);
        }
        @Override public void onServiceDisconnected(ComponentName name) {
            if (client != null) client.onServiceDisconnected(name);
        }
        @Override public boolean register() { return manager.register(Glyph.DEVICE_23112); }
        @Override public void show(int[] leds) throws GlyphException {
            if (output == Output.TOY) manager.setMatrixFrame(leds);
            else manager.setAppMatrixFrame(leds);
        }
        @Override public void close() throws GlyphException {
            if (output == Output.TOY) manager.turnOff();
            else manager.closeAppMatrix();
        }
        @Override public void disconnect() {
            // The SDK singleton retains its last callback even after unInit().
            client = null;
            if (manager != null) manager.unInit();
        }
    }

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable timeout = () -> finish(Error.UNAVAILABLE);
    private final Driver driver;
    private final Listener listener;
    private State state = State.IDLE;
    private int generation;

    GlyphSession(Driver driver, Listener listener) {
        this.driver = driver;
        this.listener = listener;
    }

    boolean active() { return state != State.IDLE; }
    boolean ready() { return state == State.READY || state == State.PLAYING; }

    void start() {
        if (active()) return;
        int id = ++generation;
        state = State.CONNECTING;
        listener.onChange(state, null);
        main.postDelayed(timeout, 5000);
        try {
            driver.connect(new GlyphMatrixManager.Callback() {
                @Override public void onServiceConnected(ComponentName name) {
                    main.post(() -> {
                        if (generation == id && state == State.CONNECTING) register();
                    });
                }
                @Override public void onServiceDisconnected(ComponentName name) {
                    main.post(() -> {
                        if (generation == id) finish(Error.DISCONNECTED);
                    });
                }
            });
        } catch (RuntimeException e) {
            Log.w("GlyphSession", "Could not bind to Glyph Matrix", e);
            finish(Error.UNAVAILABLE);
        }
    }

    private void register() {
        main.removeCallbacks(timeout);
        try {
            if (driver.register()) state = State.READY;
            else finish(Error.REJECTED);
        } catch (RuntimeException e) {
            Log.w("GlyphSession", "Phone (3) registration failed", e);
            finish(Error.REJECTED);
        }
    }

    void send(int[] frame) {
        if (!ready()) return;
        try {
            driver.show(frame);
        } catch (GlyphException | RuntimeException e) {
            Log.w("GlyphSession", "Frame rejected", e);
            finish(Error.OUTPUT);
            return;
        }
        // Do not indicate playback until the first successful write.
        if (state == State.READY) {
            state = State.PLAYING;
            listener.onChange(state, null);
        }
    }

    void stop() { finish(null); }

    private void finish(Error error) {
        if (!active()) return;
        generation++; // Ignore callbacks from a cancelled or previous bind.
        main.removeCallbacks(timeout);
        boolean registered = ready();
        state = State.IDLE;
        if (registered) {
            try {
                driver.close();
            } catch (GlyphException | RuntimeException e) {
                Log.w("GlyphSession", "Could not clear the matrix", e);
                if (error == null) error = Error.OUTPUT;
            }
        }
        try {
            driver.disconnect();
        } catch (RuntimeException e) {
            Log.w("GlyphSession", "Could not unbind from Glyph Matrix", e);
        }
        listener.onChange(state, error);
    }
}
