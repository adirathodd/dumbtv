package tv.dumbtv.home;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.provider.Settings;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewOutlineProvider;

/**
 * Layout › Top shelf: a large panel for the focused app, drawn in one pass. A flat field of the
 * app's colour, its banner (or icon) on the right at no more than twice its size, its name on the
 * left. Moving to another app cross-fades from the last one.
 */
final class Shelf extends View {
    private static final long FADE_MS = 250;
    private static final ArgbEvaluator ARGB = new ArgbEvaluator();

    private final Paint fill = new Paint();
    private final TextPaint name = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final int pad;
    private Item now, before;
    private CharSequence nowName, beforeName;
    private float mix = 1f;
    private ValueAnimator fade;

    Shelf(Context c) {
        super(c);
        pad = Ui.dp(c, 56);
        name.setTypeface(Ui.LIGHT);
        name.setTextSize(Ui.dp(c, 40));
        final float radius = Ui.dp(c, 14);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius);
            }
        });
        setClipToOutline(true);
    }

    /** Shows {@code it} under {@code title} (the owner's rename), fading from the app before; null keeps the last. */
    void show(Item it, CharSequence title) {
        if (it == null || it == now && title.equals(nowName)) return;
        if (fade != null) fade.cancel();
        before = now;
        beforeName = nowName;
        now = it;
        nowName = title;
        if (before == null || Settings.Global.getFloat(getContext().getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f) {
            mix = 1f;
            invalidate();
            return;
        }
        mix = 0f;
        fade = ValueAnimator.ofFloat(0f, 1f).setDuration(FADE_MS);
        fade.addUpdateListener(a -> {
            mix = (float) a.getAnimatedValue();
            invalidate();
        });
        fade.start();
    }

    /** Redraws when {@code it}'s colour or art arrived after it was shown. */
    void refresh(Item it) {
        if (it != null && (it == now || it == before)) invalidate();
    }

    private static int color(Item it) {
        return it == null || it.backgroundColor == 0 ? FocusColor.FALLBACK : it.backgroundColor;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (now == null) return;
        int bg = mix >= 1f ? color(now) : (int) ARGB.evaluate(mix, color(before), color(now));
        fill.setColor(bg);
        canvas.drawRect(0, 0, getWidth(), getHeight(), fill);
        if (mix < 1f) drawApp(canvas, before, beforeName, bg, 1f - mix);
        drawApp(canvas, now, nowName, bg, mix);
    }

    private void drawApp(Canvas canvas, Item it, CharSequence title, int bg, float alpha) {
        if (it == null) return;
        int w = getWidth(), h = getHeight(), a = Math.round(alpha * 255);
        Drawable art = it.banner != null ? it.banner : it.icon;
        if (art != null) {
            // Tiles share these drawables: restore the alpha they had.
            int[] size = GridGeometry.fit(art.getIntrinsicWidth(), art.getIntrinsicHeight(),
                    w / 2 - pad, h * 8 / 10);
            int left = w - pad - size[0], top = (h - size[1]) / 2;
            int old = art.getAlpha();
            art.setBounds(left, top, left + size[0], top + size[1]);
            art.setAlpha(a);
            art.draw(canvas);
            art.setAlpha(old);
        }
        name.setColor(Ui.ink(bg));
        name.setAlpha(a);
        CharSequence line = TextUtils.ellipsize(title, name, w / 2f - pad, TextUtils.TruncateAt.END);
        canvas.drawText(line, 0, line.length(), pad, h / 2f - (name.ascent() + name.descent()) / 2, name);
    }
}
