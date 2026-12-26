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
    public static final String VERSION = "1.0.0";
    Store store; Places places; Mesh mesh; TextToSpeech tts;
    LinearLayout root, body, nav;
    WorldView world;
    boolean online=true, lite=false;
    String myName, myId, homePara, homeDistrict, presenceMode;
    String weatherText="Weather: checking…";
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
        requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.BLUETOOTH_SCAN,Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_ADVERTISE,Manifest.permission.RECORD_AUDIO,
            Manifest.permission.POST_NOTIFICATIONS},7);
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        body=new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL);
        ScrollView sv=new ScrollView(this); sv.addView(body);
        root.addView(sv,new LinearLayout.LayoutParams(-1,0,1));
        nav=new LinearLayout(this); nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setBackgroundColor(0xF20A1E30); nav.setPadding(6,10,6,14);
        root.addView(nav);
        setContentView(root);
        String[] tabs={"World","Reports","Mesh","Para Help","Future","Places","Me"};
        for(int i=0;i<tabs.length;i++){ final int k=i;
            TextView t=new TextView(this); t.setText(tabs[i]); t.setTextColor(TXT);
            t.setTextSize(12); t.setGravity(Gravity.CENTER); t.setPadding(4,14,4,14);
            t.setOnClickListener(v->show(k));
            nav.addView(t,new LinearLayout.LayoutParams(0,-2,1));
        }
        mesh.start(myId+"|"+(presenceMode.equals("hide")?"hidden":homePara));
        fetchWeather();
        show(0);
        checkUpdate(false);
    }
    // ---------- UI helpers ----------
    int dp(int v){ return (int)(v*getResources().getDisplayMetrics().density); }
    GradientDrawable glass(int color,int radius){
        GradientDrawable g=new GradientDrawable(); g.setColor(color);
        g.setCornerRadius(dp(radius)); g.setStroke(dp(1),0x5540E0D0); return g;
    }
    TextView tv(String s,int size,int color,boolean bold){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size);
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
        Button b=new Button(this); b.setText(label); b.setTextColor(0xFF04222B);
        b.setTextSize(14); b.setAllCaps(false); b.setBackground(glass(ACC,14));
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
        LinearLayout h=new LinearLayout(this); h.setOrientation(LinearLayout.VERTICAL);
        h.setPadding(dp(18),dp(20),dp(18),dp(4));
        h.addView(tv(title,26,TXT,true)); if(sub!=null) h.addView(tv(sub,13,MUT,false));
        body.addView(h);
    }
    void show(int tab){
        body.removeAllViews();
        for(int i=0;i<nav.getChildCount();i++)
            ((TextView)nav.getChildAt(i)).setTextColor(i==tab?ACC:MUT);
        switch(tab){
            case 0: home(); break; case 1: reports(); break; case 2: meshScreen(); break;
            case 3: paraHelp(); break; case 4: future(); break; case 5: placesScreen(); break;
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
    String statusText(){
        return (online?"● Online":"○ Offline")+" · "+homePara+", "+homeDistrict+"\n"
             + weatherText+"\n"+mesh.status;
    }

    // ---------- 1 HOME ----------
    void home(){
        header("Living World","Engineered by Shahriar Hasan · "+myName+" "+myId);
        world=new WorldView(this); world.online=online; world.lite=lite; world.homePara=homePara;
        LinearLayout.LayoutParams wl=new LinearLayout.LayoutParams(-1,dp(430));
        wl.setMargins(dp(10),dp(6),dp(10),dp(6)); world.setLayoutParams(wl);
        body.addView(world);
        LinearLayout c=card(null,null);
        statusLine=tv(statusText(),13,TXT,false); c.addView(statusLine);
        LinearLayout row=new LinearLayout(this); c.addView(row);
        chip(row,"🌐 Go Online",v->switchMode(true));
        chip(row,"📴 Go Offline",v->switchMode(false));
        chip(row,"🌧 Rain preview",v->{ world.raining=!world.raining; world.invalidate();
            toast(world.raining?"Rain preview on (labelled preview)":"Rain preview off"); });
        chip(row,"📍 My para: "+homePara,v->show(5));
        // sticky-style composer right under world — never far down
        LinearLayout mc=card("Message a friend","Any language — Bangla, English, Hindi, anything. App auto-chooses the route.");
        EditText msg=input(mc,"Write message…");
        LinearLayout mr=new LinearLayout(this); mc.addView(mr);
        chip(mr,"🎤 Voice",v->voiceInto(msg));
        chip(mr,"🔊 Hear it",v->speak(msg.getText().toString()));
        btn(mc,"Send  →  auto-route",v->sendMessage(msg.getText().toString(),mc));
        LinearLayout qc=card("Quick serial map","1 World → 2 Reports → 3 Mesh → 4 Para Help → 5 Future → 6 Places → 7 Me");
        LinearLayout qr=new LinearLayout(this); qc.addView(qr);
        chip(qr,"🚨 SOS",v->sos());
        chip(qr,"🩸 Blood",v->show(3));
        chip(qr,"📋 Report",v->show(1));
        chip(qr,"🗺 Places",v->show(5));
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
                float p=Math.min(1f,(System.currentTimeMillis()-start)/1600f);
                world.morph=p; world.invalidate();
                if(p<1) h.postDelayed(this,16);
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
        show(1);
    }
    // ---------- 2 REPORT CENTRE ----------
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
                p.id+"|report|"+homePara+"|"+p.title,r->runOnUiThread(()->show(1)));
            toast("Packet signed & stored on phone · "+p.state); show(1);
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
            chip(vr,"✓ Confirm",v->{ store.vote(p.id,true); show(1); });
            chip(vr,"✗ Wrong",v->{ store.vote(p.id,false); show(1); });
            chip(vr,"✔ Resolved",v->{ store.setState(p.id,"resolved"); show(1); });
            bc.addView(item);
        }
    }
    // ---------- 3 MESH ----------
    void meshScreen(){
        header("Universal Mesh","All networks together — app auto-uses whichever is needed. No manual bitchat/Meshtastic/Briar choice.");
        LinearLayout c=card("Auto-route now",Logic.routeChoice(Net.online(this)&&online,mesh.peers.size()>0)
            +"\n"+mesh.status+"\nFallbacks: online relay → Bluetooth courier → queued on phone. "
            +"Public/emergency bridge only — other apps' private chats are never read.");
        EditText msg=input(c,"Message (any language)…");
        btn(c,"Send envelope",v->sendMessage(msg.getText().toString(),c));
        LinearLayout pc=card("Presence — how offline knows",
            "Friend's phone checks GPS + offline para map (or manual para), sends a signed "
            +"ID+para packet. It passes phone → phone → phone. Your phone knows only after "
            +"the packet arrives; until then it shows last-known with time, or Unknown. Never fake live.");
        pc.addView(tv("You: "+myName+" "+myId+" · "+(presenceMode.equals("hide")?"hidden"
            :presenceMode.equals("district")?homeDistrict:homePara)+" · just now",14,TXT,false));
        pc.addView(tv("Example friend: Mokamtala · 12m ago (example, labelled)",13,MUT,false));
        LinearLayout pr=new LinearLayout(this); pc.addView(pr);
        chip(pr,"Share para",v->{ presenceMode="para"; store.kvSet("presence","para"); show(2); });
        chip(pr,"District only",v->{ presenceMode="district"; store.kvSet("presence","district"); show(2); });
        chip(pr,"Hide me",v->{ presenceMode="hide"; store.kvSet("presence","hide"); show(2); });
        btn(pc,"📍 Check my para by GPS",v->gpsPara(pc));
        LinearLayout dc=card("Serial diagram","1 You → 2 Smart courier brain → 3 Battery duty rotation → 4 Universal bridge → 5 Offline mesh / online relay → 6 Friend's house");
    }
    void gpsPara(LinearLayout parent){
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

    // ---------- 4 PARA HELP (8) ----------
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
            toast("Lost alert travelling para-first"); show(1);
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
            toast("Posted"); show(3);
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
            lite=!lite; store.kvSet("lite",lite?"1":"0"); toast(lite?"Lite on":"Lite off"); show(3);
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
        toast(what+" reported for "+homePara); show(3);
    }
    // ---------- 5 FUTURE WORLD (10) ----------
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
        } else if(name.contains("Mesh")){ show(2); }
        else if(name.contains("BdSL")){
            c.addView(tv("Model output (labelled demo): sign recognised as “ধন্যবাদ” (thank you).",13,TXT,false));
        } else if(name.contains("Road")){ show(1); }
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

    // ---------- 6 PLACES ----------
    void placesScreen(){
        header("Places — whole Bangladesh",
            "8 divisions · 64 districts · "+places.upazilaCount()+" upazilas · "
            +places.unionCount()+" unions/wards · para search (partial, add yours).");
        LinearLayout sc=card("Search any place",null);
        EditText q=input(sc,"Type: Nataipara, Chalopara, Kalitola, Mirpur, Gangni…");
        LinearLayout results=new LinearLayout(this); results.setOrientation(LinearLayout.VERTICAL);
        sc.addView(results);
        btn(sc,"Search",v->{
            results.removeAllViews();
            List<String> hits=places.search(q.getText().toString(),30);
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
            chip(dcur,d.name,v->{ homeDistrict=d.name; store.kvSet("district",d.name);
                List<String> ps=places.paras.get(d.name);
                if(ps!=null&&!ps.isEmpty()){ homePara=ps.get(0); store.kvSet("para",homePara); }
                fetchWeather(); toast("Home district: "+d.name); show(5); });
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
    void setHomeFromHit(String hit){
        String[] parts=hit.split(" › ");
        for(Places.District d:places.districts)
            for(String part:parts) if(part.equals(d.name)){ homeDistrict=d.name; store.kvSet("district",d.name); }
        String last=parts[parts.length-1].replace(" (para)","");
        homePara=last; store.kvSet("para",last); fetchWeather();
        toast("Home: "+homePara+", "+homeDistrict); show(0);
    }
    // ---------- 7 ME ----------
    void me(){
        header("Me","Version "+VERSION+" · honest limits inside");
        LinearLayout c=card(myName+" "+myId,homePara+", "+homeDistrict+" · presence: "+presenceMode);
        EditText nm=input(c,"Your name"); nm.setText(myName);
        btn(c,"Save name",v->{ myName=nm.getText().toString().trim();
            if(myName.isEmpty()) myName="Shahriar"; store.kvSet("name",myName); show(6); });
        LinearLayout uc=card("Update","Big update box appears here and on launch when a new version is out.");
        btn(uc,"Check for update",v->checkUpdate(true));
        LinearLayout hc=card("Honest limits",
            "• Browser demo was a model; this is the real Android app.\n"
            +"• BLE mesh + relay are real code, but multi-phone field test is still needed.\n"
            +"• Para/village list is partial — add yours; upazila level is complete.\n"
            +"• Silent Bangla / BdSL / Bazaar weight are model estimates, labelled.\n"
            +"• Premium/working verdict is yours on your iQOO Neo10.");
        LinearLayout cc=card("Changelog",Logic.CHANGELOG[0]);
    }
    void checkUpdate(boolean manual){
        Net.latestRelease(r->runOnUiThread(()->{
            if(r==null){ if(manual) toast("Update check failed — no internet or no release yet"); return; }
            String[] p=r.split("\\|",3);
            String tag=p[0].replace("v",""), apk=p.length>1?p[1]:"", body=p.length>2?p[2]:"";
            if(tag.compareTo(VERSION)>0&&!apk.isEmpty()){
                new AlertDialog.Builder(this)
                    .setTitle("⬆ Update available: v"+tag)
                    .setMessage(body+"\n\nOne tap downloads and installs. Your data stays.")
                    .setPositiveButton("Download & install",(d,w)->downloadUpdate(apk))
                    .setNegativeButton("Later",null).show();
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
    protected void onDestroy(){ if(tts!=null) tts.shutdown(); super.onDestroy(); }
}
