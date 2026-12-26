package app.maya.live;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

public class ItachiEyeView extends View {
    private final Paint outerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint irisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();

    private float angle = 0f;
    private float pulse = 0f;
    private int state = 0; // 0 = idle, 1 = listening, 2 = speaking

    public ItachiEyeView(Context context) {
        super(context);
        outerPaint.setStyle(Paint.Style.STROKE);
        outerPaint.setStrokeWidth(6f);
        outerPaint.setColor(Color.parseColor("#FF2A4A"));

        irisPaint.setStyle(Paint.Style.FILL);
        irisPaint.setColor(Color.parseColor("#FF2A4A"));

        glowPaint.setStyle(Paint.Style.STROKE);
        glowPaint.setStrokeWidth(14f);
        glowPaint.setColor(Color.parseColor("#44FF2A4A"));

        bgPaint.setColor(Color.parseColor("#CC0A0C12"));
    }

    public void setState(int s) {
        this.state = s;
        postInvalidate();
    }

    public void setPulse(float p) {
        this.pulse = Math.max(0f, Math.min(1f, p));
        postInvalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float baseR = Math.min(cx, cy) * 0.72f;
        float r = baseR + (state > 0 ? pulse * 14f : (float) Math.sin(angle * 0.05f) * 3f);

        canvas.drawCircle(cx, cy, r + 10f, bgPaint);

        glowPaint.setColor(state == 2 ? Color.parseColor("#66FF4D6D") :
                           state == 1 ? Color.parseColor("#6600E5FF") :
                                        Color.parseColor("#44FF2A4A"));
        canvas.drawCircle(cx, cy, r, glowPaint);

        outerPaint.setColor(state == 1 ? Color.parseColor("#00E5FF") : Color.parseColor("#FF2A4A"));
        outerPaint.setStrokeWidth(5f);
        canvas.drawCircle(cx, cy, r, outerPaint);

        oval.set(cx - r * 0.62f, cy - r * 0.62f, cx + r * 0.62f, cy + r * 0.62f);
        outerPaint.setStrokeWidth(4f);
        for (int i = 0; i < 3; i++) {
            canvas.drawArc(oval, angle + (i * 120f), 65f, false, outerPaint);
        }

        irisPaint.setColor(state == 1 ? Color.parseColor("#00E5FF") : Color.parseColor("#FF2A4A"));
        canvas.drawCircle(cx, cy, r * (0.20f + pulse * 0.08f), irisPaint);

        angle += (state == 0 ? 1.2f : state == 1 ? 3.5f : 5.5f);
        if (angle >= 360f) angle -= 360f;
        postInvalidateOnAnimation();
    }
}
