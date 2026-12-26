package com.shahriar.livingworld;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.*;

/** Living World canvas: crystal-dome island, real-clock day/night, rain,
 *  aurora, walking friends with leg swing + shadows, envelope beams. */
public class WorldView extends View {
    public boolean online=true, raining=false, lite=false;
    public float morph=1f; // 0..1 switch animation progress
    public String homePara="Nataipara";
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private long t0=System.currentTimeMillis();
    private final Random rnd=new Random(42);
    private final float[][] stars=new float[90][2];
    private final String[] friends={"Arif","Mim","Rafi","Sakib","Tanvir","Nusrat","Hasan"};
    public WorldView(Context c){ super(c);
        for(int i=0;i<stars.length;i++){ stars[i][0]=rnd.nextFloat(); stars[i][1]=rnd.nextFloat()*0.55f; }
    }
    public boolean isNight(){ int h=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return h<6||h>=18; }
    protected void onDraw(Canvas cv){
        float w=getWidth(),h=getHeight(); if(w==0) return;
        float t=(System.currentTimeMillis()-t0)/1000f;
        boolean night=isNight();
        // sky
        int top=night?0xFF04101F:(online?0xFF0A3A5C:0xFF123B33);
        int bot=night?0xFF0B2A3F:(online?0xFF7FC8E8:0xFF9FD8B8);
        p.setShader(new LinearGradient(0,0,0,h,top,bot,Shader.TileMode.CLAMP));
        cv.drawRect(0,0,w,h,p); p.setShader(null);
        if(night){ p.setColor(0xFFFFFFFF);
            for(float[] s:stars){ p.setAlpha(120+(int)(100*Math.sin(t*2+s[0]*20)));
                cv.drawCircle(s[0]*w,s[1]*h,2.2f,p); }
            p.setAlpha(255);
            // aurora curtains
            for(int i=0;i<3;i++){ p.setColor(i==0?0x5532E6B0:i==1?0x4464C8FF:0x33B478FF);
                Path path=new Path(); path.moveTo(0,h*0.08f);
                for(float x=0;x<=w;x+=24) path.lineTo(x,h*0.08f+30*(float)Math.sin(x/140f+t*0.7f+i)+i*26);
                path.lineTo(w,0); path.lineTo(0,0); path.close(); cv.drawPath(path,p); }
            // moon
            p.setColor(0xFFF4EFD8); cv.drawCircle(w*0.84f,h*0.14f,26,p);
            p.setColor(top); cv.drawCircle(w*0.84f-12,h*0.14f-6,22,p);
        } else {
            p.setColor(0xFFFFD76A); cv.drawCircle(w*0.84f,h*0.14f,30,p);
            p.setColor(0x55FFD76A); cv.drawCircle(w*0.84f,h*0.14f,52,p);
        }
        float horizon=h*0.62f;
        // distant crystal mountains
        p.setColor(night?0xFF12344A:0xFF3E7FA6);
        Path m=new Path(); m.moveTo(0,horizon);
        float[] peaks={0.08f,0.30f,0.18f,0.42f,0.24f,0.36f,0.14f};
        for(int i=0;i<peaks.length;i++) m.lineTo(w*(i+0.5f)/peaks.length,horizon-h*peaks[i]*0.55f);
        m.lineTo(w,horizon); m.close(); cv.drawPath(m,p);
        // island ground with holographic grid
        p.setShader(new LinearGradient(0,horizon,0,h,
            night?0xFF0C3B34:0xFF2E8B6E,night?0xFF06231F:0xFF1D6B52,Shader.TileMode.CLAMP));
        cv.drawRect(0,horizon,w,h,p); p.setShader(null);
        p.setColor(0x3340E0D0); p.setStrokeWidth(1.5f);
        if(!lite) for(int i=0;i<9;i++){ float y=horizon+(h-horizon)*i/8f;
            cv.drawLine(0,y,w,y,p); }
        // gold path
        p.setColor(0xCCFFC440); Path gp=new Path();
        gp.moveTo(w*0.46f,h); gp.lineTo(w*0.5f,horizon+8); gp.lineTo(w*0.54f,horizon+8);
        gp.lineTo(w*0.62f,h); gp.close(); cv.drawPath(gp,p);
        // dome houses
        float[][] houses={{0.16f,0.66f,54},{0.34f,0.60f,70},{0.52f,0.66f,62},
                          {0.70f,0.59f,76},{0.86f,0.67f,52},{0.42f,0.74f,44},{0.64f,0.75f,46}};
        for(int i=0;i<houses.length;i++){
            float x=houses[i][0]*w,y=houses[i][1]*h,r=houses[i][2]*(0.7f+0.3f*morph);
            // shadow
            p.setColor(0x44000000); cv.drawOval(x-r,y+r*0.32f,x+r,y+r*0.52f,p);
            // glass dome
            p.setColor(night?0xAA9FE8FF:0x88DFF6FF);
            cv.drawArc(x-r,y-r,x+r,y+r,180,180,true,p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); p.setColor(0xFFBFF0FF);
            cv.drawArc(x-r,y-r,x+r,y+r,180,180,false,p); p.setStyle(Paint.Style.FILL);
            // glowing core house
            p.setColor(0xFFFFC440);
            cv.drawRect(x-r*0.34f,y-r*0.34f,x+r*0.34f,y+r*0.34f,p);
            Path roof=new Path(); roof.moveTo(x-r*0.44f,y-r*0.34f);
            roof.lineTo(x,y-r*0.72f); roof.lineTo(x+r*0.44f,y-r*0.34f); roof.close();
            p.setColor(0xFFFFE29A); cv.drawPath(roof,p);
            // light orb tree
            p.setColor(night?0xFF64FFC8:0xFF2FA866);
            cv.drawCircle(x+r*0.85f,y-r*0.25f,r*0.22f,p);
            p.setColor(0xFF6B4A2A); cv.drawRect(x+r*0.82f,y-r*0.1f,x+r*0.88f,y+r*0.3f,p);
            if(i==3){ p.setColor(0xFFFFFFFF); p.setTextSize(30); p.setTextAlign(Paint.Align.CENTER);
                p.setFakeBoldText(true); cv.drawText(homePara,x,y-r-14,p); p.setFakeBoldText(false); }
        }
        // beams between houses (mesh / online)
        p.setStrokeWidth(online?3f:2f);
        p.setColor(online?0xAA64C8FF:0xAAFFC440);
        for(int i=0;i<houses.length-1;i++){
            float x1=houses[i][0]*w,y1=houses[i][1]*h-40,x2=houses[i+1][0]*w,y2=houses[i+1][1]*h-40;
            float mx=(x1+x2)/2,my=Math.min(y1,y2)-50;
            Path b=new Path(); b.moveTo(x1,y1); b.quadTo(mx,my,x2,y2);
            p.setStyle(Paint.Style.STROKE); cv.drawPath(b,p); p.setStyle(Paint.Style.FILL);
            float ph=(t*0.25f+i*0.17f)%1f;
            float ex=(1-ph)*(1-ph)*x1+2*(1-ph)*ph*mx+ph*ph*x2;
            float ey=(1-ph)*(1-ph)*y1+2*(1-ph)*ph*my+ph*ph*y2;
            p.setColor(0xFFFFE29A); cv.drawCircle(ex,ey,6,p);
            p.setColor(online?0xAA64C8FF:0xAAFFC440);
        }
        // walking friends (both modes; offline = nearby only)
        int count=online?friends.length:4;
        for(int i=0;i<count;i++){
            float speed=lite?0.008f:0.016f;
            float ph=(t*speed*(1+i*0.13f)+i*0.19f)%1f;
            boolean ltr=i%2==0;
            float x=ltr?ph*w:(1-ph)*w;
            float y=h*(0.80f+0.035f*(i%3));
            float dir=ltr?1:-1;
            float swing=(float)Math.sin(t*7+i*2)*10;
            p.setColor(0x44000000); cv.drawOval(x-16,y+26,x+16,y+36,p); // shadow
            p.setStrokeWidth(6); p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0xFF22364A); // legs
            cv.drawLine(x,y+8,x+swing*dir,y+30,p);
            cv.drawLine(x,y+8,x-swing*dir,y+30,p);
            p.setColor(new int[]{0xFF40E0D0,0xFFFFC440,0xFFFF7A9E,0xFF7AB8FF,
                                 0xFF9EFF7A,0xFFC89EFF,0xFFFF9E64}[i]); // body
            cv.drawLine(x,y-16,x,y+10,p);
            cv.drawLine(x,y-10,x+swing*0.7f*dir,y+4,p);  // arms
            cv.drawLine(x,y-10,x-swing*0.7f*dir,y+4,p);
            p.setColor(0xFFF2C79B); cv.drawCircle(x,y-24,9,p); // head
            p.setColor(0xFFFFFFFF); p.setTextSize(24); p.setTextAlign(Paint.Align.CENTER);
            cv.drawText(friends[i],x,y-42,p);
        }
        if(raining&&!lite){
            p.setColor(0x88BFE8FF); p.setStrokeWidth(2);
            for(int i=0;i<110;i++){
                float x=(rnd.nextFloat()*w+t*260)%w, y=(rnd.nextFloat()*h+t*520)%h;
                cv.drawLine(x,y,x-6,y+22,p);
            }
            p.setColor(0x22FFFFFF); cv.drawRect(0,horizon,w,h,p); // wet sheen
        }
        if(!lite) postInvalidateDelayed(16);
    }
}
