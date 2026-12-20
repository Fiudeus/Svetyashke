package com.fiudeus.svetyashke;

import android.os.Looper;
import com.nothing.ketchum.GlyphMatrixManager;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import java.time.Duration;

import static com.fiudeus.svetyashke.GlyphSession.State.*;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
public class GlyphSessionTest {
    private static class FakeDriver implements GlyphSession.Driver {
        GlyphMatrixManager.Callback callback;
        int registrations, writes, closes, disconnects;
        boolean accept = true, failWrite;
        @Override public void connect(GlyphMatrixManager.Callback cb) { callback = cb; }
        @Override public boolean register() { registrations++; return accept; }
        @Override public void show(int[] frame) {
            if (failWrite) throw new IllegalStateException();
            writes++;
        }
        @Override public void close() { closes++; }
        @Override public void disconnect() { disconnects++; }
    }

    private final FakeDriver driver = new FakeDriver();
    private final int[] frame = new int[625];
    private GlyphSession session;
    private GlyphSession.State status;
    private GlyphSession.Error error;

    @Before public void setup() {
        session = new GlyphSession(driver, (s, e) -> { status = s; error = e; });
    }

    private void connect() {
        session.start();
        driver.callback.onServiceConnected(null);
        shadowOf(Looper.getMainLooper()).idle();
    }

    @Test public void firstFrameStartsPlaybackAndStopIsIdempotent() {
        session.send(frame);
        connect();
        assertEquals(CONNECTING, status);
        assertEquals(0, driver.writes);
        session.send(frame);
        assertEquals(PLAYING, status);
        session.stop();
        session.stop();
        session.send(frame);
        assertEquals(IDLE, status);
        assertEquals(1, driver.closes);
        assertEquals(1, driver.writes);
        assertEquals(1, driver.disconnects);
    }

    @Test public void cancelledConnectionCannotAffectNextSession() {
        session.start();
        GlyphMatrixManager.Callback stale = driver.callback;
        session.stop();
        connect();
        stale.onServiceConnected(null);
        stale.onServiceDisconnected(null);
        shadowOf(Looper.getMainLooper()).idle();
        session.send(frame);
        assertEquals(1, driver.registrations);
        assertEquals(PLAYING, status);
        session.stop();
    }

    @Test public void timeoutDoesNotClaimDisplay() {
        session.start();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(6));
        assertFalse(session.active());
        assertEquals(GlyphSession.Error.UNAVAILABLE, error);
        assertEquals(0, driver.closes);
        assertEquals(1, driver.disconnects);
    }

    @Test public void failedRegistrationIsRecoverable() {
        driver.accept = false;
        connect();
        assertEquals(GlyphSession.Error.REJECTED, error);
        assertFalse(session.active());
        driver.accept = true;
        connect();
        driver.failWrite = true;
        session.send(frame);
        assertEquals(GlyphSession.Error.OUTPUT, error);
        assertFalse(session.active());
        assertEquals(1, driver.closes);
        assertEquals(2, driver.disconnects);
    }
}
