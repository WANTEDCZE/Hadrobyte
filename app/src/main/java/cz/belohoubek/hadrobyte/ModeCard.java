package cz.belohoubek.hadrobyte;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.widget.Button;
import cz.belohoubek.hadrobyte.game.SnakeEngine.Mode;

/** Each thumbnail uses the same collision mask as the game. */
@SuppressLint("ViewConstructor")
final class ModeCard extends Button {
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final GameTheme theme;
    private final Mode mode;
    private final String title;
    private final float dp;
    ModeCard(Context context, Mode mode, GameTheme theme, String title) {
        super(context);
        this.mode = mode;
        this.theme = theme;
        this.title = title;
        dp = getResources().getDisplayMetrics().density;
        setBackground(null);
        setStateListAnimator(null);
        setContentDescription(title);
        ink.setTypeface(Typeface.DEFAULT_BOLD);
        ink.setTextAlign(Paint.Align.CENTER);
    }
    @Override protected void onDraw(Canvas canvas) {
        float w=getWidth(), h=getHeight(), c=w/2f, d=dp;
        boolean chosen = isSelected();
        ink.setColor(chosen || isFocused() ? theme.accent : theme.buttonStroke);
        canvas.drawRoundRect(0,0,w,h,13*d,13*d,ink);
        float b=(chosen?2:1)*d;
        ink.setColor(isPressed() || chosen ? theme.buttonTop : theme.buttonBottom);
        canvas.drawRoundRect(b,b,w-b,h-b,12*d,12*d,ink);
        float u=Math.min((w-18*d)/24f,(h-31*d)/24f);
        float x=c-12*u,y=6*d;
        ink.setColor(theme.lcdBackground);
        canvas.drawRoundRect(x,y,x+24*u,y+24*u,4*d,4*d,ink);
        ink.setColor(theme.lcdMuted);
        for (int j=0;j<24;j++) for(int i=0;i<24;i++) if(mode.wall(i,j))
            canvas.drawRect(x+i*u,y+j*u,x+(i+1)*u,y+(j+1)*u,ink);
        ink.setColor(theme.lcdInk);
        for(int i=0;i<8;i++){
            int sx=i<5?14-i:10, sy=i<5?12:12-(i-4);
            canvas.drawRect(x+sx*u,y+sy*u,x+(sx+.89f)*u,y+(sy+.89f)*u,ink);
        }
        canvas.drawCircle(x+17*u,y+11*u,1.05f*u,ink);
        if(mode.wraps()) for(int sign=-1;sign<=1;sign+=2){
            float side=c+sign*16*u;
            ink.setColor(theme.accent);
            ink.setStrokeWidth(1.5f*d);
            canvas.drawLine(side,y+12*u,side-sign*2*u,y+10*u,ink);
            canvas.drawLine(side,y+12*u,side-sign*2*u,y+14*u,ink);
        }
        if(mode==Mode.SPRINT){
            ink.setColor(theme.lcdInk);
            ink.setTextSize(5*u);
            canvas.drawText("60",c,y+8*u,ink);
        }
        if(chosen){
            ink.setColor(theme.accent);
            canvas.drawCircle(w-13*d,13*d,7*d,ink);
            ink.setColor(theme.background);
            ink.setStrokeWidth(1.7f*d);
            canvas.drawLine(w-16*d,13*d,w-14*d,15*d,ink);
            canvas.drawLine(w-14*d,15*d,w-10*d,11*d,ink);
        }
        ink.setColor(chosen ? theme.accent : theme.paper);
        ink.setTextSize(12*d);
        ink.setTextSize(Math.min(12*d,12*d*(w-8*d)/ink.measureText(title)));
        canvas.drawText(title,c,h-8*d,ink);
    }
}
