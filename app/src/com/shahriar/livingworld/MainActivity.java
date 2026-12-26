package com.shahriar.livingworld;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.location.*;
import android.net.Uri;
import android.os.*;
import android.speech.*;
import android.speech.tts.TextToSpeech;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.util.*;

public class MainActivity extends Activity {
    public static final String VERSION = Logic.VERSION;
    Store store; Places places; Mesh mesh; TextToSpeech tts;
    LinearLayout root, body, nav;
    WorldView world;
    boolean online=true, lite=false;
    String myName, myId, homePara, homeDistrict, presenceMode;
    String weatherText="Weather: checking…";
    float textScale=1f; int curTab=0;
    final java.util.Deque<String> liquidUndo=new java.util.ArrayDeque<>();
    TextView statusLine;
    static final int BG=0xFF06121F, CARD=0xE6122A3D, ACC=0xFF40E0D0, GOLD=0xFFFFC440,
                     TXT=0xFFF2F7FA, MUT=0xFF9FB6C4;

    protected void onCreate(Bundle b){
        super.onCreate(b);
        store=new Store(this); places=Places.get(this);
        myName=store.kv("name","Shahriar");
        if(store.kv("seed",null)==null) store.kvSet("seed",Logic.sha(""+System.nanoTime()+myName));
        myId=Logic.shortId(store.kv("seed","x"));
        homePara=store.kv("para","Nataipara"); homeDistrict=store.kv("district","Bogura");
        presenceMode=store.kv("presence","para"); lite=store.kv("lite","0").equals("1");
        online=Net.online(this);
        mesh=new Mesh(this);
        tts=new TextToSpeech(this,s->{});
        textScale=store.kv("largeText","0").equals("1")?1.3f:1f;
        // Permissions are asked once, only when their feature is first used
        // (location on GPS tap, Bluetooth on Mesh, mic on Voice) — never at launch.
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        body=new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL);
        ScrollView sv=new ScrollView(this); sv.addView(body);
        root.addView(sv,new LinearLayout.LayoutParams(-1,0,1));
        nav=new LinearLayout(this); nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setBackground(glass(0xF20A1E30,0)); nav.setPadding(dp(6),dp(8),dp(6),dp(10));
        HorizontalScrollView navScroll=new HorizontalScrollView(this);
        navScroll.setHorizontalScrollBarEnabled(false); navScroll.addView(nav);
        root.addView(navScroll);
        setContentView(root);
        String[] tabs={"World","Liquid","Guardian","Reports","Mesh","Para Help","Future","Places","Me"};
        for(int i=0;i<tabs.length;i++){ final int k=i;
            TextView t=new TextView(this); t.setText(tabs[i]); t.setTextColor(TXT);
            t.setTextSize(12.5f); t.setGravity(Gravity.CENTER);
            t.setPadding(dp(14),dp(10),dp(14),dp(10));
            t.setOnClickListener(v->show(k));
            LinearLayout.LayoutParams nlp=new LinearLayout.LayoutParams(-2,-2);
            nlp.setMargins(dp(3),0,dp(3),0); nav.addView(t,nlp);
        }
        if(hasBlePermission()) mesh.start(myId+"|"+(presenceMode.equals("hide")?"hidden":homePara));
        recordBatterySample();
        fetchWeather();
        show(0);
        checkUpdate(false);
    }
    // ---------- UI helpers ----------
    int dp(int v){ return (int)(v*getResources().getDisplayMetrics().density); }
    GradientDrawable glass(int color,int radius){
        // premium layered glass: diagonal sheen gradient + cyan edge
        int hi=Color.argb(Color.alpha(color),
            Math.min(255,Color.red(color)+26),Math.min(255,Color.green(color)+30),
            Math.min(255,Color.blue(color)+34));
        GradientDrawable g=new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,new int[]{hi,color});
        g.setCornerRadius(dp(radius)); g.setStroke(dp(1),0x6640E0D0); return g;
    }
    GradientDrawable goldGlass(int radius){
        GradientDrawable g=new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,new int[]{0xFFFFD76A,0xFFFFB020});
        g.setCornerRadius(dp(radius)); g.setStroke(dp(1),0x88FFE29A); return g;
    }
    TextView tv(String s,int size,int color,boolean bold){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size*textScale);
        t.setTextColor(color); t.getPaint().setFakeBoldText(bold); t.setLineSpacing(0,1.15f);
        t.setPadding(dp(4),dp(3),dp(4),dp(3)); return t;
    }
    LinearLayout card(String title,String sub){
        LinearLayout c=new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(glass(CARD,18)); c.setPadding(dp(16),dp(12),dp(16),dp(12));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(dp(14),dp(7),dp(14),dp(7)); c.setLayoutParams(lp);
        if(title!=null) c.addView(tv(title,17,TXT,true));
        if(sub!=null) c.addView(tv(sub,13,MUT,false));
        body.addView(c); return c;
    }
    Button btn(LinearLayout parent,String label,View.OnClickListener cb){
        Button b=new Button(this); b.setText(label); b.setTextColor(0xFF3A2400);
        b.setTextSize(14*textScale); b.setAllCaps(false); b.setBackground(goldGlass(14));
        b.setElevation(dp(3));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,dp(6),0,dp(6)); b.setLayoutParams(lp);
        b.setOnClickListener(cb); parent.addView(b); return b;
    }
    Button chip(LinearLayout parent,String label,View.OnClickListener cb){
        Button b=new Button(this); b.setText(label); b.setTextColor(TXT);
        b.setTextSize(13); b.setAllCaps(false); b.setBackground(glass(0xCC1B3A52,20));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);
        lp.setMargins(dp(4),dp(4),dp(4),dp(4)); b.setLayoutParams(lp);
        b.setOnClickListener(cb); parent.addView(b); return b;
    }
    EditText input(LinearLayout parent,String hint){
        EditText e=new EditText(this); e.setHint(hint); e.setTextColor(TXT);
        e.setHintTextColor(MUT); e.setBackground(glass(0xCC0D2236,14));
        e.setPadding(dp(14),dp(12),dp(14),dp(12));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,dp(6),0,dp(6)); e.setLayoutParams(lp); parent.addView(e); return e;
    }
    void toast(String s){ Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }
    void header(String title,String sub){
        LinearLayout h=new LinearLayout(this); h.setOrientation(LinearLayout.HORIZONTAL);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(dp(16),dp(18),dp(16),dp(4));
        try{
            ImageView logo=new ImageView(this);
            logo.setImageBitmap(android.graphics.BitmapFactory.decodeStream(
                getAssets().open("logo.webp")));
            LinearLayout.LayoutParams ll=new LinearLayout.LayoutParams(dp(46),dp(46));
            ll.setMargins(0,0,dp(12),0); logo.setLayoutParams(ll);
            h.addView(logo);
        }catch(Exception ignored){}
        LinearLayout col=new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        col.addView(tv(title,25,TXT,true)); if(sub!=null) col.addView(tv(sub,13,MUT,false));
        h.addView(col);
        body.addView(h);
    }
    void show(int tab){
        curTab=tab;
        body.removeAllViews();
        for(int i=0;i<nav.getChildCount();i++){
            TextView nt=(TextView)nav.getChildAt(i);
            nt.setTextColor(i==tab?0xFF04222B:MUT);
            nt.setBackground(i==tab?glass(ACC,20):glass(0x331B3A52,20));
            nt.getPaint().setFakeBoldText(i==tab);
        }
        switch(tab){
            case 0: home(); break; case 1: liquid(); break; case 2: guardian(); break;
            case 3: reports(); break; case 4: meshScreen(); break;
            case 5: paraHelp(); break; case 6: future(); break; case 7: placesScreen(); break;
            default: me();
        }
        ((ScrollView)root.getChildAt(0)).scrollTo(0,0);
    }
    void fetchWeather(){
        Places.District d=places.district(homeDistrict);
        if(d==null||!Net.online(this)){ weatherText="Weather: offline — last known sky shown"; return; }
        Net.weather(d.lat,d.lon,r->runOnUiThread(()->{
            if(r!=null){ weatherText=homeDistrict+" · "+r;
                if(world!=null) world.raining=r.startsWith("Rain")||r.startsWith("Thunder");
                if(statusLine!=null) statusLine.setText(statusText());
            } else weatherText="Weather: unavailable right now (honest label)";
        }));
    }
    int batteryPct(){
        try{
            Intent i=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if(i==null) return -1;
            int lvl=i.getIntExtra(BatteryManager.EXTRA_LEVEL,-1);
            int scale=i.getIntExtra(BatteryManager.EXTRA_SCALE,100);
            return lvl<0?-1:lvl*100/scale;
        }catch(Exception e){ return -1; }
    }
    void recordBatterySample(){
        int pct=batteryPct(); if(pct<0) return;
        long now=System.currentTimeMillis();
        long lastT=0; int lastP=-1;
        try{ lastT=Long.parseLong(store.kv("battT","0")); lastP=Integer.parseInt(store.kv("battP","-1")); }catch(Exception ignored){}
        if(lastP>pct&&now-lastT>600000){
            double drain=(lastP-pct)/((now-lastT)/3600000.0);
            if(drain>0&&drain<60) store.kvSet("battDrain",String.valueOf(drain));
        }
        if(now-lastT>600000||lastT==0){ store.kvSet("battT",String.valueOf(now)); store.kvSet("battP",String.valueOf(pct)); }
    }
    String statusText(){
        int pct=batteryPct();
        return (online?"● Online":"○ Offline")+" · "+homePara+", "+homeDistrict
             +(pct>=0?" · 🔋 "+pct+"%":" · 🔋 unknown")+"\n"
             + weatherText+"\n"+mesh.status;
    }
    boolean hasBlePermission(){
        return Build.VERSION.SDK_INT<31
            ||checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN)==PackageManager.PERMISSION_GRANTED;
    }
    void ensureBle(){
        if(hasBlePermission()){ mesh.start(myId+"|"+(presenceMode.equals("hide")?"hidden":homePara)); return; }
        requestPermissions(new String[]{Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.BLUETOOTH_ADVERTISE},11);
    }

    // ---------- 1 HOME ----------
    void home(){
        header("Living World","Engineered by Shahriar Hasan · "+myName+" "+myId);
        world=new WorldView(this); world.online=online; world.lite=lite; world.homePara=homePara;
        world.myName=myName;
        world.tapListener=(name,example)->new AlertDialog.Builder(this)
            .setTitle(name+(example?" · Example friend":" · You"))
            .setMessage(example?"Example person shown so you can see the world alive. "
                +"Real friends appear here when their signed presence packet arrives — "
                +"name + #ID, para only with their consent, last-known time shown, never fake live."
                :myName+" "+myId+" · "+homePara+", "+homeDistrict+" · presence: "+presenceMode)
            .setPositiveButton("OK",null).show();
        LinearLayout.LayoutParams wl=new LinearLayout.LayoutParams(-1,dp(520));
        wl.setMargins(dp(10),dp(6),dp(10),dp(6)); world.setLayoutParams(wl);
        body.addView(world);
        LinearLayout c=card(null,null);
        statusLine=tv(statusText(),13,TXT,false); c.addView(statusLine);
        LinearLayout row=new LinearLayout(this); c.addView(row);
        chip(row,"🌐 Go Online",v->switchMode(true));
        chip(row,"📴 Go Offline",v->switchMode(false));
        chip(row,"🌧 Rain preview",v->{ world.raining=!world.raining; world.invalidate();
            toast(world.raining?"Rain preview on (labelled preview)":"Rain preview off"); });
        chip(row,"📍 My para: "+homePara,v->show(7));
        // sticky-style composer right under world — never far down
        LinearLayout mc=card("Message a friend","Any language — Bangla, English, Hindi, anything. App auto-chooses the route.");
        EditText msg=input(mc,"Write message…");
        LinearLayout mr=new LinearLayout(this); mc.addView(mr);
        chip(mr,"🎤 Voice",v->voiceInto(msg));
        chip(mr,"🔊 Hear it",v->speak(msg.getText().toString()));
        btn(mc,"Send  →  auto-route",v->sendMessage(msg.getText().toString(),mc));
        LinearLayout qc=card("Quick serial map","1 World → 2 Liquid → 3 Guardian → 4 Reports → 5 Mesh → 6 Para Help → 7 Future → 8 Places → 9 Me");
        LinearLayout qr=new LinearLayout(this); qc.addView(qr);
        chip(qr,"🚨 SOS",v->sos());
        chip(qr,"🩸 Blood",v->show(5));
        chip(qr,"📋 Report",v->show(3));
        chip(qr,"🗺 Places",v->show(7));
    }
    void switchMode(boolean toOnline){
        if(toOnline&&!Net.online(this)){
            toast("No internet — staying Offline. Online is blocked honestly, never faked.");
            online=false;
        } else online=toOnline;
        // cinematic logo-free morph: world transforms, beams recolour, steps below
        if(world!=null){ world.online=online; world.morph=0f;
            final long start=System.currentTimeMillis();
            Handler h=new Handler(Looper.getMainLooper());
            Runnable step=new Runnable(){ public void run(){
                float raw=Math.min(1f,(System.currentTimeMillis()-start)/1900f);
                world.morph=raw*raw*(3-2*raw); // smoothstep, logo-free cinematic
                if(raw<1) h.postDelayed(this,8);
                else if(statusLine!=null) statusLine.setText(statusText());
            }}; h.post(step);
        }
        toast(online?"Online: sky opens, distant friends appear, relay path lit"
                    :"Offline: nearby friends, phone-to-phone courier path");
        fetchWeather();
    }
    void sendMessage(String text,LinearLayout parent){
        if(text.trim().isEmpty()){ toast("Write something first"); return; }
        boolean net=Net.online(this);
        String route=Logic.routeChoice(net&&online,mesh.peers.size()>0);
        Store.Pkt p=store.add("message",homePara,homeDistrict,"Message",text,myId,
            net&&online?"carrying":"queued");
        TextView st=tv("Envelope sealed · route: "+route+" · state: "+p.state,13,GOLD,false);
        parent.addView(st);
        if(net&&online){
            Net.relayPublish("livingworld-"+homeDistrict.toLowerCase().replace(' ','-'),
                p.id+"|"+myId+"|"+homePara+"|"+text,r->runOnUiThread(()->{
                    store.setState(p.id,r); st.setText("Envelope · route: "+route+" · state: "+r);
                }));
        }
    }
    void sos(){
        Store.Pkt p=store.add("sos",homePara,homeDistrict,"SOS — help needed in "+homePara,
            "Emergency alert from "+myName,myId,Net.online(this)?"carrying":"queued");
        if(Net.online(this)) Net.relayPublish("livingworld-sos-"+homeDistrict.toLowerCase(),
            p.id+"|SOS|"+homePara,r->{});
        toast("SOS sent para-first: "+homePara+" → nearby paras → "+homeDistrict);
        show(3);
    }
    // ---------- 2 LIQUID UI ----------
    void liquid(){ liquidScreen(null); }
    void liquidScreen(String intent){
        header("Liquid UI","Say or write in Bangla / English — screen assembles itself. Ordinary menu is always one tap away (bottom bar).");
        LinearLayout ic=card("What do you want to do?",null);
        EditText q=input(ic,"e.g. বন্ধুকে খাম পাঠাও · রক্ত লাগবে · আবহাওয়া কেমন · send message");
        LinearLayout qr=new LinearLayout(this); ic.addView(qr);
        chip(qr,"🎤 Voice",v->voiceInto(q));
        chip(qr,"↩ Undo",v->{ if(!liquidUndo.isEmpty()){ body.removeAllViews(); liquidScreen(liquidUndo.pop()); }
                               else toast("Nothing to undo"); });
        chip(qr,"☰ Ordinary menu",v->ordinaryMenu());
        btn(ic,"Assemble my screen  →",v->{
            String text=q.getText().toString();
            String parsed=Logic.parseIntent(text);
            liquidUndo.push(intent==null?"":intent);
            store.kvSet("liquidLast",text);
            body.removeAllViews(); liquidScreen(parsed);
        });
        // frequent-first suggestions (habit learned on this phone only)
        LinearLayout sc=card("One-tap intents","Most-used first — learned on your phone, never sent anywhere.");
        String[][] sugg={{"✉ Send envelope","send"},{"🩸 Blood","blood"},{"🌦 Weather","weather"},
            {"📍 My para","places"},{"📋 Report","report"},{"🛡 Guardian routine","guardian"},
            {"🛺 Rickshaw fare","fare"},{"💊 Medicine","medicine"}};
        java.util.Arrays.sort(sugg,(a,b)->Integer.compare(
            Logic.parseIntSafe(store.kv("use_"+b[1],"0")),Logic.parseIntSafe(store.kv("use_"+a[1],"0"))));
        LinearLayout cur=new LinearLayout(this); sc.addView(cur);
        for(int i=0;i<sugg.length;i++){ final String act=sugg[i][1];
            if(i%2==0&&i>0){ cur=new LinearLayout(this); sc.addView(cur); }
            chip(cur,sugg[i][0],v->{ liquidUndo.push(intent==null?"":intent);
                body.removeAllViews(); liquidScreen(act); });
        }
        // context blocks, assembled by real context
        int hour=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        int pct=batteryPct();
        if(intent==null||intent.isEmpty()){
            String greet=hour<12?"Good morning":hour<17?"Good afternoon":hour<20?"Good evening":"Good night";
            LinearLayout cc=card(greet+", "+myName,
                homePara+", "+homeDistrict+" · "+weatherText
                +(pct>=0?"\n🔋 Battery "+pct+"%":"")
                +"\n"+(online?"● Online — sky paths open":"○ Offline — nearby mesh + courier"));
            if(pct>=0&&pct<=20) chip(cc,"🪶 Battery low — turn Lite ON",v->{
                lite=true; store.kvSet("lite","1"); toast("Lite on"); body.removeAllViews(); liquidScreen(null); });
            if(!online) chip(cc,"🌐 Try Online",v->{ switchMode(true); show(0); });
            List<Store.Pkt> recent=store.list(null);
            if(!recent.isEmpty()){
                LinearLayout rc=card("Recent on your phone",null);
                for(int i=0;i<Math.min(3,recent.size());i++)
                    rc.addView(tv("• "+recent.get(i).title+" · "+recent.get(i).state,13,TXT,false));
            }
            return;
        }
        store.kvSet("use_"+intent,String.valueOf(Logic.parseIntSafe(store.kv("use_"+intent,"0"))+1));
        if(intent.equals("unknown")||intent.startsWith("ambiguous:")){
            LinearLayout uc=card("I am not sure — I will not fake understanding",
                intent.equals("unknown")?"That intent is not in my safe list yet. Pick what you meant:"
                    :"That could mean more than one thing. Pick one:");
            String[] opts=intent.equals("unknown")
                ?new String[]{"send","report","weather","places","guardian"}
                :intent.substring(10).split(",");
            LinearLayout orow=new LinearLayout(this); orow.setOrientation(LinearLayout.VERTICAL); uc.addView(orow);
            for(String o:opts){ final String act=o;
                chip(orow,"→ "+act,v->{ body.removeAllViews(); liquidScreen(act); }); }
            return;
        }
        liquidBlock(intent);
    }
    void liquidBlock(String act){
        switch(act){
            case "send": {
                LinearLayout c=card("✉ Envelope","Any language. Confirmation before it leaves your phone.");
                EditText m=input(c,"Write message…");
                LinearLayout r=new LinearLayout(this); c.addView(r);
                chip(r,"🎤 Voice",v->voiceInto(m));
                btn(c,"Review & send",v->{
                    String t=m.getText().toString(); if(t.trim().isEmpty()){ toast("Write something first"); return; }
                    confirm("Send this envelope?","“"+t+"”\nRoute: "
                        +Logic.routeChoice(Net.online(this)&&online,mesh.peers.size()>0),
                        ()->sendMessage(t,c));
                });
                break; }
            case "sos": {
                LinearLayout c=card("🚨 SOS","Para-first emergency alert. Confirmation required.");
                btn(c,"Send SOS to "+homePara,v->confirm("Send SOS now?",
                    "Alert goes para-first: "+homePara+" → nearby → "+homeDistrict,()->sos()));
                break; }
            case "blood": case "fare": case "medicine": {
                LinearLayout c=card(act.equals("blood")?"🩸 Blood":act.equals("fare")?"🛺 Rickshaw fare":"💊 Medicine",
                    "Opens Para Help with everything ready.");
                btn(c,"Open Para Help",v->show(5)); break; }
            case "report": {
                LinearLayout c=card("📋 Report","Signed packet, para-first board, no database.");
                btn(c,"Open Report Centre",v->show(3)); break; }
            case "weather": {
                LinearLayout c=card("🌦 Weather — "+homeDistrict,weatherText);
                btn(c,"Refresh live weather",v->{ fetchWeather(); toast("Checking…"); show(1); });
                chip(c,"🌧 Rain preview in World",v->{ show(0);
                    if(world!=null){ world.raining=true; } toast("Rain preview on (labelled)"); });
                break; }
            case "places": {
                LinearLayout c=card("📍 "+homePara+", "+homeDistrict,"Whole Bangladesh: 64 districts, para search, add-my-area.");
                btn(c,"Open Places",v->show(7)); break; }
            case "offline": {
                LinearLayout c=card("📴 Offline mesh","Nearby phones, courier hops, queued honestly when no path.");
                btn(c,"Go Offline",v->{ switchMode(false); show(0); });
                chip(c,"📡 Start Bluetooth mesh",v->ensureBle()); break; }
            case "online": {
                LinearLayout c=card("🌐 Online","Blocked honestly when there is no internet — never faked.");
                btn(c,"Go Online",v->{ switchMode(true); show(0); }); break; }
            case "guardian": {
                LinearLayout c=card("🛡 Life Guardian","Routine, held notifications, Bengali summary, morning brief.");
                btn(c,"Open Guardian",v->show(2)); break; }
            case "queue": case "future": {
                LinearLayout c=card("🔮 Future World","Queue Twin, Bazaar X-Ray, Living Bus and 7 more modules.");
                btn(c,"Open Future World",v->show(6)); break; }
            case "update": {
                LinearLayout c=card("⬆ Update","Version "+VERSION+" · big box + changelog + one-tap install.");
                btn(c,"Check for update",v->checkUpdate(true)); break; }
            case "lite": {
                LinearLayout c=card("🪶 Lite Mode",lite?"Lite is ON":"Lite is OFF");
                btn(c,lite?"Turn Lite OFF":"Turn Lite ON",v->{ lite=!lite;
                    store.kvSet("lite",lite?"1":"0"); body.removeAllViews(); liquidScreen("lite"); });
                break; }
            case "voice": {
                LinearLayout c=card("🎤 Voice","Speak Bangla/English/Hindi, hear it back.");
                EditText m=input(c,"Spoken text appears here…");
                LinearLayout r=new LinearLayout(this); c.addView(r);
                chip(r,"🎤 Speak",v->voiceInto(m));
                chip(r,"🔊 Hear",v->speak(m.getText().toString())); break; }
            default: {
                LinearLayout c=card("🌍 Living World","Walking friends, Online/Offline world, sticky composer.");
                btn(c,"Open World",v->show(0)); break; }
        }
    }
    void confirm(String title,String msg,Runnable ok){
        new AlertDialog.Builder(this).setTitle(title).setMessage(msg)
            .setPositiveButton("Yes, do it",(d,w)->ok.run())
            .setNegativeButton("Cancel",null).show();
    }
    void ordinaryMenu(){
        String[] items={"World","Liquid","Guardian","Reports","Mesh","Para Help","Future","Places","Me"};
        new AlertDialog.Builder(this).setTitle("Ordinary menu — always one tap away")
            .setItems(items,(d,w)->show(w)).show();
    }
    // ---------- 3 LIFE GUARDIAN ----------
    String hhmm(int min){ return String.format("%02d:%02d",min/60,min%60); }
    int parseHhmm(String s,int def){
        try{ String[] p=s.trim().split(":"); return Integer.parseInt(p[0])*60+Integer.parseInt(p[1]); }
        catch(Exception e){ return def; }
    }
    boolean guardianAccessGranted(){
        try{
            String enabled=android.provider.Settings.Secure.getString(
                getContentResolver(),"enabled_notification_listeners");
            return enabled!=null&&enabled.contains(getPackageName());
        }catch(Exception e){ return false; }
    }
    void guardian(){
        header("Life Guardian","Your routine guards your attention. Works offline. Nothing leaves this phone.");
        boolean on=store.kv("guardianOn","0").equals("1");
        int fs=Logic.parseIntSafe(store.kv("focusStart","1140"));
        int fe=Logic.parseIntSafe(store.kv("focusEnd","1260"));
        String label=store.kv("focusLabel","Study");
        Calendar cal=Calendar.getInstance();
        int nowMin=cal.get(Calendar.HOUR_OF_DAY)*60+cal.get(Calendar.MINUTE);
        boolean inFocus=on&&Logic.inFocus(nowMin,fs,fe);
        // morning brief
        List<Store.Pkt> held=store.list("notif");
        int urgent=0; java.util.Set<String> apps=new java.util.HashSet<>();
        for(Store.Pkt p:held){ if(p.title.startsWith("URGENT")) urgent++;
            String[] parts=p.title.replace("URGENT · ","").split(" · ");
            if(parts.length>0) apps.add(parts[0]); }
        LinearLayout brief=card("☀ Morning brief",
            homePara+", "+homeDistrict+" · "+weatherText+"\n"
            +"Routine: "+label+" "+hhmm(fs)+"–"+hhmm(fe)+(inFocus?" · FOCUS NOW — holding non-urgent":"")+"\n"
            +Logic.guardianSummary(held.size(),urgent,apps.size()));
        LinearLayout br=new LinearLayout(this); brief.addView(br);
        final String briefText=Logic.guardianSummary(held.size(),urgent,apps.size());
        chip(br,"🔊 Hear brief (Bangla)",v->{
            if(tts!=null){ tts.setLanguage(new Locale("bn","BD"));
                tts.speak(briefText,
                    TextToSpeech.QUEUE_FLUSH,null,"guardian"); }
        });
        chip(br,textScale>1f?"Aa Large text ON":"Aa Large text",v->{
            boolean big=textScale<=1f; textScale=big?1.3f:1f;
            store.kvSet("largeText",big?"1":"0"); show(2); });
        // routine editor (user sets it — phone never guesses religious times)
        LinearLayout rc=card("🕐 My routine","You set it. Study / sleep / exam / prayer — your choice, your times.");
        EditText lbl=input(rc,"Focus label (Study, Sleep, Exam…)"); lbl.setText(label);
        EditText st=input(rc,"Focus starts HH:MM (e.g. 19:00)"); st.setText(hhmm(fs));
        EditText en=input(rc,"Focus ends HH:MM (e.g. 21:00)"); en.setText(hhmm(fe));
        EditText exc=input(rc,"Always-through names/words, comma separated (e.g. Ammu, Abbu)");
        exc.setText(store.kv("exceptions",""));
        btn(rc,"Save routine",v->{
            store.kvSet("focusLabel",lbl.getText().toString().trim().isEmpty()?"Study":lbl.getText().toString().trim());
            store.kvSet("focusStart",String.valueOf(parseHhmm(st.getText().toString(),1140)));
            store.kvSet("focusEnd",String.valueOf(parseHhmm(en.getText().toString(),1260)));
            store.kvSet("exceptions",exc.getText().toString());
            toast("Routine saved"); show(2);
        });
        btn(rc,on?"Guardian is ON — tap to turn OFF":"Turn Guardian ON",v->{
            store.kvSet("guardianOn",on?"0":"1"); show(2); });
        // notification access — asked once, only when feature first used
        boolean access=guardianAccessGranted();
        LinearLayout ac=card("🔔 Notification holding",
            access?"Access granted. During focus, non-urgent notifications are snoozed and "
                  +"Android returns the ORIGINAL automatically at focus end — never deleted. "
                  +"Calls, alarms and your always-through list come straight through."
                  :"Access not granted yet — holding cannot work without it, and Guardian "
                  +"will not pretend. Routine, brief and forecasts still work.");
        if(!access) btn(ac,"Allow notification access (asked once)",v->{
            try{ startActivity(new Intent(
                "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")); }
            catch(Exception e){ toast("Open Settings → Notifications → Device & app notifications"); }
        });
        // held list = copies; originals untouched in the shade / return after snooze
        LinearLayout hc=card("📥 Held & urgent copies",
            held.isEmpty()?"Nothing held yet. Copies appear here; originals are never deleted.":"");
        for(int i=0;i<Math.min(held.size(),30);i++){
            Store.Pkt p=held.get(i);
            hc.addView(tv((p.state.equals("held")?"⏸ ":"⚡ ")+p.title
                +(p.body.isEmpty()?"":" — "+p.body)
                +" · "+Logic.ago(p.created,System.currentTimeMillis()),13,TXT,false));
        }
        if(!held.isEmpty()) chip(hc,"Clear copies (originals stay)",v->{
            for(Store.Pkt p:held) store.setState(p.id,"resolved");
            store.prune(); toast("Copies cleared — original notifications untouched"); show(2); });
        // data / battery forecast from real usage
        LinearLayout fc=card("🔋📶 Forecast",null);
        int pct=batteryPct();
        double drain=0; try{ drain=Double.parseDouble(store.kv("battDrain","0")); }catch(Exception ignored){}
        double bh=Logic.batteryHoursLeft(pct,drain);
        fc.addView(tv("Battery: "+(pct>=0?pct+"%":"unknown")
            +(bh>0?" · at your recent drain ≈ "+String.format("%.1f",bh)+" hours left"
                  :" · drain rate still learning (open the app a few times)"),14,TXT,false));
        long mobileBytes=android.net.TrafficStats.getMobileRxBytes()
                        +android.net.TrafficStats.getMobileTxBytes();
        double usedMb=mobileBytes<0?-1:mobileBytes/1048576.0;
        EditText limit=input(fc,"Your data pack size in MB (e.g. 10240 for 10 GB)");
        limit.setText(store.kv("dataLimitMb",""));
        EditText days=input(fc,"Days left in pack (e.g. 12)");
        days.setText(store.kv("dataDays",""));
        btn(fc,"Forecast my data",v->{
            store.kvSet("dataLimitMb",limit.getText().toString());
            store.kvSet("dataDays",days.getText().toString());
            double lim=0,dl=0;
            try{ lim=Double.parseDouble(limit.getText().toString());
                 dl=Double.parseDouble(days.getText().toString()); }catch(Exception ignored){}
            if(lim<=0||dl<=0){ toast("Write pack size and days left"); return; }
            double perDay=lim/dl;
            fc.addView(tv("Safe budget ≈ "+Math.round(perDay)+" MB/day for "+Math.round(dl)
                +" days. Mobile data used since phone restart: "
                +(usedMb>=0?Math.round(usedMb)+" MB (real counter, labelled)":"counter unavailable")
                +". Heavy days? Lite mode + Offline mesh save data.",13,GOLD,false));
        });
        chip(fc,"🪶 Turn Lite ON to save battery/data",v->{
            lite=true; store.kvSet("lite","1"); toast("Lite on"); });
    }
    // ---------- 4 REPORT CENTRE ----------
    void reports(){
        header("Report Centre","No database — signed packets on phones. Para first, then nearby, then district.");
        LinearLayout nc=card("New report",null);
        String[] types={"Road flooded","Road blocked","Shelter open","Pharmacy","Hazard","Scam number","Bus problem","Price too high"};
        final String[] chosen={types[0]};
        LinearLayout tr=new LinearLayout(this); tr.setOrientation(LinearLayout.VERTICAL); nc.addView(tr);
        LinearLayout cur=new LinearLayout(this); tr.addView(cur);
        for(int i=0;i<types.length;i++){ final String t=types[i];
            if(i%3==0&&i>0){ cur=new LinearLayout(this); tr.addView(cur); }
            chip(cur,t,v->{ chosen[0]=t; toast("Type: "+t); });
        }
        EditText title=input(nc,"What happened? (e.g. Water on road near bazaar)");
        btn(nc,"Send report packet",v->{
            if(title.getText().toString().trim().isEmpty()){ toast("Write what happened"); return; }
            Store.Pkt p=store.add("report",homePara,homeDistrict,chosen[0]+": "+title.getText(),
                "Reported in "+homePara,myId,Net.online(this)?"carrying":"queued");
            if(Net.online(this)) Net.relayPublish(
                "livingworld-"+homeDistrict.toLowerCase().replace(' ','-'),
                p.id+"|report|"+homePara+"|"+p.title,r->runOnUiThread(()->show(3)));
            toast("Packet signed & stored on phone · "+p.state); show(3);
        });
        LinearLayout dc=card("How reports travel","You report → signed packet on your phone → nearby phones (BLE/Wi-Fi) → internet phone bridges via free public relay → every phone builds its own para board → confirm votes → resolved/expired (48h).");
        List<Store.Pkt> all=store.list(null);
        LinearLayout bc=card("Live Board — "+homePara+" first",
            all.isEmpty()?"No packets yet. Your first report will appear here.":"");
        // para-first ordering
        Collections.sort(all,(a,b)->{
            int pa=a.para.equals(homePara)?0:1, pb=b.para.equals(homePara)?0:1;
            return pa!=pb?pa-pb:Long.compare(b.created,a.created);
        });
        for(Store.Pkt p:all){
            LinearLayout item=new LinearLayout(this); item.setOrientation(LinearLayout.VERTICAL);
            item.setBackground(glass(0xCC0D2236,14)); item.setPadding(dp(12),dp(8),dp(12),dp(8));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
            lp.setMargins(0,dp(5),0,dp(5)); item.setLayoutParams(lp);
            item.addView(tv(p.title,15,TXT,true));
            item.addView(tv(p.para+", "+p.district+" · "+Logic.ago(p.created,System.currentTimeMillis())
                +" · "+p.state+" · ✓"+p.confirms+" ✗"+p.denies+" · packet "+p.id,12,MUT,false));
            LinearLayout vr=new LinearLayout(this); item.addView(vr);
            chip(vr,"✓ Confirm",v->{ store.vote(p.id,true); show(3); });
            chip(vr,"✗ Wrong",v->{ store.vote(p.id,false); show(3); });
            chip(vr,"✔ Resolved",v->{ store.setState(p.id,"resolved"); show(3); });
            bc.addView(item);
        }
    }
    // ---------- 5 MESH ----------
    void meshScreen(){
        header("Universal Mesh","All networks together — app auto-uses whichever is needed. No manual bitchat/Meshtastic/Briar choice.");
        LinearLayout c=card("Auto-route now",Logic.routeChoice(Net.online(this)&&online,mesh.peers.size()>0)
            +"\n"+mesh.status+"\nFallbacks: online relay → Bluetooth courier → queued on phone. "
            +"Public/emergency bridge only — other apps' private chats are never read.");
        EditText msg=input(c,"Message (any language)…");
        btn(c,"Send envelope",v->sendMessage(msg.getText().toString(),c));
        chip(c,"📡 Start Bluetooth mesh (asks permission once)",v->{ ensureBle();
            toast(mesh.status); });
        LinearLayout pc=card("Presence — how offline knows",
            "Friend's phone checks GPS + offline para map (or manual para), sends a signed "
            +"ID+para packet. It passes phone → phone → phone. Your phone knows only after "
            +"the packet arrives; until then it shows last-known with time, or Unknown. Never fake live.");
        pc.addView(tv("You: "+myName+" "+myId+" · "+(presenceMode.equals("hide")?"hidden"
            :presenceMode.equals("district")?homeDistrict:homePara)+" · just now",14,TXT,false));
        pc.addView(tv("Example friend: Mokamtala · 12m ago (example, labelled)",13,MUT,false));
        LinearLayout pr=new LinearLayout(this); pc.addView(pr);
        chip(pr,"Share para",v->{ presenceMode="para"; store.kvSet("presence","para"); show(4); });
        chip(pr,"District only",v->{ presenceMode="district"; store.kvSet("presence","district"); show(4); });
        chip(pr,"Hide me",v->{ presenceMode="hide"; store.kvSet("presence","hide"); show(4); });
        btn(pc,"📍 Check my para by GPS",v->gpsPara(pc));
        LinearLayout dc=card("Serial diagram","1 You → 2 Smart courier brain → 3 Battery duty rotation → 4 Universal bridge → 5 Offline mesh / online relay → 6 Friend's house");
    }
    void gpsPara(LinearLayout parent){
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION},13);
            toast("Location permission asked once for GPS para — tap again after allowing");
            return;
        }
        try{
            LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);
            Location loc=lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if(loc==null) loc=lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if(loc==null){ parent.addView(tv("GPS: no fix yet — go under open sky, or set para manually in Places.",13,GOLD,false)); return; }
            Places.District best=null; double bd=1e18;
            for(Places.District d:places.districts){
                double dd=Math.pow(d.lat-loc.getLatitude(),2)+Math.pow(d.lon-loc.getLongitude(),2);
                if(dd<bd){ bd=dd; best=d; }
            }
            parent.addView(tv("GPS fix: nearest district "+best.name
                +" (para boundary data is partial — confirm your para in Places). Exact home is never shared.",13,TXT,false));
        }catch(SecurityException e){ toast("Location permission needed"); }
    }

    // ---------- 6 PARA HELP (8) ----------
    void paraHelp(){
        header("Para Help","Eight para-level helpers. Example people are labelled Example.");
        // 1 Blood
        LinearLayout blood=card("🩸 Blood Donor Finder","Opt-in only. Contact shared only after donor accepts.");
        EditText grp=input(blood,"Blood group needed (e.g. B+)");
        btn(blood,"Emergency request — alert nearby donors first",v->{
            String g=grp.getText().toString().trim(); if(g.isEmpty()){ toast("Write blood group"); return; }
            store.add("blood",homePara,homeDistrict,"Blood needed: "+g,"Hospital help in "+homePara,
                myId,Net.online(this)?"carrying":"queued");
            if(Net.online(this)) Net.relayPublish("livingworld-blood-"+homeDistrict.toLowerCase(),
                "blood|"+g+"|"+homePara,r->{});
            blood.addView(tv("Alert packet sent para-first for "+g+". Example donor (labelled): "
                +"Arif, "+g+", "+homePara+" — tap Accept in real use to reveal contact.",13,GOLD,false));
        });
        chip(blood,"I can donate — add my donor card",v->{
            store.kvSet("donor",grp.getText().toString()); toast("Donor card saved on your phone"); });
        // 2 Lost
        LinearLayout lost=card("🔎 Lost & Found","Para-first alert. Found closes it. Expires in 48h.");
        EditText lostWhat=input(lost,"Who/what is lost? (name, age, clothes…)");
        btn(lost,"Publish lost alert",v->{
            if(lostWhat.getText().toString().trim().isEmpty()){ toast("Describe first"); return; }
            store.add("lost",homePara,homeDistrict,"Lost: "+lostWhat.getText(),
                "Last seen in "+homePara,myId,Net.online(this)?"carrying":"queued");
            toast("Lost alert travelling para-first"); show(3);
        });
        // 3 Power/water
        LinearLayout pw=card("💡 Load Shedding & Water","One tap reports; merged para board with time.");
        LinearLayout pwr=new LinearLayout(this); pw.addView(pwr);
        chip(pwr,"Power gone",v->powerReport(pw,"Power gone"));
        chip(pwr,"Power back",v->powerReport(pw,"Power back"));
        chip(pwr,"Water problem",v->powerReport(pw,"Water problem"));
        chip(pwr,"Water OK",v->powerReport(pw,"Water OK"));
        for(Store.Pkt p:store.list("power"))
            pw.addView(tv("• "+p.title+" — "+p.para+" · "+Logic.ago(p.created,System.currentTimeMillis()),13,TXT,false));
        // 4 Medicine
        LinearLayout med=card("💊 Medicine Finder","Nearby pharmacy stock, last-checked time. Example stock labelled.");
        EditText medName=input(med,"Medicine name (e.g. ORS, Napa)");
        btn(med,"Search nearby",v->{
            String m=medName.getText().toString().trim(); if(m.isEmpty()){ toast("Write medicine"); return; }
            med.addView(tv("Example pharmacy (labelled), "+homePara+": "+m+" — in stock, checked 20m ago. "
                +"Real pharmacies update stock by packet.",13,TXT,false));
            store.add("medicine",homePara,homeDistrict,"Medicine request: "+m,"",myId,"queued");
        });
        // 5 Work + fare
        LinearLayout work=card("🧰 Daily Work & Rickshaw Fare","Para job board + fair fare estimate (model, labelled).");
        EditText job=input(work,"Work offered/wanted (e.g. Mason helper, ৳800/day)");
        btn(work,"Post to para board",v->{
            if(job.getText().toString().trim().isEmpty()){ toast("Write the work"); return; }
            store.add("work",homePara,homeDistrict,"Work: "+job.getText(),"",myId,"queued");
            toast("Posted"); show(5);
        });
        for(Store.Pkt p:store.list("work"))
            work.addView(tv("• "+p.title+" — "+p.para,13,TXT,false));
        EditText km=input(work,"Rickshaw distance in km (e.g. 3.5)");
        btn(work,"Fair fare estimate",v->{
            try{ double d=Double.parseDouble(km.getText().toString());
                int[] f=Logic.fareRange(d);
                work.addView(tv("Fair fare ≈ ৳"+f[0]+"–৳"+f[1]+" for "+d+" km (estimate, not fixed price)",14,GOLD,true));
            }catch(Exception e){ toast("Write distance like 3.5"); }
        });
        // 6 Identity recovery
        LinearLayout idc=card("🔐 Identity Recovery (no database)",
            "12-word phrase restores name/#ID/friends on a new phone. Never share it with anyone.");
        btn(idc,"Create backup phrase",v->{
            String phrase=Logic.newPhrase();
            store.kvSet("phraseHash",Logic.sha(phrase));
            idc.addView(tv("Write these 12 words on paper (shown once):\n"+phrase,14,GOLD,true));
        });
        EditText restore=input(idc,"Restore: type your 12 words");
        btn(idc,"Restore my identity",v->{
            String ph=restore.getText().toString().trim().toLowerCase();
            if(Logic.sha(ph).equals(store.kv("phraseHash",""))){
                myId=Logic.shortId(Logic.sha(ph)); store.kvSet("seed",Logic.sha(ph));
                toast("Identity restored: "+myId); show(0);
            } else toast("Phrase does not match — check words and order");
        });
        // 7 Lite
        LinearLayout liteC=card("🪶 Lite Mode","Cheap phones: less animation, battery-saver relay, honest FPS.");
        btn(liteC,lite?"Lite is ON — tap to turn off":"Turn Lite ON",v->{
            lite=!lite; store.kvSet("lite",lite?"1":"0"); toast(lite?"Lite on":"Lite off"); show(5);
        });
        // 8 Voice
        LinearLayout voice=card("🎤 Voice Everything","Speak Bangla/English/Hindi; hear replies. Some phones need internet for speech — fallback is typing, shown honestly.");
        EditText vtext=input(voice,"Spoken text will appear here…");
        LinearLayout vr=new LinearLayout(this); voice.addView(vr);
        chip(vr,"🎤 Speak",v->voiceInto(vtext));
        chip(vr,"🔊 Hear",v->speak(vtext.getText().toString()));
        btn(voice,"Send as message",v->sendMessage(vtext.getText().toString(),voice));
    }
    void powerReport(LinearLayout parent,String what){
        store.add("power",homePara,homeDistrict,what+" in "+homePara,"",myId,
            Net.online(this)?"carrying":"queued");
        toast(what+" reported for "+homePara); show(5);
    }
    // ---------- 7 FUTURE WORLD (10) ----------
    void future(){
        header("Future World","10 futuristic modules. Honest model labels where sensors/field data are needed.");
        String[][] mods={
          {"🥽 Bazaar X-Ray","Photo of fish/meat/vegetable → freshness signs, weight RANGE, fair-price RANGE, Bangla bargaining line. Never fake exact.","Take photo / estimate"},
          {"🛡 Reality Shield","AI voice-clone scam protection: risk meter, family code word (never stored), callback saved number, OTP warning.","Run scam drill"},
          {"🤫 Silent Bangla","Mouth words silently, camera lip-reads Bangla. Research-stage — model demo, honest label.","Try model"},
          {"🚌 Living Bus","Passenger phones = bus GPS: location, crowd, fare check, unsafe driving, offline stop board.","Check fare"},
          {"🏠 Home Twin","One home scan → sun/heat/noise/signal/water/load-shedding/flood scores before renting.","Score my area"},
          {"🌐 Universal Mesh","Living World + bitchat + Meshtastic + Briar public channels, auto-route. See Mesh tab.","Open Mesh"},
          {"🤟 BdSL Interpreter","Bangladesh Sign Language camera model → Bangla text/voice. Model demo.","Try model"},
          {"🌊 Road & Flood Guardian","Para road/flood reports, safe-route board. Feeds Report Centre.","See reports"},
          {"👴 Elder Care Twin","Medicine reminders, daily check-in, family alert if no response.","Add medicine"},
          {"🎟 Queue Twin","Token + people ahead for clinic/office, come when your turn is near.","Take token"},
        };
        for(String[] m:mods){
            LinearLayout c=card(m[0],m[1]);
            btn(c,m[2],v->moduleAction(m[0],c));
        }
    }
    void moduleAction(String name,LinearLayout c){
        long now=System.currentTimeMillis();
        if(name.contains("Bazaar")){
            c.addView(tv("Example estimate (labelled): Rui fish, freshness good (clear eyes, red gills), "
                +"weight ≈ 0.8–1.1 kg, fair price ≈ ৳320–৳420. Bargain: “ভাই, ৩৫০ টাকায় দেন, প্রতিদিন নেব।”",13,TXT,false));
            try{ startActivity(new Intent("android.media.action.IMAGE_CAPTURE")); }
            catch(Exception e){ toast("Camera unavailable — estimate model still works"); }
        } else if(name.contains("Shield")){
            c.addView(tv("Drill: caller says “I am your son, send money now, don't tell anyone.” "
                +"Risk 97% — voice-clone signs. Ask family code word, hang up, callback saved number. "
                +"Never share OTP.",13,GOLD,false));
        } else if(name.contains("Silent")){
            c.addView(tv("Model output (labelled demo): “পানি দাও” — real Bangla lip-reading needs "
                +"Android camera model + field training.",13,TXT,false));
        } else if(name.contains("Bus")){
            c.addView(tv(homeDistrict+" route model: fare should be ৳30, conductor asked ৳60 — "
                +"overcharge caught. Crowd: medium. Next stop board works offline.",13,TXT,false));
        } else if(name.contains("Home")){
            c.addView(tv(homePara+" model scores: sun 8/10, heat 6/10, noise 5/10, signal 8/10, "
                +"water 7/10, load-shedding 6/10, flood risk low (model estimate).",13,TXT,false));
        } else if(name.contains("Mesh")){ show(4); }
        else if(name.contains("BdSL")){
            c.addView(tv("Model output (labelled demo): sign recognised as “ধন্যবাদ” (thank you).",13,TXT,false));
        } else if(name.contains("Road")){ show(3); }
        else if(name.contains("Elder")){
            store.add("elder",homePara,homeDistrict,"Medicine reminder set","Daily check-in on",myId,"queued");
            c.addView(tv("Medicine reminder + daily check-in saved. Family alert packet if no response.",13,TXT,false));
        } else if(name.contains("Queue")){
            int token=200+(int)(now%90);
            c.addView(tv("Your token: "+token+" · 14 people ahead (model). "
                +"You will get a packet alert when 3 remain.",14,GOLD,true));
            store.add("queue",homePara,homeDistrict,"Queue token "+token,"14 ahead",myId,"queued");
        }
    }

    // ---------- 8 PLACES ----------
    void placesScreen(){
        header("Places — whole Bangladesh",
            "8 divisions · 64 districts · "+places.upazilaCount()+" upazilas · "
            +places.unionCount()+" unions/wards · "
            +String.format("%,d",places.villageCount())+" BBS villages · "
            +String.format("%,d",places.areaCount())+" areas/paras "
            +"(GeoNames + OpenStreetMap). Para level still partial — add yours.");
        LinearLayout sc=card("Search any place",null);
        EditText q=input(sc,"Search English or Bangla: Nataipara, নাতাইপাড়া, Mirpur, মিরপুর…");
        LinearLayout results=new LinearLayout(this); results.setOrientation(LinearLayout.VERTICAL);
        sc.addView(results);
        btn(sc,"Search",v->{
            results.removeAllViews();
            List<String> hits=places.search(q.getText().toString(),40);
            if(hits.isEmpty()) results.addView(tv("Not found — add it below as your area.",13,GOLD,false));
            for(String hit:hits){
                TextView t=tv("📍 "+hit,14,TXT,false); t.setPadding(dp(8),dp(10),dp(8),dp(10));
                t.setOnClickListener(x->setHomeFromHit(hit));
                results.addView(t);
            }
        });
        LinearLayout bc=card("Bogura — all 12 upazilas",null);
        LinearLayout cur=new LinearLayout(this); bc.addView(cur);
        List<String> bog=places.upazilas.get("Bogura");
        if(bog!=null) for(int i=0;i<bog.size();i++){ final String u=bog.get(i);
            if(i%3==0&&i>0){ cur=new LinearLayout(this); bc.addView(cur); }
            chip(cur,u,v->toast(u+", Bogura — unions: "
                +(places.unions.get("Bogura|"+u)==null?0:places.unions.get("Bogura|"+u).size())));
        }
        LinearLayout dc=card("Choose district",null);
        LinearLayout dcur=new LinearLayout(this); dc.addView(dcur);
        for(int i=0;i<places.districts.size();i++){ final Places.District d=places.districts.get(i);
            if(i%3==0&&i>0){ dcur=new LinearLayout(this); dc.addView(dcur); }
            int[] cnt=places.districtCounts.get(d.name);
            chip(dcur,d.name+" ("+(cnt==null?0:cnt[0]+cnt[1])+")",v->browseDistrict(d.name));
        }
        LinearLayout ac=card("Add my area","Your para/village missing? Add it — saved on your phone, shared by packet.");
        EditText area=input(ac,"Your para / village name");
        btn(ac,"Add & set as home para",v->{
            String a=area.getText().toString().trim(); if(a.isEmpty()){ toast("Write area name"); return; }
            homePara=a; store.kvSet("para",a);
            store.add("area",a,homeDistrict,"New area added: "+a,"Community-added para",myId,"queued");
            toast("Home para: "+a+", "+homeDistrict); show(0);
        });
        LinearLayout wc=card("Why places?",
            "Home para → nearby friends → faster courier toward destination para → "
            + "para-first SOS/report alerts → district board. Exact home never shown.");
    }
    void browseDistrict(String district){
        body.removeAllViews();
        int[] cnt=places.districtCounts.get(district);
        header(district,"Browse hierarchy — "
            +(cnt==null?0:cnt[0])+" villages · "+(cnt==null?0:cnt[1])+" areas/paras. Tap a place to set home.");
        LinearLayout bc=card("Upazilas in "+district,null);
        LinearLayout cur=new LinearLayout(this); bc.addView(cur);
        int i=0;
        for(Map.Entry<String,Integer> e:places.upazilaCounts(district).entrySet()){
            final String up=e.getKey();
            if(i%2==0&&i>0){ cur=new LinearLayout(this); bc.addView(cur); }
            chip(cur,up+" ("+e.getValue()+")",v->browseUpazila(district,up));
            i++;
        }
        LinearLayout lc=card("Villages & areas (first 60 — search for any)",null);
        for(String hit:places.browse(district,null,60)){
            TextView t=tv("📍 "+hit,13,TXT,false); t.setPadding(dp(8),dp(8),dp(8),dp(8));
            t.setOnClickListener(x->setHomeFromHit(hit)); lc.addView(t);
        }
        LinearLayout nav2=card(null,null);
        chip(nav2,"← All districts",v->show(7));
        chip(nav2,"Set "+district+" as home district",v->{
            homeDistrict=district; store.kvSet("district",district);
            fetchWeather(); toast("Home district: "+district); show(7); });
        ((ScrollView)root.getChildAt(0)).scrollTo(0,0);
    }
    void browseUpazila(String district,String upazila){
        body.removeAllViews();
        header(upazila+", "+district,"Villages & areas — tap to set home para.");
        LinearLayout lc=card("Places (first 80 — search for any)",null);
        for(String hit:places.browse(district,upazila,80)){
            TextView t=tv("📍 "+hit,13,TXT,false); t.setPadding(dp(8),dp(8),dp(8),dp(8));
            t.setOnClickListener(x->setHomeFromHit(hit)); lc.addView(t);
        }
        LinearLayout nav2=card(null,null);
        chip(nav2,"← "+district,v->browseDistrict(district));
        ((ScrollView)root.getChildAt(0)).scrollTo(0,0);
    }
    void setHomeFromHit(String hit){
        String[] parts=hit.split(" › ");
        for(Places.District d:places.districts)
            for(String part:parts) if(part.equals(d.name)){ homeDistrict=d.name; store.kvSet("district",d.name); }
        String last=parts[parts.length-1];
        int cut=last.indexOf(" ("); if(cut>0) last=last.substring(0,cut);
        last=last.trim();
        homePara=last; store.kvSet("para",last); fetchWeather();
        toast("Home: "+homePara+", "+homeDistrict); show(0);
    }
    // ---------- 9 ME ----------
    void me(){
        header("Me","Version "+VERSION+" · honest limits inside");
        LinearLayout c=card(myName+" "+myId,homePara+", "+homeDistrict+" · presence: "+presenceMode);
        EditText nm=input(c,"Your name"); nm.setText(myName);
        btn(c,"Save name",v->{ myName=nm.getText().toString().trim();
            if(myName.isEmpty()) myName="Shahriar"; store.kvSet("name",myName); show(8); });
        LinearLayout uc=card("Update","Big update box appears here and on launch when a new version is out.");
        btn(uc,"Check for update",v->checkUpdate(true));
        LinearLayout hc=card("Honest limits",
            "• Browser demo was a model; this is the real Android app.\n"
            +"• BLE mesh + relay are real code, but multi-phone field test is still needed.\n"
            +"• Para/village list is partial — add yours; upazila level is complete.\n"
            +"• Silent Bangla / BdSL / Bazaar weight are model estimates, labelled.\n"
            +"• Premium/working verdict is yours on your iQOO Neo10.");
        LinearLayout cc=card("Changelog",String.join("\n\n",Logic.CHANGELOG));
    }
    void checkUpdate(boolean manual){
        Net.latestRelease(r->runOnUiThread(()->{
            if(r==null){ if(manual) toast("Update check failed — no internet or no release yet"); return; }
            String[] p=r.split("\\|",3);
            String tag=p[0].replace("v",""), apk=p.length>1?p[1]:"", body=p.length>2?p[2]:"";
            if(Logic.compareVersion(tag,VERSION)>0&&!apk.isEmpty()&&(manual||!tag.equals(store.kv("updateSeen","")))){
                new AlertDialog.Builder(this)
                    .setTitle("⬆ Update available: v"+tag)
                    .setMessage(body+"\n\nOne tap downloads and installs. Your data stays.")
                    .setPositiveButton("Download & install",(d,w)->downloadUpdate(apk))
                    .setNegativeButton("Later",(d,w)->store.kvSet("updateSeen",tag)).show();
            } else if(manual) toast("You are on the latest version v"+VERSION);
        }));
    }
    void downloadUpdate(String apkUrl){
        toast("Downloading update…");
        new Thread(()->{
            File out=new File(getCacheDir(),"LivingWorld-update.apk");
            boolean ok=Net.download(apkUrl,out);
            runOnUiThread(()->{
                if(!ok){ toast("Download failed — check internet and retry"); return; }
                Uri uri=Uri.parse("content://com.shahriar.livingworld.files/"+out.getName());
                Intent i=new Intent(Intent.ACTION_VIEW);
                i.setDataAndType(uri,"application/vnd.android.package-archive");
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            });
        }).start();
    }
    // ---------- voice ----------
    void voiceInto(EditText target){
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},12);
            toast("Microphone permission asked once for Voice — tap Voice again after allowing");
            return;
        }
        try{
            Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"bn-BD");
            i.putExtra(RecognizerIntent.EXTRA_PROMPT,"Speak — Bangla / English / Hindi");
            pendingVoice=target;
            startActivityForResult(i,42);
        }catch(Exception e){ toast("Voice unavailable on this phone — typing works"); }
    }
    EditText pendingVoice;
    protected void onActivityResult(int req,int res,Intent data){
        super.onActivityResult(req,res,data);
        if(req==42&&res==RESULT_OK&&data!=null&&pendingVoice!=null){
            ArrayList<String> r=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if(r!=null&&!r.isEmpty()) pendingVoice.setText(r.get(0));
        }
    }
    void speak(String text){
        if(text==null||text.trim().isEmpty()){ toast("Nothing to read"); return; }
        if(tts!=null) tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"lw");
    }
    protected void onPause(){ if(world!=null) world.pauseLoop(); super.onPause(); }
    protected void onResume(){ super.onResume(); if(world!=null&&curTab==0) world.resumeLoop();
        recordBatterySample(); }
    protected void onDestroy(){ if(tts!=null) tts.shutdown(); super.onDestroy(); }
}
