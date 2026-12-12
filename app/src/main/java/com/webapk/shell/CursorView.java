package com.webapk.shell;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Puntero tipo ratón que se mueve con las flechas del mando. */
public class CursorView extends View {

    private float x = -1, y = -1;
    private final float radius;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);

    public CursorView(Context c) {
        super(c);
        float d = getResources().getDisplayMetrics().density;
        radius = 12 * d;
        fill.setColor(0x88FFFFFF);
        stroke.setColor(0xFF000000);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(2 * d);
        dot.setColor(0xFFE53935);
        setClickable(false);
        setFocusable(false);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        if (x < 0 || x > w || y > h) {
            x = w / 2f;
            y = h / 2f;
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        c.drawCircle(x, y, radius, fill);
        c.drawCircle(x, y, radius, stroke);
        c.drawCircle(x, y, radius / 4f, dot);
    }

    public float getCursorX() { return x; }
    public float getCursorY() { return y; }

    /**
     * Mueve el cursor. Devuelve cuánto "se ha pasado" del borde {ox, oy}
     * para que la actividad haga scroll con eso.
     */
    public float[] move(float dx, float dy) {
        float nx = x + dx, ny = y + dy;
        float w = getWidth(), h = getHeight();
        float ox = 0, oy = 0;
        if (nx < 0) { ox = nx; nx = 0; }
        if (nx > w - 1) { ox = nx - (w - 1); nx = w - 1; }
        if (ny < 0) { oy = ny; ny = 0; }
        if (ny > h - 1) { oy = ny - (h - 1); ny = h - 1; }
        x = nx;
        y = ny;
        invalidate();
        return new float[]{ox, oy};
    }
}
