package share.waifu;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.BatteryManager;
import android.os.SystemClock;
import android.text.format.DateFormat;
import android.view.View;

import java.util.Date;

final class CityView extends View {
    private final Bitmap[] blocks = {load(R.drawable.district), load(R.drawable.station)};
    private final Bitmap sky = load(R.drawable.skyline);
    private final Bitmap sylvie = load(R.drawable.sylvie);
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF block = new RectF();
    private final RectF panorama = new RectF();
    private final RectF tile = new RectF(0,0,1000,1000);
    private final String[][] captions = new String[2][10];
    private final SharedPreferences preferences;
    private final int[][] positions;
    private final Path towers = new Path();
    private final Path station = new Path();
    private final CityTraffic traffic = new CityTraffic();
    private final Matrix leftBoard = panel(111,101, 482,151, 482,266, 111,246);
    private final Matrix rightBoard = panel(739,106, 874,73, 874,230, 739,248);
    private long nextUpdate;
    private String clock, date, charge;
    private boolean running;
    final RectF portrait = new RectF();
    float offset;

    CityView(Context context, SharedPreferences prefs, int[][] positions, int page) {
        super(context);
        preferences = prefs;
        this.positions = positions;
        offset = page;
        ink.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        ink.setTextAlign(Paint.Align.CENTER);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        // Trace the inner edges of the facades in the artwork's 1000-unit coordinate system.
        outline(0,0, 343,0, 343,42, 396,42, 396,92, 500,126, 500,286,
            451,286, 451,605, 468,605, 468,726, 448,726, 448,812, 427,812, 427,1000, 0,1000);
        outline(1000,0, 843,0, 843,32, 749,61, 749,91, 720,97, 720,269,
            665,312, 657,467, 696,467, 696,638, 652,662, 652,757,
            672,768, 672,1000, 1000,1000);
        station.moveTo(493, 336);
        station.lineTo(499, 310);
        station.lineTo(533, 295);
        station.lineTo(535, 267);
        station.lineTo(599, 268);
        station.lineTo(602, 293);
        station.lineTo(650, 310);
        station.lineTo(658, 345);
        station.lineTo(625, 366);
        station.lineTo(625, 479);
        station.lineTo(522, 479);
        station.lineTo(522, 364);
        station.close();
        refresh();
    }

