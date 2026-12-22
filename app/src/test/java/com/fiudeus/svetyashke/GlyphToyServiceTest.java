package com.fiudeus.svetyashke;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.PowerManager;
import android.os.RemoteException;
import android.view.View;
import android.widget.SeekBar;
import android.widget.TextView;

import com.nothing.ketchum.GlyphMatrixManager;
import com.nothing.ketchum.GlyphToy;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ServiceController;
import org.robolectric.shadows.ShadowPowerManager;

import java.time.Duration;
import java.util.Arrays;

import static com.fiudeus.svetyashke.MatrixEngine.Scene;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
public class GlyphToyServiceTest {
    private static final Intent TOY = new Intent("com.nothing.glyph.TOY");

    public static class Toy extends GlyphToyService {
        int connects, closes, disconnects, writes;
        int[] last;
        boolean defer, fail;
        GlyphMatrixManager.Callback connection;

        @Override GlyphSession.Driver createDriver() {
            return new GlyphSession.Driver() {
                public void connect(GlyphMatrixManager.Callback callback) {
                    connects++;
                    connection = callback;
                    if (!defer) callback.onServiceConnected(null);
                }
                public boolean register() { return true; }
                public void show(int[] frame) {
                    if (fail) throw new IllegalStateException("Output unavailable");
                    writes++;
                    last = frame.clone();
                }
                public void close() { closes++; }
                public void disconnect() { disconnects++; }
            };
        }
    }

    private ServiceController<Toy> service;
    private Toy toy;
    private Player player;
    private PowerManager.WakeLock cpu;

    @Before public void setup() {
        service = Robolectric.buildService(Toy.class).create();
        toy = service.get();
        player = (Player) toy.getApplication();
        cpu = ShadowPowerManager.getLatestWakeLock();
    }

    @After public void destroy() {
        service.destroy();
        assertFalse(cpu.isHeld());
    }

