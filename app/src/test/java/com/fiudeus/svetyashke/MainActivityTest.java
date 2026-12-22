package com.fiudeus.svetyashke;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.SeekBar;
import android.widget.GridLayout;
import android.widget.TextView;

import com.nothing.ketchum.GlyphMatrixManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.time.Duration;
import java.util.Arrays;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(qualifiers = "w412dp-h892dp-xxhdpi")
public class MainActivityTest {
    public static class Screen extends MainActivity {
        int writes;
        int closes;
        int[] last;
        @Override GlyphSession.Driver createDriver() {
            return new GlyphSession.Driver() {
                public void connect(GlyphMatrixManager.Callback callback) { callback.onServiceConnected(null); }
                public boolean register() { return true; }
                public void show(int[] frame) { writes++; last = frame.clone(); }
                public void close() { closes++; }
                public void disconnect() {}
            };
        }
    }

    public static class OlderSystem extends Screen {
        @Override public void startActivity(Intent intent) {
            throw new ActivityNotFoundException();
        }
    }

    @Test public void toyShortcutOpensNothingSettingsWithoutStartingAnAppSession() {
        try (var activity = Robolectric.buildActivity(Screen.class).setup()) {
            Screen screen = activity.get();
            screen.findViewById(R.id.toys).performClick();
            var component = shadowOf(screen).getNextStartedActivity().getComponent();
            assertEquals("com.nothing.thirdparty", component.getPackageName());
            assertEquals("com.nothing.thirdparty.matrix.toys.manager.ToysManagerActivity",
                    component.getClassName());
            assertEquals(0, screen.writes);
        }
    }

    @Test public void unavailableSettingsShortcutLeavesThePlayerUsable() {
        try (var activity = Robolectric.buildActivity(OlderSystem.class).setup()) {
            Screen screen = activity.get();
            screen.findViewById(R.id.toys).performClick();
            TextView hint = screen.findViewById(R.id.error);
            assertEquals(View.VISIBLE, hint.getVisibility());
            assertEquals(screen.getString(R.string.toys_unavailable), hint.getText());
            screen.findViewById(R.id.toggle).performClick();
            advance();
            assertTrue(screen.writes > 0);
            assertEquals(View.GONE, hint.getVisibility());
        }
    }

    private static void advance() {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(120));
    }

    @Test public void onlyStartEnablesOutputAndLeavingStopsIt() {
        try (var activity = Robolectric.buildActivity(Screen.class).setup()) {
            Screen screen = activity.get();
            TextView name = screen.findViewById(R.id.sceneName);
            View toggle = screen.findViewById(R.id.toggle);
            View matrix = screen.findViewById(R.id.matrix);
            screen.findViewById(R.id.previous).performClick();
            assertEquals(screen.getString(R.string.dna), name.getText());
            screen.findViewById(R.id.next).performClick();
            assertEquals(screen.getString(R.string.horizon), name.getText());
            advance();
            assertEquals(0, screen.writes);
            toggle.performClick();
            advance();
            assertTrue(screen.writes >= 2);
            assertTrue(matrix.getKeepScreenOn());
            ViewGroup scenes = screen.findViewById(R.id.scenes);
            assertEquals(MatrixEngine.Scene.values().length, scenes.getChildCount());
            ((ViewGroup) scenes.getChildAt(2)).getChildAt(0).performClick();
            ((SeekBar) screen.findViewById(R.id.brightness)).setProgress(35);
            advance();
            assertEquals(screen.getString(R.string.fire), name.getText());
            assertTrue(Arrays.stream(screen.last).max().getAsInt() <= 717);
            toggle.performClick();
            assertEquals(1, screen.closes);
            assertFalse(matrix.getKeepScreenOn());
            toggle.performClick();
            advance();
            activity.pause().stop();
            assertEquals(2, screen.closes);
            int count = screen.writes;
            advance();
            activity.restart().start().resume().visible();
            advance();
            assertEquals(count, screen.writes);
            assertEquals(screen.getString(R.string.fire), name.getText());
            assertFalse(matrix.getKeepScreenOn());
        }
    }

    @Test public void selectedSceneAndLevelSurviveRecreationButPlaybackDoesNot() {
        try (var activity = Robolectric.buildActivity(Screen.class).setup()) {
            Screen screen = activity.get();
            screen.findViewById(R.id.next).performClick();
            ((SeekBar) screen.findViewById(R.id.brightness)).setProgress(43);
            screen.findViewById(R.id.toggle).performClick();
            advance();
            activity.recreate();
            advance();
            Screen restored = activity.get();
            TextView title = restored.findViewById(R.id.sceneName);
            assertEquals(screen.getString(R.string.seal), title.getText());
            assertEquals(43, ((SeekBar) restored.findViewById(R.id.brightness)).getProgress());
            assertEquals(0, restored.writes);
        }
    }

    @Test public void allTwelveScenesCanBeSelectedDuringOneContinuousSession() {
        try (var activity = Robolectric.buildActivity(Screen.class).setup()) {
            Screen screen = activity.get();
            GridLayout scenes = screen.findViewById(R.id.scenes);
            assertEquals(6, scenes.getColumnCount());
            assertEquals(12, scenes.getChildCount());
            screen.findViewById(R.id.toggle).performClick();
            for (int i = 0; i < scenes.getChildCount(); i++) {
                View thumb = ((ViewGroup) scenes.getChildAt(i)).getChildAt(0);
                int writes = screen.writes;
                int[] before = screen.last;
                thumb.performClick();
                advance();
                TextView title = screen.findViewById(R.id.sceneName);
                assertEquals(thumb.getContentDescription().toString(), title.getText().toString());
                assertTrue(thumb.isSelected());
                assertTrue(screen.writes > writes);
                assertFalse(Arrays.equals(before, screen.last));
                assertEquals(0, screen.closes);
            }
            screen.findViewById(R.id.next).performClick();
            assertEquals(screen.getString(R.string.horizon),
                    ((TextView) screen.findViewById(R.id.sceneName)).getText());
            screen.findViewById(R.id.toggle).performClick();
            assertEquals(1, screen.closes);
        }
    }
}
