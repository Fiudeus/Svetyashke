package com.fiudeus.svetyashke;

import android.content.ComponentName;
import android.content.Intent;
import android.os.Binder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;

import com.nothing.ketchum.Glyph;
import com.nothing.ketchum.GlyphToy;
import com.nothing.thirdparty.IGlyphService;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.time.Duration;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

/** Exercise the real SDK, replacing only the Nothing OS service behind its Android binder. */
@RunWith(RobolectricTestRunner.class)
public class MatrixChannelsTest {
    static class Matrix extends IGlyphService.Default {
        int appFrames, toyFrames, appCloses, registrations;
        @Override public boolean registerMatrixSDK(String target) {
            assertEquals(Glyph.DEVICE_23112, target);
            registrations++;
            return true;
        }
        @Override public void setAppMatrixColors(int[] frame) {
            assertEquals(625, frame.length);
            appFrames++;
        }
        @Override public void closeAppMatrix() { appCloses++; }
        @Override public void setMatrixColors(int[] frame) {
            assertEquals(625, frame.length);
            toyFrames++;
        }
    }

    private static void advance() {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(120));
    }

    @Test public void appAndToyUseSeparateSdkChannelsAndCanTakeTurns() throws Exception {
        var app = shadowOf(RuntimeEnvironment.getApplication());
        Matrix matrix = new Matrix();
        Binder binder = new Binder();
        binder.attachInterface(matrix, IGlyphService.DESCRIPTOR);
        app.setUnbindServiceCallsOnServiceDisconnected(false);
        app.setComponentNameAndServiceForBindService(
                new ComponentName("com.nothing.thirdparty", "com.nothing.thirdparty.GlyphService"), binder);
        var controller = Robolectric.buildService(GlyphToyService.class).create();
        try (var activity = Robolectric.buildActivity(MainActivity.class).setup()) {
            var toggle = activity.get().findViewById(R.id.toggle);
            toggle.performClick();
            advance();
            assertTrue(matrix.appFrames > 0);
            assertEquals(0, matrix.toyFrames);
            int count = matrix.appFrames;
            var toy = controller.get();
            Intent selection = new Intent("com.nothing.glyph.TOY");
            Messenger remote = new Messenger(toy.onBind(selection));
            advance();
            assertEquals(1, matrix.appCloses);
            assertEquals(count, matrix.appFrames);
            assertTrue(matrix.toyFrames > 0);
            Message change = Message.obtain(null, GlyphToy.MSG_GLYPH_TOY);
            change.getData().putString(GlyphToy.MSG_GLYPH_TOY_DATA, GlyphToy.EVENT_CHANGE);
            remote.send(change);
            advance();
            assertEquals(MatrixEngine.Scene.SEAL, ((Player) toy.getApplication()).scene());
            toy.onUnbind(selection);
            toggle.performClick();
            advance();
            assertTrue(matrix.appFrames > count);
            assertEquals(3, matrix.registrations);
        } finally {
            controller.destroy();
        }
    }
}