    private static void advance(long ms) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms));
    }

    private Messenger bind() {
        Messenger messenger = new Messenger(toy.onBind(TOY));
        advance(90);
        return messenger;
    }

    private static void send(Messenger messenger, String event) throws RemoteException {
        Message message = Message.obtain(null, GlyphToy.MSG_GLYPH_TOY);
        message.getData().putString(GlyphToy.MSG_GLYPH_TOY_DATA, event);
        messenger.send(message);
        advance(1);
    }

    @Test public void manifestIsDiscoverableByNothing() {
        var services = toy.getPackageManager().queryIntentServices(
                new Intent(TOY).setPackage(toy.getPackageName()),
                PackageManager.ResolveInfoFlags.of(PackageManager.GET_META_DATA));
        assertEquals(1, services.size());
        var info = services.get(0).serviceInfo;
        assertTrue(info.exported);
        assertEquals(GlyphToyService.class.getName(), info.name);
        String prefix = "com.nothing.glyph.toy.";
        assertEquals(1, info.metaData.getInt(prefix + "longpress"));
        assertEquals(1, info.metaData.getInt(prefix + "aod_support"));
        assertEquals(R.string.app_name, info.metaData.getInt(prefix + "name"));
        assertEquals(R.drawable.toy_preview, info.metaData.getInt(prefix + "image"));
    }

    @Test public void onlyChangeCyclesOncePerPressIncludingWraparound() throws Exception {
        Messenger messenger = bind();
        assertEquals(Scene.HORIZON, player.scene());
        send(messenger, GlyphToy.EVENT_ACTION_DOWN);
        send(messenger, GlyphToy.EVENT_ACTION_UP);
        send(messenger, "unknown");
        messenger.send(Message.obtain(null, GlyphToy.MSG_GLYPH_TOY));
        Message unrelated = Message.obtain(null, 99);
        unrelated.getData().putString(GlyphToy.MSG_GLYPH_TOY_DATA, GlyphToy.EVENT_CHANGE);
        messenger.send(unrelated);
        advance(2);
        assertEquals(Scene.HORIZON, player.scene());
        Scene[] scenes = Scene.values();
        for (int i = 1; i <= scenes.length; i++) {
            send(messenger, GlyphToy.EVENT_ACTION_DOWN);
            send(messenger, GlyphToy.EVENT_CHANGE);
            send(messenger, GlyphToy.EVENT_ACTION_UP);
            Scene expected = scenes[i % scenes.length];
            assertEquals(expected, player.scene());
            assertEquals(expected.name(), toy.getSharedPreferences("player", Context.MODE_PRIVATE)
                    .getString("scene", null));
        }
        assertEquals(1, toy.connects);
    }

    @Test public void screenOffAndAodRefreshPreserveAnimationWithoutParallelLoops() throws Exception {
        PowerManager power = toy.getSystemService(PowerManager.class);
        shadowOf(power).setIsInteractive(false);
        player.select(Scene.TESSERACT.ordinal());
        player.setBrightness(37);
        Messenger messenger = bind();
        assertTrue(cpu.isHeld());
        assertTrue(toy.writes > 0);
        int[] before = toy.last;
        advance(800);
        assertFalse(Arrays.equals(before, toy.last));
        assertTrue(Arrays.stream(toy.last).max().getAsInt() <= 758);
        send(messenger, GlyphToy.EVENT_AOD);
        send(messenger, GlyphToy.EVENT_AOD);
        assertEquals(Scene.TESSERACT, player.scene());
        assertEquals(37, player.brightness());
        int count = toy.writes;
        advance(400);
        assertEquals(10, toy.writes - count);
        send(messenger, GlyphToy.EVENT_CHANGE);
        assertEquals(Scene.GREATER_SEAL, player.scene());
        assertFalse(power.isInteractive());
        assertEquals(1, toy.connects);
        toy.onUnbind(TOY);
        assertFalse(cpu.isHeld());
        count = toy.writes;
        advance(500);
        assertEquals(count, toy.writes);
        assertEquals(1, toy.closes);
        assertEquals(1, toy.disconnects);
    }

    @Test public void wakeLeaseSurvivesFirstMinuteButEndsWithTheBinding() throws Exception {
        Messenger messenger = bind();
        shadowOf(toy.getSystemService(PowerManager.class)).setIsInteractive(false);
        advance(60_000);
        send(messenger, GlyphToy.EVENT_AOD);
        int count = toy.writes;
        advance(32_000);
        assertTrue(cpu.isHeld());
        assertEquals(800, toy.writes - count);
        assertEquals(1, toy.connects);
        assertFalse(toy.onUnbind(TOY));
        assertFalse(cpu.isHeld());
        count = toy.writes;
        send(messenger, GlyphToy.EVENT_AOD);
        advance(1000);
        assertEquals(count, toy.writes);
        assertFalse(cpu.isHeld());
    }

    @Test public void staleBinderAndLateConnectionCannotChangeAReselectedToy() throws Exception {
        toy.defer = true;
        Messenger first = bind();
        var old = toy.connection;
        toy.onUnbind(TOY);
        assertFalse(cpu.isHeld());
        toy.defer = false;
        Messenger second = bind();
        old.onServiceConnected(null);
        old.onServiceDisconnected(null);
        send(first, GlyphToy.EVENT_CHANGE);
        assertEquals(Scene.HORIZON, player.scene());
        send(second, GlyphToy.EVENT_CHANGE);
        assertEquals(Scene.SEAL, player.scene());
        assertEquals(2, toy.connects);
        assertTrue(cpu.isHeld());
        assertEquals(GlyphSession.State.PLAYING, player.toy());
    }

    @Test public void failedOutputReleasesCpuAndAodCanRecover() throws Exception {
        toy.fail = true;
        Messenger messenger = bind();
        assertFalse(cpu.isHeld());
        assertFalse(player.toyActive());
        toy.fail = false;
        send(messenger, GlyphToy.EVENT_AOD);
        advance(100);
        assertTrue(cpu.isHeld());
        assertTrue(toy.writes > 0);
        toy.connection.onServiceDisconnected(null);
        advance(5);
        assertFalse(cpu.isHeld());
        toy.onUnbind(TOY);
        advance(3000);
        assertEquals(2, toy.connects);
    }

    @Test public void toyTakesOverAndSurvivesActivityStopWithoutStaleSettings() throws Exception {
        try (var activity = Robolectric.buildActivity(MainActivityTest.Screen.class).setup()) {
            MainActivityTest.Screen screen = activity.get();
            screen.findViewById(R.id.next).performClick();
            ((SeekBar) screen.findViewById(R.id.brightness)).setProgress(33);
            View toggle = screen.findViewById(R.id.toggle);
            toggle.performClick();
            advance(100);
            assertTrue(screen.writes > 0);
            Messenger messenger = bind();
            assertEquals(1, screen.closes);
            assertEquals(33, player.brightness());
            assertEquals(Scene.SEAL, player.scene());
            assertFalse(screen.findViewById(R.id.matrix).getKeepScreenOn());
            int appWrites = screen.writes;
            int toyWrites = toy.writes;
            activity.pause().stop();
            send(messenger, GlyphToy.EVENT_CHANGE);
            advance(160);
            assertTrue(toy.writes > toyWrites);
            assertTrue(cpu.isHeld());
            assertEquals(0, toy.closes);
            activity.restart().start().resume().visible();
            advance(100);
            assertEquals(screen.getString(R.string.fire),
                    ((TextView) screen.findViewById(R.id.sceneName)).getText());
            assertEquals(appWrites, screen.writes);
            assertEquals(View.GONE, toggle.getVisibility());
            toy.onUnbind(TOY);
            assertEquals(View.VISIBLE, toggle.getVisibility());
            toggle.performClick();
            advance(120);
            assertTrue(screen.writes > appWrites);
        }
    }
}
