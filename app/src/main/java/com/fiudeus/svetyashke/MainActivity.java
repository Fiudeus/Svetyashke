package com.fiudeus.svetyashke;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Insets;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import static com.fiudeus.svetyashke.MatrixEngine.Scene;

public class MainActivity extends Activity {
    private static final Scene[] SCENES = Scene.values();
    private final MatrixEngine engine = new MatrixEngine();
    private final int[] frame = new int[MatrixEngine.AREA];
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::render;
    private final GlyphMatrixView[] thumbnails = new GlyphMatrixView[SCENES.length];
    private GlyphMatrixView preview;
    private TextView title, percent, status, error, toggleLabel;
    private View toggle;
    private final GradientDrawable statusLight = new GradientDrawable();
    private GlyphSession glyph;
    private Player player;
    private final Runnable playerChanged = this::refreshPlayer;
    private SeekBar slider;
    private Scene selected;
    private GlyphSession.State lastToy;
    private boolean visible;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (android.os.Build.VERSION.SDK_INT < 35) enableEdgeToEdge();
        setContentView(R.layout.activity_main);
        findViewById(R.id.root).setOnApplyWindowInsetsListener((view, insets) -> {
            Insets safe = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            int extra = Math.max(0, (getWindowManager().getCurrentWindowMetrics().getBounds().width()
                    - safe.left - safe.right - dp(500)) / 2);
            view.setPadding(safe.left + extra, safe.top, safe.right + extra, safe.bottom);
            return insets;
        });

        player = (Player) getApplication();
        preview = findViewById(R.id.matrix);
        title = findViewById(R.id.sceneName);
        percent = findViewById(R.id.percent);
        status = findViewById(R.id.status);
        error = findViewById(R.id.error);
        toggle = findViewById(R.id.toggle);
        toggleLabel = findViewById(R.id.toggleLabel);
        statusLight.setShape(GradientDrawable.OVAL);
        findViewById(R.id.statusLight).setBackground(statusLight);
        glyph = new GlyphSession(createDriver(), this::updateSession);
        updateSession(GlyphSession.State.IDLE, null);
        addThumbnails();

