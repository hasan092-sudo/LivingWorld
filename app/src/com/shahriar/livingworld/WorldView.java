package com.shahriar.livingworld;
import android.content.Context;
import android.graphics.*;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.view.View;
import java.io.InputStream;
import java.util.*;

/** Living World canvas — accepted demo look in the real app.
 *  Preview artwork scenes (dusk/sunny/rain) chosen by real clock + real
 *  weather, large distinct walking people (4-frame sprite strips, front
 *  toward camera / back away, depth lanes on the path) with avatar +
 *  name + "Walking · Xm" glass chips, layered rain, cinematic logo-free
 *  Online/Offline morph, honest FPS meter, adaptive quality.
 *  Animation: Choreographer vsync (native refresh, no 60 cap), delta-time,
 *  transform/opacity-style drawing only, preallocated paints/paths,
 *  paused when detached/hidden. Example friends are labelled Example. */
public class WorldView extends View implements Choreographer.FrameCallback {
    public boolean online=true, raining=false, lite=false;
    public float morph=1f;              // 0..1 switch animation progress
    public String homePara="Nataipara";
    public String myName="Me";
    public interface TapListener{ void onPerson(String name,boolean example); }
    public TapListener tapListener;

    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bmpPaint=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF rf=new RectF();
    private final Rect src=new Rect();
    private Bitmap sceneDusk,sceneSunny,sceneRain,logoBmp;
    private final Map<String,Bitmap[]> strips=new HashMap<>(); // key -> [front,back]
    private final Map<String,Bitmap> avatars=new HashMap<>();
    private boolean loaded=false, running=false, attached=false;
    private long lastFrameNs=0, fpsWindowStart=0; private int fpsFrames=0;
    public int fps=0; private int quality=2; // 2 full,1 medium,0 lite-auto
    private float slowEma=0;

