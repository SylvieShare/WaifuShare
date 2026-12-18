package share.waifu;

import android.graphics.Canvas;
import android.graphics.Paint;

final class CityTraffic {
    private final Paint brush = new Paint();
    private static final int DARK = 0xff0a1021;
    private static final int GOLD = 0xffffb35b;
    private static final int[] WINDOWS = {87,312, 115,318, 311,381, 344,381, 813,301, 853,301, 969,191, 971,240};

    private void box(Canvas c, float x, float y, float w, float h, int color) {
        brush.setColor(color);
        c.drawRect(x, y, x+w, y+h, brush);
    }

    private void blink(Canvas c, float x, float y, float t) {
        if (t % 2.4f > .48f) return;
        box(c, x-6,y-6,12,12,0x33ff4848);
        box(c, x-2,y-2,4,4,0xffff5344);
    }

    void distant(Canvas c, float t, int width, int height, float offset) {
        c.save();
        c.scale(width/1000f, height/1000f);
        c.translate(-offset * 420, 0);
        for (int i = 0; i < 7; i++) {
            float x = ((t * (25 + i*4) + i*253) % 1520) - 40;
            if (i%2 == 0) x = 1440 - x;
            float y = 93 + i*88 + 6*(float)Math.sin(t*.6+i);
            box(c,x,y,18,4,DARK);
            box(c,x+3,y-2,9,2,0xff85c4e7);
            box(c,x+(i%2==0?0:15),y,3,2,0xffffefb8);
            box(c,x+(i%2==0?15:0),y,3,2,0xfffc5945);
        }
        c.restore();
    }

    void rooftops(Canvas c, float t) {
        for (int x : ROOFS) {
            int w = x == 0 ? 343 : 157;
            box(c,x,-10,w,13,DARK);
            box(c,x,-10,w,2,0xff556181);
            box(c,x+17,-47,80,40,DARK);
            box(c,x+19,-44,74,32,0xff2e344b);
            for (int j=0; j<5; j++) box(c,x+23,-42+j*6,63,3,DARK);
            box(c,x+118,-148,5,142,DARK);
            for (int j=0; j<4; j++) box(c,x+97,-134+j*23,47,3,DARK);
            blink(c,x+120,-149,t+x);
        }
        box(c,210,-85,84,76,DARK);
        box(c,215,-81,76,61,0xff202638);
        for(int i=0; i<5; i++) box(c,222+i*13,-72,9,23,GOLD);
        box(c,208,-90,89,6,0xff39405a);
        box(c,265,-200,3,110,DARK);
        blink(c,266,-200,t+1);
    }

    private static final int[] ROOFS = {0,843};

    void stationBase(Canvas c) {
        box(c,521,420,105,583,DARK);
        for (int i=0; i<5; i++) {
            box(c,526+i*19,421,14,582,0xff1d283b);
            box(c,526+i*19,421,2,582,0xff41516a);
        }
        for (int y=532; y<1000; y+=54) {
            box(c,518,y,111,30,DARK);
            box(c,518,y,111,2,0xff50607b);
            for (int i=0;i<8;i++) {
                box(c,524+i*13,y+8,8,13,(i+y)%5 == 0 ? GOLD : 0xff344463);
            }
        }
    }

    void local(Canvas c, float t, int district) {
        for (int i=0; i<WINDOWS.length; i+=2) {
            float wave = (float)Math.sin(t * .45 + i * 5);
            if (wave > .55f) box(c,WINDOWS[i],WINDOWS[i+1],11,19,((int)((wave-.55f)*410)<<24) | 0x101329);
        }
        blink(c,333,32,t);
        blink(c,875,19,t+1.6f);
        if (district == 0) {
            gondola(c,t);
        } else {
            box(c,567,206,3,68,DARK);
            blink(c,568,206,t);
        }
        bridge(c,449,506,246,t);
        bridge(c,449,744,205,t+9);
    }