        findViewById(R.id.previous).setOnClickListener(v -> player.select(player.scene().ordinal() - 1));
        findViewById(R.id.next).setOnClickListener(v -> player.next());
        findViewById(R.id.toys).setOnClickListener(v -> openToys());
        toggle.setOnClickListener(v -> {
            if (player.toyActive()) return;
            if (glyph.active()) glyph.stop();
            else glyph.start();
        });
        slider = findViewById(R.id.brightness);
        slider.setProgress(player.brightness());
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                player.setBrightness(value);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
    }

    private void openToys() {
        Intent manager = new Intent().setClassName("com.nothing.thirdparty",
                "com.nothing.thirdparty.matrix.toys.manager.ToysManagerActivity");
        try {
            startActivity(manager);
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            error.setText(R.string.toys_unavailable);
            error.setVisibility(View.VISIBLE);
        }
    }

    @SuppressWarnings("deprecation")
    private void enableEdgeToEdge() {
        getWindow().setDecorFitsSystemWindows(false);
    }

    GlyphSession.Driver createDriver() {
        return new GlyphSession.NothingDriver(this, GlyphSession.Output.APP);
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private int label(Scene scene) {
        return switch (scene) {
            case HORIZON -> R.string.horizon;
            case SEAL -> R.string.seal;
            case FIRE -> R.string.fire;
            case STARS -> R.string.stars;
            case PULSAR -> R.string.pulsar;
            case EYE -> R.string.eye;
            case SUPERNOVA -> R.string.supernova;
            case TESSERACT -> R.string.tesseract;
            case GREATER_SEAL -> R.string.greater_seal;
            case PORTAL -> R.string.portal;
            case RIFT -> R.string.rift;
            case DNA -> R.string.dna;
        };
    }

    private void addThumbnails() {
        GridLayout strip = findViewById(R.id.scenes);
        int columns = strip.getColumnCount();
        for (Scene scene : SCENES) {
            int index = scene.ordinal();
            GlyphMatrixView thumb = new GlyphMatrixView(this, null);
            thumb.setBackgroundResource(R.drawable.thumb_bg);
            int inset = dp(6);
            thumb.setPadding(inset, inset, inset, inset);
            thumb.setContentDescription(getString(label(scene)));
            thumb.setFocusable(true);
            thumb.setOnClickListener(v -> player.select(index));
            engine.draw(scene, scene.thumbnailTime, 100, frame);
            thumb.setFrame(frame);
            thumbnails[index] = thumb;
            FrameLayout slot = new FrameLayout(this);
            slot.setPadding(dp(2), 0, dp(2), 0);
            int wrap = FrameLayout.LayoutParams.WRAP_CONTENT;
            slot.addView(thumb, new FrameLayout.LayoutParams(wrap, wrap, Gravity.CENTER));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                    GridLayout.spec(index / columns),
                    GridLayout.spec(index % columns, GridLayout.FILL, 1f));
            lp.width = 0;
            lp.height = dp(58);
            strip.addView(slot, lp);
        }
    }

    private void refreshPlayer() {
        if (selected != player.scene()) {
            selected = player.scene();
            title.setText(label(selected));
            for (int i = 0; i < thumbnails.length; i++) thumbnails[i].setSelected(i == selected.ordinal());
        }
        slider.setProgress(player.brightness());
        percent.setText(getString(R.string.level, player.brightness()));
        if (lastToy != player.toy()) {
            lastToy = player.toy();
            // The SDK exposes one manager and one callback. Hand it off before the toy binds.
            if (player.toyActive()) glyph.stop();
            if (!glyph.active()) updateSession(GlyphSession.State.IDLE, null);
        }
    }

    private void updateSession(GlyphSession.State state, GlyphSession.Error issue) {
        boolean toy = player.toyActive();
        toggle.setVisibility(toy ? View.GONE : View.VISIBLE);
        if (toy) state = player.toy();
        boolean idle = state == GlyphSession.State.IDLE;
        boolean playing = state == GlyphSession.State.PLAYING;
        toggle.setActivated(!idle);
        toggleLabel.setText(idle ? R.string.start : playing ? R.string.stop : R.string.cancel);
        toggleLabel.setCompoundDrawablesRelativeWithIntrinsicBounds(
                idle ? R.drawable.ic_play : R.drawable.ic_stop, 0, 0, 0);
        toggle.setContentDescription(toggleLabel.getText());
        int playingLabel = toy ? R.string.toy_active : R.string.playing;
        status.setText(idle ? R.string.preview : playing ? playingLabel : R.string.connecting);
        statusLight.setColor(getColor(idle ? R.color.muted : R.color.signal));
        preview.setKeepScreenOn(playing && !toy);
        error.setVisibility(issue == null ? View.GONE : View.VISIBLE);
        if (issue != null) {
            error.setText(switch (issue) {
                case UNAVAILABLE -> R.string.unavailable;
                case DISCONNECTED -> R.string.disconnected;
                case REJECTED -> R.string.rejected;
                case OUTPUT -> R.string.output_error;
            });
        }
    }

    private void render() {
        if (!visible) return;
        long now = SystemClock.uptimeMillis();
        player.render(engine, frame);
        preview.setFrame(frame);
        glyph.send(frame);
        main.postAtTime(tick, Math.max(now + Player.PERIOD_MS, SystemClock.uptimeMillis() + 1));
    }

    @Override protected void onStart() {
        super.onStart();
        player.observe(playerChanged);
        refreshPlayer();
        visible = true;
        render();
    }

    @Override protected void onStop() {
        visible = false;
        main.removeCallbacks(tick);
        glyph.stop();
        player.removeObserver(playerChanged);
        super.onStop();
    }
}