    static class Person{
        String key,name; float lane,t,t0,t1,sp; int dir,chipSide; float stride; float _cx,_cy,_r;
        Person(String k,String n,float lane,float t0,float t1,float sp,float ph,int dir,int chip,float stride){
            key=k;name=n;this.lane=lane;this.t0=t0;this.t1=t1;this.sp=sp;
            t=t0+(t1-t0)*ph;this.dir=dir;chipSide=chip;this.stride=stride;
        }
    }
    // lanes/depth from the accepted demo (path corridor, staggered)
    private final Person[] people={
        new Person("me","You",-46,.58f,1.0f,.046f,.72f,-1,1,.60f),
        new Person("mim","Mim",66,.06f,.24f,.056f,.40f,-1,1,.56f),
        new Person("rafi","Rafi",-152,.30f,.52f,.040f,.30f,1,-1,.64f),
        new Person("tanvir","Tanvir",152,.16f,.36f,.050f,.45f,1,1,.58f),
        new Person("nahid","Nahid",-98,.44f,.70f,.054f,.62f,-1,-1,.62f),
        new Person("sakib","Sakib",106,.56f,.56f,0,.6f,1,1,.60f),
        new Person("unknown","Unknown",12,.24f,.44f,.043f,.60f,-1,-1,.68f),
    };
    // deterministic pooled rain (no per-frame Random flicker/allocation)
    private static final int RAIN_MAX=150;
    private final float[] rainX=new float[RAIN_MAX],rainY=new float[RAIN_MAX],rainV=new float[RAIN_MAX];
    public WorldView(Context c){ super(c);
        Random r=new Random(7);
        for(int i=0;i<RAIN_MAX;i++){ rainX[i]=r.nextFloat(); rainY[i]=r.nextFloat(); rainV[i]=0.55f+r.nextFloat()*0.7f; }
        setLayerType(LAYER_TYPE_HARDWARE,null);
    }
    private Bitmap asset(String name,int maxW){
        try{
            BitmapFactory.Options o=new BitmapFactory.Options(); o.inJustDecodeBounds=true;
            try(InputStream in=getContext().getAssets().open(name)){ BitmapFactory.decodeStream(in,null,o); }
            int sample=1; while(o.outWidth/(sample*2)>=maxW) sample*=2;
            BitmapFactory.Options o2=new BitmapFactory.Options(); o2.inSampleSize=sample;
            try(InputStream in=getContext().getAssets().open(name)){
                return BitmapFactory.decodeStream(in,null,o2);
            }
        }catch(Exception e){ return null; }
    }
    private void loadAssets(){
        if(loaded) return; loaded=true;
        sceneDusk=asset("scene-dusk.webp",760);
        sceneSunny=asset("scene-sunny.webp",760);
        sceneRain=asset("scene-rain.webp",760);
        logoBmp=asset("logo.webp",160);
        for(Person pr:people){
            strips.put(pr.key,new Bitmap[]{asset("walk-"+pr.key+"-front.webp",720),
                                           asset("walk-"+pr.key+"-back.webp",720)});
            avatars.put(pr.key,asset("avatar-"+pr.key+".webp",160));
        }
    }
    protected void onAttachedToWindow(){ super.onAttachedToWindow(); attached=true; startLoop(); }
    protected void onDetachedFromWindow(){ attached=false; stopLoop(); super.onDetachedFromWindow(); }
    protected void onVisibilityChanged(View v,int vis){
        super.onVisibilityChanged(v,vis);
        if(vis==VISIBLE) startLoop(); else stopLoop();
    }
    public void pauseLoop(){ stopLoop(); }
    public void resumeLoop(){ if(attached) startLoop(); }
    private void startLoop(){
        if(running||lite&&false) return;
        if(!running){ running=true; lastFrameNs=0;
            Choreographer.getInstance().postFrameCallback(this); }
    }
    private void stopLoop(){
        if(running){ running=false; Choreographer.getInstance().removeFrameCallback(this); }
    }
    public void doFrame(long frameTimeNs){
        if(!running) return;
        float dt=lastFrameNs==0?0.016f:Math.min(0.05f,(frameTimeNs-lastFrameNs)/1e9f);
        lastFrameNs=frameTimeNs;
        // honest FPS: count real vsync frames in a 500ms window
        if(fpsWindowStart==0) fpsWindowStart=frameTimeNs;
        fpsFrames++;
        if(frameTimeNs-fpsWindowStart>=500_000_000L){
            fps=Math.round(fpsFrames*1e9f/(frameTimeNs-fpsWindowStart));
            fpsFrames=0; fpsWindowStart=frameTimeNs;
            // adaptive quality before lag: drop rain/chip effects, never fake FPS
            slowEma=slowEma*0.6f+(fps<45?1:0)*0.4f;
            quality=lite?0:(slowEma>0.55f?0:slowEma>0.3f?1:2);
        }
        stepPeople(dt);
        invalidate();
        Choreographer.getInstance().postFrameCallback(this);
    }
    private void stepPeople(float dt){
        int count=online?people.length:5; // offline: nearby only
        for(int i=0;i<count;i++){
            Person pr=people[i]; if(pr.sp==0) continue;
            pr.t+=pr.dir*pr.sp*dt*(lite?0.7f:1f);
            if(pr.t>=pr.t1){ pr.t=pr.t1; pr.dir=-1; }
            if(pr.t<=pr.t0){ pr.t=pr.t0; pr.dir=1; }
        }
    }
    public String currentScene(){
        int h=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return Logic.sceneFor(h,raining);
    }
    private void drawSceneCover(Canvas cv,Bitmap bmp,float w,float h,int alpha){
        if(bmp==null){ p.setColor(0xFF0A2A3F); cv.drawRect(0,0,w,h,p); return; }
        float scale=Math.max(w/bmp.getWidth(),h/bmp.getHeight());
        float dw=bmp.getWidth()*scale,dh=bmp.getHeight()*scale;
        rf.set((w-dw)/2,(h-dh)*0.35f,(w+dw)/2,(h-dh)*0.35f+dh);
        bmpPaint.setAlpha(alpha);
        cv.drawBitmap(bmp,null,rf,bmpPaint);
        bmpPaint.setAlpha(255);
    }
    protected void onDraw(Canvas cv){
        float w=getWidth(),h=getHeight(); if(w==0||h==0) return;
        loadAssets();
        float density=getResources().getDisplayMetrics().density;
        String scene=currentScene();
        Bitmap cur=scene.equals("rain")?sceneRain:scene.equals("dusk")?sceneDusk:sceneSunny;
        drawSceneCover(cv,cur,w,h,255);
        // offline settles darker; online opens brighter (morph crossfade feel)
        float dim=online?0.06f*(1-morph):0.20f*morph+0.06f;
        p.setColor(Color.argb((int)(dim*255),4,18,28)); cv.drawRect(0,0,w,h,p);
        if(scene.equals("sunny")&&quality>0){ // sun glow
            p.setColor(0x33FFD76A); cv.drawCircle(w*0.82f,h*0.12f,90*density,p);
            p.setColor(0x22FFD76A); cv.drawCircle(w*0.82f,h*0.12f,150*density,p);
        }
        drawBeams(cv,w,h,density);
        drawPeople(cv,w,h,density);
        if(raining) drawRain(cv,w,h,density);
        drawHud(cv,w,h,density,scene);
        if(morph<1f) drawSwitchMorph(cv,w,h,density);
    }
    private void drawBeams(Canvas cv,float w,float h,float d){
        // mesh light beams across the world; online cyan far, offline gold near
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f*d);
        float reach=online?0.92f:0.55f;
        float spread=morph; // beams grow/retract with the switch
        for(int i=0;i<4;i++){
            float x1=w*(0.14f+i*0.2f),y1=h*0.58f;
            float x2=x1+w*0.2f*reach*spread,y2=h*(0.46f+0.05f*(i%2));
            p.setColor(online?0x9964C8FF:0x99FFC440);
            cv.drawLine(x1,y1,x2,y2,p);
            p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFE29A);
            float ph=(System.currentTimeMillis()/2400f+i*0.27f)%1f;
            cv.drawCircle(x1+(x2-x1)*ph,y1+(y2-y1)*ph-14*d*(float)Math.sin(ph*Math.PI),3.4f*d,p);
            p.setStyle(Paint.Style.STROKE);
        }
        p.setStyle(Paint.Style.FILL);
    }
    private void drawPeople(Canvas cv,float w,float h,float d){
        int count=online?people.length:5;
        // far-to-near so nearer walkers overlap correctly
        Integer[] order=new Integer[count];
        for(int i=0;i<count;i++) order[i]=i;
        Arrays.sort(order,(a,b)->Float.compare(people[a].t,people[b].t));
        float horizonY=h*0.46f, groundY=h*0.985f;
        for(int idx:order){
            Person pr=people[idx];
            float depth=pr.t; // 0 far .. 1 near
            float feetY=horizonY+(groundY-horizonY)*(float)Math.pow(depth,1.25);
            float scale=0.34f+0.95f*depth;
            float ph2=132*d*scale;              // person height px
            float pw2=ph2*0.5f;                 // frame 180x360
            float cx=w/2+pr.lane*d*(0.35f+0.75f*depth);
            cx=Math.max(pw2*0.6f,Math.min(w-pw2*0.6f,cx));
            float bob=(pr.sp==0)?0:(float)Math.abs(Math.sin(
                System.currentTimeMillis()/1000f*Math.PI/pr.stride))*3.2f*d*scale;
            // shadow
            p.setColor(0x55000000);
            cv.drawOval(cx-pw2*0.42f,feetY-5*d*scale,cx+pw2*0.42f,feetY+5*d*scale,p);
            Bitmap[] strip=strips.get(pr.key);
            Bitmap bmp=strip==null?null:(pr.dir>0?strip[0]:strip[1]);
            if(bmp!=null){
                int frame=pr.sp==0?0:(int)((System.currentTimeMillis()/1000f/pr.stride*2)%4);
                int fw=bmp.getWidth()/4;
                src.set(frame*fw,0,(frame+1)*fw,bmp.getHeight());
                rf.set(cx-pw2/2,feetY-ph2-bob,cx+pw2/2,feetY-bob);
                bmpPaint.setAlpha(255);
                cv.drawBitmap(bmp,src,rf,bmpPaint);
            }
            drawChip(cv,pr,cx,feetY-ph2-bob,d,scale,w);
            pr._cx=cx; pr._cy=feetY-ph2/2; pr._r=Math.max(34*d,ph2*0.42f);
        }
    }
    private void drawChip(Canvas cv,Person pr,float cx,float topY,float d,float scale,float w){
        String name=pr.key.equals("me")?myName:pr.name;
        int dist=Math.round(6+(1-pr.t)*44);
        String sub=pr.sp==0?"Standing · "+dist+"m":"Walking · "+dist+"m";
        float ts=Math.max(10.5f*d,12.5f*d*Math.min(1f,scale+0.25f));
        p.setTextSize(ts); p.setFakeBoldText(true);
        float nameW=p.measureText(name);
        p.setFakeBoldText(false); p.setTextSize(ts*0.82f);
        float subW=p.measureText(sub);
        float chipW=Math.max(nameW,subW)+44*d;
        float chipH=34*d;
        float x=cx+pr.chipSide*(26*d);
        if(pr.chipSide<0) x-=chipW;
        x=Math.max(6*d,Math.min(w-chipW-6*d,x));
        float y=Math.max(8*d,topY-chipH*0.35f);
        // glass chip
        p.setColor(0xD90E2A3D); rf.set(x,y,x+chipW,y+chipH);
        cv.drawRoundRect(rf,16*d,16*d,p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.1f*d); p.setColor(0x8840E0D0);
        cv.drawRoundRect(rf,16*d,16*d,p); p.setStyle(Paint.Style.FILL);
        Bitmap av=avatars.get(pr.key);
        if(av!=null){
            cv.save();
            Path clip=new Path(); clip.addCircle(x+17*d,y+chipH/2,12*d,Path.Direction.CW);
            cv.clipPath(clip);
            rf.set(x+5*d,y+chipH/2-12*d,x+29*d,y+chipH/2+12*d);
            cv.drawBitmap(av,null,rf,bmpPaint);
            cv.restore();
        }
        p.setColor(online?0xFF2EE6A8:0xFFFFC440);
        cv.drawCircle(x+27*d,y+chipH/2+9*d,3.4f*d,p);
        p.setTextAlign(Paint.Align.LEFT);
        p.setColor(0xFFF2F7FA); p.setFakeBoldText(true); p.setTextSize(ts);
        cv.drawText(name,x+34*d,y+15*d,p);
        p.setFakeBoldText(false); p.setColor(0xFFBFE3F2); p.setTextSize(ts*0.82f);
        cv.drawText(sub,x+34*d,y+29*d,p);
    }
    private void drawRain(Canvas cv,float w,float h,float d){
        int n=quality==2?RAIN_MAX:quality==1?90:40;
        float t=System.currentTimeMillis()/1000f;
        p.setColor(0x14060F18); cv.drawRect(0,0,w,h,p); // sky darkening
        for(int layer=0;layer<2;layer++){
            p.setStrokeWidth((layer==0?1.4f:2.2f)*d);
            p.setColor(layer==0?0x55BFE8FF:0x99D6F2FF);
            for(int i=layer;i<n;i+=2){
                float x=((rainX[i]+t*0.05f*rainV[i])%1f)*w;
                float y=((rainY[i]+t*rainV[i])%1f)*h;
                float len=(layer==0?13:22)*d;
                cv.drawLine(x,y,x-3*d,y+len,p);
            }
        }
        // splash rings + wet sheen on the ground
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.2f*d); p.setColor(0x66BFE8FF);
        for(int i=0;i<(quality==0?8:20);i++){
            float x=rainX[i*3%RAIN_MAX]*w;
            float y=h*0.78f+rainY[i*5%RAIN_MAX]*h*0.2f;
            float rr=((t*1.4f+i*0.37f)%1f)*9*d;
            cv.drawOval(x-rr,y-rr*0.32f,x+rr,y+rr*0.32f,p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x1EFFFFFF); cv.drawRect(0,h*0.72f,w,h,p);
    }
    private void drawHud(Canvas cv,float w,float h,float d,String scene){
        // top-left: para + scene; top-right: honest FPS
        String left="📍 "+homePara+" · "+(online?"Online":"Offline")
            +" · "+scene+(raining?" · rain":"");
        p.setTextSize(12.5f*d); p.setFakeBoldText(true);
        float tw=p.measureText(left)+24*d;
        p.setColor(0xCC0E2A3D); rf.set(10*d,10*d,10*d+tw,10*d+30*d);
        cv.drawRoundRect(rf,15*d,15*d,p);
        p.setColor(0xFFF2F7FA); p.setTextAlign(Paint.Align.LEFT);
        cv.drawText(left,22*d,30*d,p);
        String fpsTxt=fps>0?fps+" FPS":"— FPS";
        p.setTextSize(12.5f*d);
        float fw=p.measureText(fpsTxt)+24*d;
        p.setColor(0xCC0E2A3D); rf.set(w-10*d-fw,10*d,w-10*d,10*d+30*d);
        cv.drawRoundRect(rf,15*d,15*d,p);
        p.setColor(fps>=50?0xFF2EE6A8:fps>=30?0xFFFFC440:0xFFFF9E64);
        cv.drawText(fpsTxt,w-10*d-fw+12*d,30*d,p);
        // honest example label
        p.setTextSize(10.5f*d); p.setFakeBoldText(false); p.setColor(0xCCFFFFFF);
        p.setTextAlign(Paint.Align.RIGHT);
        cv.drawText("Example friends — real friends appear by packet",w-12*d,h-10*d,p);
        p.setTextAlign(Paint.Align.LEFT);
    }
    private void drawSwitchMorph(Canvas cv,float w,float h,float d){
        // cinematic logo-free dock: glowing arc + steps + %
        float cx=w/2,cy=h*0.40f,r=54*d;
        p.setColor(0x66040F18); cv.drawRect(0,0,w,h,p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(5*d); p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0x3340E0D0); cv.drawCircle(cx,cy,r,p);
        p.setColor(online?0xFF40E0D0:0xFFFFC440);
        cv.drawArc(cx-r,cy-r,cx+r,cy+r,-90,morph*360f,false,p);
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(0xFFFFFFFF); p.setFakeBoldText(true); p.setTextSize(21*d);
        cv.drawText(Math.round(morph*100)+"%",cx,cy+7*d,p);
        p.setTextSize(15*d);
        cv.drawText(online?"Switching to Online world":"Switching to Offline world",cx,cy+r+30*d,p);
        p.setFakeBoldText(false); p.setTextSize(12.5f*d); p.setColor(0xFFBFE3F2);
        String step=morph<0.34f?(online?"Opening sky paths…":"Retracting sky paths…")
            :morph<0.67f?(online?"Lighting distant houses…":"Waking nearby mesh…")
            :(online?"Syncing relay…":"Syncing couriers…");
        cv.drawText(step,cx,cy+r+52*d,p);
        p.setTextAlign(Paint.Align.LEFT);
    }
    public boolean onTouchEvent(MotionEvent e){
        if(e.getAction()==MotionEvent.ACTION_DOWN&&tapListener!=null){
            int count=online?people.length:5;
            for(int i=0;i<count;i++){
                Person pr=people[i];
                float dx=e.getX()-pr._cx,dy=e.getY()-pr._cy;
                if(dx*dx+dy*dy<pr._r*pr._r){
                    tapListener.onPerson(pr.key.equals("me")?myName:pr.name,!pr.key.equals("me"));
                    return true;
                }
            }
        }
        return super.onTouchEvent(e);
    }
}