    private void gondola(Canvas c, float t) {
        float x = 610 + 89 * (float)Math.sin(t * .22);
        float y = 210 - (x-500)*.23f;
        brush.setColor(DARK);
        brush.setStrokeWidth(2);
        c.drawLine(494,211.4f,736,155.72f,brush);
        c.save();
        c.clipRect(500,120,720,298);
        box(c,x-2,y,4,18,DARK);
        box(c,x-20,y+16,40,25,DARK);
        box(c,x-16,y+13,32,3,0xff93454c);
        for (int j=0; j<4; j++) box(c,x-16+j*9,y+20,6,12,GOLD);
        box(c,x-17,y+36,34,2,0xffb54d50);
        c.restore();
    }

    private void bridge(Canvas c, int x, int y, int length, float t) {
        c.save();
        c.translate(x,y);
        c.clipRect(0,-39,length,16);
        box(c,0,-38,length,48,DARK);
        box(c,0,-36,length,2,0xff69809a);
        box(c,0,-29,length,26,0xffa96735);
        box(c,0,-22,length,19,0xffe6a354);
        for (int i=0; i<7; i++) {
            float pos = (t*(8 + i%3*3) + i*43) % (length+20) - 10;
            if (i%2==1) pos = length-pos;
            float step = 3*(float)Math.sin(t*7+i);
            float head = -21 + Math.abs(step)*.43f;
            box(c,pos-2,head,4,5,DARK);
            box(c,pos-3,head+5,6,8,DARK);
            c.drawLine(pos,head+12,pos-step,-3,brush);
            c.drawLine(pos,head+12,pos+step,-3,brush);
        }
        for (int j=0; j<length; j+=25) box(c,j,-30,3,28,0xff202638);
        brush.setColor(0xff242737);
        brush.setStrokeWidth(4);
        for (int j=0; j<length; j+=72) {
            c.drawLine(j,-3,j+29,-29,brush);
            c.drawLine(j+29,-29,j+58,-3,brush);
        }
        brush.setStrokeWidth(2);
        box(c,0,2,length,3,0xff38445b);
        for (int j=0; j<length; j+=44) box(c,j,7,9,1,GOLD);
        c.restore();
    }

    void joint(Canvas c, float seam, android.graphics.RectF block) {
        c.save();
        c.translate(seam, block.top);
        c.scale(block.width()/1000, block.height()/1000);
        box(c,-15,-9,30,1009,DARK);
        box(c,-9,-9,18,1009,0xff29344a);
        box(c,-6,-9,3,1009,0xff51607c);
        for (int y=0;y<1000;y+=93) {
            box(c,-13,y,26,13,DARK);
            box(c,-13,y+1,26,3,0xff5d667a);
            box(c,-8,y+5,6,6,0xff414c63);
        }
        c.restore();
    }

    void foreground(Canvas c, float t, int width, int height, float offset) {
        c.save();
        float scale = Math.min(width/1000f, height/850f);
        c.translate(-width * 1.13f * offset, height*.957f);
        c.scale(scale,scale);
        float span = width * 2.14f / scale;
        box(c,0,0,span,20,DARK);
        box(c,0,0,span,3,0xff8394ad);
        box(c,0,9,span,3,0xff35415d);
        for (int i=0; i<span; i+=126) {
            box(c,i,12,15,98,DARK);
            box(c,i-5,5,25,2,GOLD);
        }
        float nose = (t*186 + 720) % (span+1600) - 60;
        for (int i=0; i<6; i++) {
            float x = nose - (i+1)*143;
            box(c,x,-38,141,37,0xff141e34);
            box(c,x+3,-36,135,28,0xff8d9db3);
            box(c,x+3,-32,135,18,0xff202b46);
            for (int j=0; j<8; j++) box(c,x+7+16*j,-29,12,11,(i+j)%3==0 ? 0xfffce5b4 : GOLD);
            box(c,x+3,-12,135,4,0xffab4650);
            for (int j=0; j<2; j++) {
                box(c,x+24+80*j,-34,14,26,0xff52647d);
                box(c,x+26+80*j,-29,10,12,0xff9ad5ec);
            }
            if (i==0) {
                box(c,x+136,-26,9,21,0xffa3acc2);
                box(c,x+130,-31,12,14,0xff283756);
                box(c,x+139,-13,7,4,0xfffff8cd);
            }
        }
        c.restore();
    }
}