    private void outline(float... points) {
        towers.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) towers.lineTo(points[i], points[i+1]);
        towers.close();
    }

    private Bitmap load(int asset) {
        return BitmapFactory.decodeResource(getResources(), asset);
    }

    void refresh() {
        for (int p = 0; p < 2; p++) {
            for (int i = 0; i < 10; i++) {
                captions[p][i] = preferences.getString("sign_" + p + "_" + i + "_caption", null);
            }
        }
        nextUpdate = 0;
        invalidate();
    }

    void resize(int w, int h, int top, int bottom) {
        float width = Math.min(w, h * 1.36f);
        float height = Math.min(h, w * 1.4f);
        float x = (w - width) / 2;
        float y = Math.max(0, h - height - bottom - 0.045f * h);
        block.set(x, y, x + width, y + height);
        float skyWidth = Math.max(1.42f * w, 1.20f * h);
        float skyLeft = .59f * w - .395f * skyWidth;
        skyLeft = Math.min(0, Math.max(w * 1.2f - skyWidth, skyLeft));
        panorama.set(skyLeft, 0, skyLeft + skyWidth, h);
        float size = Math.min(width * .26f, height * .32f);
        portrait.set(0, h - size * sylvie.getHeight() / sylvie.getWidth(), size, h);
        invalidate();
    }

    RectF target(int i, int min) {
        float x = i == 8 ? 295 : i == 9 ? 807 : positions[i][0];
        float y = i == 8 ? 183 : i == 9 ? 164 : positions[i][1];
        float halfW = Math.max(min, block.width() * (i == 8 ? .39f : i == 9 ? .15f : .127f)) / 2;
        float halfH = Math.max(min, block.height() * (i >= 8 ? .155f : .117f)) / 2;
        x = block.left + block.width() * x / 1000;
        y = block.top + block.height() * y / 1000;
        return new RectF(x-halfW, y-halfH, x+halfW, y+halfH);
    }

    @Override public void onVisibilityAggregated(boolean visible) {
        super.onVisibilityAggregated(visible);
        running = visible;
        if (visible) refresh();
    }

    @Override protected void onDraw(Canvas c) {
        if (block.isEmpty()) return;
        long ms = SystemClock.uptimeMillis();
        boolean animate = running && ValueAnimator.areAnimatorsEnabled();
        float seconds = animate ? (ms % 86400000L) / 1000f : 0;
        if (ms >= nextUpdate) {
            Date now = new Date();
            clock = DateFormat.format("HH:mm", now).toString();
            date = DateFormat.format("dd.MM", now).toString();
            int level = getContext().getSystemService(BatteryManager.class)
                .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
            charge = level >= 0 && level <= 100 ? "ЗАРЯД  " + level + "%" : "WAIFUSHARE";
            nextUpdate = ms + 1000;
        }
        c.save();
        c.translate(-offset * getWidth() * .19f, 0);
        c.drawBitmap(sky, null, panorama, ink);
        c.restore();
        traffic.distant(c, seconds, getWidth(), getHeight(), offset);
        for (int p = 0; p < 2; p++) {
            float shift = (p-offset) * getWidth();
            if (Math.abs(shift) >= getWidth()) continue;
            c.save();
            c.translate(block.left + shift, block.top);
            c.scale(block.width()/1000, block.height()/1000);
            c.save();
            if (p == 1) {
                traffic.stationBase(c);
                c.save();
                c.clipPath(station);
                c.drawBitmap(blocks[p], null, tile, ink);
                c.restore();
            }
            c.clipPath(towers);
            c.drawBitmap(blocks[p], null, tile, ink);
            c.restore();
            if (block.top > 0) traffic.rooftops(c, seconds + p);
            traffic.local(c, seconds + 7*p, p);
            renderBoards(c, p);
            c.restore();
        }
        if (block.width() == getWidth() && offset > 0 && offset < 1) {
            traffic.joint(c, getWidth() * (1-offset), block);
        }
        traffic.foreground(c, seconds, getWidth(), getHeight(), offset);
        ink.setColor(Color.WHITE);
        c.drawBitmap(sylvie, null, portrait, ink);
        if (animate) postInvalidateOnAnimation(); else if (running) postInvalidateDelayed(1000);
    }

    private void renderBoards(Canvas c, int p) {
        String[] names = captions[p];
        drawPanel(c, leftBoard, names[8] == null ? (p == 0 ? "NEON DISTRICT" : "РАЙОН СТАНЦИИ") : names[8],
            names[8] == null ? charge : "WAIFUSHARE", 40, 0xffc7adff);
        drawPanel(c, rightBoard, names[9] == null ? clock : names[9],
            names[9] == null ? date : "", 85, 0xff9affed);
        for (int i = 0; i < positions.length; i++) {
            if (names[i] == null) continue;
            int x = positions[i][0], y = positions[i][1] + 53;
            fit(names[i], 22, 185);
            float half = ink.measureText(names[i])/2 + 9;
            ink.setColor(0xef101020);
            c.drawRoundRect(x-half, y-21, x+half, y+8, 6, 6, ink);
            ink.setColor(0xfff6eaff);
            c.drawText(names[i], x, y, ink);
        }
    }

    private Matrix panel(float... corners) {
        Matrix m = new Matrix();
        m.setPolyToPoly(new float[]{0,0,400,0,400,160,0,160}, 0, corners, 0, 4);
        return m;
    }

    private void fit(String text, int size, int width) {
        ink.setTextSize(size);
        float measured = ink.measureText(text);
        if (measured > width) ink.setTextSize(size * width / measured);
    }

    private void drawPanel(Canvas c, Matrix m, String line, String caption, int size, int color) {
        c.save();
        c.concat(m);
        if (m == rightBoard) c.scale(1, .53f, 200, 80);
        ink.setColor(color);
        fit(line, size, 382);
        c.drawText(line, 200, caption.isEmpty() ? 94 : 80, ink);
        ink.setTextSize(m == rightBoard ? 42 : 28);
        c.drawText(caption, 200, m == rightBoard ? 149 : 135, ink);
        c.restore();
    }
}
