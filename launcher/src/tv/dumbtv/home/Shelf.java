package tv.dumbtv.home;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.provider.Settings;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;

/**
 * Layout › Top shelf: a full-width panel for the focused app, drawn in one pass. The app's colour
 * fills it and fades into the page at the bottom; its banner (or icon) sits on the right with
 * rounded corners, at no more than twice its size; its name on the left. Moving to another app
 * cross-fades from the last one.
 *
 * <p>Everything a frame needs (gradient, art paint, shortened name) is built once per app, size
 * and art change, on the first frame after it, never on every frame: a Fire TV Stick has little
 * memory to churn.
 */
final class Shelf extends View {
    private static final long FADE_MS = 250;
    /** The colour stays solid down to here, then fades out. */
    private static final float SOLID = 0.72f;

    /** One app as the shelf draws it. */
    private final class Side {
        final Item it;
        final CharSequence title;
        int color;
        LinearGradient fill;
        Bitmap bitmap;
        final Paint art = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        Drawable plain;
        final RectF box = new RectF();
        CharSequence line;
        int builtW = -1, builtH, builtInset;

        Side(Item it, CharSequence title) {
            this.it = it;
            this.title = title;
        }

        /** Rebuilds what depends on the item's art and colour or on the view's size. */
        void build(int w, int h) {
            color = it.backgroundColor == 0 ? FocusColor.FALLBACK : it.backgroundColor;
            fill = new LinearGradient(0, 0, 0, h, new int[] {color, color, color & 0x00FFFFFF},
                    new float[] {0f, SOLID, 1f}, Shader.TileMode.CLAMP);
            Drawable d = it.banner != null ? it.banner : it.icon;
            bitmap = null;
            plain = null;
            art.setShader(null);
            if (d != null) {
                int bottom = Math.round(h * SOLID);
                int[] size = GridGeometry.fit(d.getIntrinsicWidth(), d.getIntrinsicHeight(),
                        w / 2 - pad, (bottom - inset) * 8 / 10);
                float left = w - pad - size[0], top = inset + (bottom - inset - size[1]) / 2f;
                box.set(left, top, left + size[0], top + size[1]);
                if (d instanceof BitmapDrawable && ((BitmapDrawable) d).getBitmap() != null) {
                    // Its own paint on the shared bitmap: the tiles' drawable is never touched.
                    bitmap = ((BitmapDrawable) d).getBitmap();
                    BitmapShader s = new BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                    Matrix m = new Matrix();
                    m.setRectToRect(new RectF(0, 0, bitmap.getWidth(), bitmap.getHeight()), box,
                            Matrix.ScaleToFit.FILL);
                    s.setLocalMatrix(m);
                    art.setShader(s);
                } else if (d.getConstantState() != null) {
                    // Not a bitmap (an adaptive icon): a private copy, so its alpha is ours.
                    plain = d.getConstantState().newDrawable(getResources()).mutate();
                    plain.setBounds(Math.round(box.left), Math.round(box.top),
                            Math.round(box.right), Math.round(box.bottom));
                }
            }
            name.setColor(Ui.ink(color));
            line = TextUtils.ellipsize(title, name, w / 2f - pad * 1.5f, TextUtils.TruncateAt.END);
            builtW = w;
            builtH = h;
            builtInset = inset;
        }

        void draw(Canvas canvas, int w, int h, int alpha) {
            if (builtW != w || builtH != h || builtInset != inset) build(w, h);
            fillPaint.setShader(fill);
            fillPaint.setAlpha(alpha);
            canvas.drawRect(0, 0, w, h, fillPaint);
            if (bitmap != null) {
                art.setAlpha(alpha);
                canvas.drawRoundRect(box, radius, radius, art);
            } else if (plain != null) {
                plain.setAlpha(alpha);
                plain.draw(canvas);
            }
            name.setColor(Ui.ink(color));
            name.setAlpha(alpha);
            float mid = inset + (h * SOLID - inset) / 2f;
            canvas.drawText(line, 0, line.length(), pad, mid - (name.ascent() + name.descent()) / 2, name);
        }
    }

    private final Paint fillPaint = new Paint();
    private final TextPaint name = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final int pad;
    private final float radius;
    /** Height at the top that the clock and controls cover. */
    private int inset;
    private Side now, before;
    private int mix = 255;
    private ValueAnimator fade;

    Shelf(Context c) {
        super(c);
        pad = Ui.dp(c, 56);
        radius = Ui.dp(c, 14);
        name.setTypeface(Ui.LIGHT);
        name.setTextSize(Ui.dp(c, 40));
    }

    /** The height at the top the clock and controls sit on; the app is drawn below it. */
    void setInset(int px) {
        if (px == inset) return;
        inset = px;
        invalidate();
    }

    /** Shows {@code it} under {@code title} (the owner's rename), fading from the app before; null keeps the last. */
    void show(Item it, CharSequence title) {
        if (it == null || now != null && it == now.it && title.equals(now.title)) return;
        if (fade != null) fade.cancel();
        before = now;
        now = new Side(it, title);
        if (before == null || Settings.Global.getFloat(getContext().getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f) {
            before = null;
            mix = 255;
            invalidate();
            return;
        }
        mix = 0;
        fade = ValueAnimator.ofFloat(0f, 1f).setDuration(FADE_MS);
        fade.addUpdateListener(a -> {
            mix = Math.round(a.getAnimatedFraction() * 255);
            if (mix == 255) before = null;
            invalidate();
        });
        fade.start();
    }

    /** Redraws when {@code it}'s colour or art arrived after it was shown. */
    void refresh(Item it) {
        for (Side s : new Side[] {now, before}) {
            if (s != null && s.it == it) {
                s.builtW = -1;
                invalidate();
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        if (now == null || w == 0) return;
        // The app before stays opaque underneath while the new one fades in over it.
        if (before != null && mix < 255) before.draw(canvas, w, h, 255);
        now.draw(canvas, w, h, mix);
    }
}
