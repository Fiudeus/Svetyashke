package com.fiudeus.svetyashke;

import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.BadParcelableException;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.PowerManager;
import android.os.Process;
import android.os.SystemClock;

import com.nothing.ketchum.GlyphToy;

/** Nothing OS owns the binding. The display and CPU lease exist only during that binding. */
public class GlyphToyService extends Service {
    private static final long LEASE_MS = 90_000;
    private static final long RENEW_AFTER_MS = 60_000;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final MatrixEngine engine = new MatrixEngine();
    private final int[] frame = new int[MatrixEngine.AREA];
    private final Runnable tick = this::render;
    private final Runnable reconnect = this::ensurePlayback;
    private Player player;
    private GlyphSession glyph;
    private PowerManager.WakeLock cpu;
    private long renewAt;
    private int retries;
    private Handler events;

    @Override public void onCreate() {
        super.onCreate();
        player = (Player) getApplication();
        glyph = new GlyphSession(createDriver(), this::onSession);
        cpu = getSystemService(PowerManager.class).newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK, "Svetyashke:GlyphToy");
        cpu.setReferenceCounted(false);
    }

    GlyphSession.Driver createDriver() {
        return new GlyphSession.NothingDriver(this, GlyphSession.Output.TOY);
    }

    @Override public IBinder onBind(Intent intent) {
        if (events == null) {
            // A Messenger from a previous selection cannot change a newly bound toy.
            events = new Handler(Looper.getMainLooper()) {
                @Override public void handleMessage(Message message) {
                    if (events == this) handleToyEvent(message);
                }
            };
            retries = 0;
            ensurePlayback();
        }
        return new Messenger(events).getBinder();
    }

    private boolean fromToyHost(int uid) {
        if (uid == Process.myUid() || uid == Process.SYSTEM_UID) return true;
        PackageManager pm = getPackageManager();
        if (pm.checkSignatures(uid, Process.SYSTEM_UID) == PackageManager.SIGNATURE_MATCH) return true;
        String[] packages = pm.getPackagesForUid(uid);
        if (packages == null) return false;
        for (String name : packages) {
            if ("com.nothing.thirdparty".equals(name)) return true;
        }
        return false;
    }

    private void handleToyEvent(Message message) {
        if (message.what != GlyphToy.MSG_GLYPH_TOY || !fromToyHost(message.sendingUid)) return;
        Bundle data = message.peekData();
        if (data == null) return;
        String event;
        try {
            event = data.getString(GlyphToy.MSG_GLYPH_TOY_DATA);
        } catch (BadParcelableException malformed) {
            return;
        }
        if (GlyphToy.EVENT_CHANGE.equals(event)) {
            // Nothing OS recognises a long press. Down/up are not extra changes.
            player.next();
        } else if (!GlyphToy.EVENT_AOD.equals(event)) {
            return;
        }
        // AOD is a refresh signal. Keep the scene phase and the existing frame cadence.
        retries = 0;
        ensurePlayback();
    }

    private void ensurePlayback() {
        if (events == null) return;
        main.removeCallbacks(reconnect);
        if (!glyph.active()) glyph.start();
        main.removeCallbacks(tick);
        render();
    }

    private void onSession(GlyphSession.State state, GlyphSession.Error error) {
        player.setToy(state);
        if (state != GlyphSession.State.IDLE) return;
        main.removeCallbacks(tick);
        releaseCpu();
        if (events != null && (error == GlyphSession.Error.DISCONNECTED
                || error == GlyphSession.Error.UNAVAILABLE) && retries < 2) {
            main.postDelayed(reconnect, 1000L << retries++);
        }
    }

    private void render() {
        if (events == null || !glyph.active()) return;
        long now = SystemClock.uptimeMillis();
        long elapsed = SystemClock.elapsedRealtime();
        // Keep only the CPU awake. A stalled or abandoned loop cannot renew the timeout.
        if (elapsed >= renewAt) {
            cpu.acquire(LEASE_MS);
            renewAt = elapsed + RENEW_AFTER_MS;
        }
        if (glyph.ready()) {
            player.render(engine, frame);
            glyph.send(frame);
        }
        if (glyph.active()) {
            main.postAtTime(tick, Math.max(now + Player.PERIOD_MS, SystemClock.uptimeMillis() + 1));
        }
    }

    private void releaseCpu() {
        if (cpu.isHeld()) cpu.release();
        renewAt = 0;
    }

    private void stopToy() {
        if (events == null) return;
        events.removeCallbacksAndMessages(null);
        events = null;
        main.removeCallbacksAndMessages(null);
        glyph.stop();
        releaseCpu();
    }

    @Override public boolean onUnbind(Intent intent) {
        stopToy();
        return false;
    }

    @Override public void onDestroy() {
        stopToy();
        super.onDestroy();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        // Only a binding from the toy carousel should keep this service alive.
        stopSelfResult(startId);
        return START_NOT_STICKY;
    }
}
