package com.shahriar.livingworld;
import java.security.MessageDigest;
import java.util.*;

public class Logic {
    public static final String VERSION = "1.1.1";
    public static final String[] CHANGELOG = {
        "v1.1.1 — Maximum areas: 102,439 BBS villages/mauzas with Bangla names "
        + "and 26,647 areas/paras/localities (GeoNames + OpenStreetMap) across all "
        + "64 districts, deduplicated, no invented names. Browse division → district "
        + "→ upazila → village with counts at every level; search partial English or "
        + "Bangla with full locality path. Para level still partial — add-my-area stays.",
        "v1.1.0 — Accepted Living World look in the real app: preview dusk/sunny/rain "
        + "scenes by real time and weather, large distinct walking people with avatar "
        + "name chips, premium glass everywhere, cinematic logo-free Online/Offline "
        + "switch, native-refresh animation with honest FPS meter and adaptive quality. "
        + "Plus Liquid UI (Bangla/English intent, context blocks, undo, ordinary menu "
        + "always one tap away, confirmation before sending) and Life Guardian (your "
        + "routine, notifications held during focus with Bengali summary, emergency "
        + "always through, originals never deleted, data/battery forecast, morning "
        + "brief, large text and voice). All previous features kept.",
        "v1.0.0 — First real Android app: Living World + Future World together. "
        + "Whole Bangladesh (64 districts, 497 upazilas, 4,541 unions/wards, para search), "
        + "no-database signed packets on the phone, BLE mesh + online relay auto-route, "
        + "Report Centre, Para Help (blood, lost, power/water, medicine, work/fare, "
        + "identity recovery, lite mode, voice) and 10 Future World modules."
    };
    public static String sha(String s){
        try{ MessageDigest d=MessageDigest.getInstance("SHA-256");
            byte[] h=d.digest(s.getBytes("UTF-8")); StringBuilder b=new StringBuilder();
            for(byte x:h) b.append(String.format("%02x",x)); return b.toString();
        }catch(Exception e){ return Integer.toHexString(s.hashCode()); }
    }
    public static String shortId(String seed){ return "#"+sha(seed).substring(0,6).toUpperCase(); }
    /** Rickshaw fair-fare estimate range (taka). Model estimate, labelled in UI. */
    public static int[] fareRange(double km){
        if(km<=0) km=0.5;
        int low=(int)Math.round(20+km*22), high=(int)Math.round(30+km*32);
        low=(low/10)*10; high=((high+9)/10)*10; if(high<=low) high=low+20;
        return new int[]{low,high};
    }
    public static String ago(long then,long now){
        long s=Math.max(0,(now-then)/1000);
        if(s<60) return "just now"; if(s<3600) return (s/60)+"m ago";
        if(s<86400) return (s/3600)+"h ago"; return (s/86400)+"d ago";
    }
    public static final String[] WORDS = ("river mango cloud bridge lantern harvest moonlight "
      +"bamboo monsoon paddy rickshaw bazaar jasmine copper silver garden thunder "
      +"village harbour meadow crystal amber velvet horizon monsoon2 delta lotus "
      +"peacock saffron timber willow orchard beacon cinder falcon glacier harbor2 "
      +"indigo juniper kettle lagoon marble nectar onyx prairie quartz raven saddle "
      +"tundra umbrella violet walnut yellow zephyr anchor breeze cedar dolphin ember "
      +"fjord garnet hazel island jasper krill linden magnet nutmeg opal pepper").split(" ");
    public static String newPhrase(){
        Random r=new Random(); StringBuilder b=new StringBuilder();
        for(int i=0;i<12;i++){ if(i>0)b.append(' '); b.append(WORDS[r.nextInt(WORDS.length)]); }
        return b.toString();
    }
    /** Duplicate reports merge: same type+para+normalised text within window. */
    public static String mergeKey(String type,String para,String text){
        return sha(type+"|"+para.toLowerCase()+"|"+text.trim().toLowerCase().replaceAll("\\s+"," ")).substring(0,16);
    }
    public static boolean expired(long created,long ttlMs,long now){ return now-created>ttlMs; }
    public static String routeChoice(boolean online,boolean blePeers){
        if(online) return "Online relay (fastest)";
        if(blePeers) return "Bluetooth mesh courier";
        return "Queued on phone — sends when a path appears";
    }

    /** Numeric version compare (1.10.0 > 1.9.0). Returns >0 if a is newer. */
    public static int compareVersion(String a,String b){
        String[] x=a.replace("v","").split("\\."), y=b.replace("v","").split("\\.");
        for(int i=0;i<Math.max(x.length,y.length);i++){
            int xi=i<x.length?parseIntSafe(x[i]):0, yi=i<y.length?parseIntSafe(y[i]):0;
            if(xi!=yi) return xi-yi;
        }
        return 0;
    }
    static int parseIntSafe(String s){ try{ return Integer.parseInt(s.trim()); }catch(Exception e){ return 0; } }
    /** Scene by real clock + weather: rain wins, then dusk/night, else sunny. */
    public static String sceneFor(int hour,boolean raining){
        if(raining) return "rain";
        if(hour<6||hour>=17) return "dusk";
        return "sunny";
    }
    /** Focus window in minutes-of-day; supports overnight (22:00-06:00). */
    public static boolean inFocus(int nowMin,int startMin,int endMin){
        if(startMin==endMin) return false;
        if(startMin<endMin) return nowMin>=startMin&&nowMin<endMin;
        return nowMin>=startMin||nowMin<endMin;
    }
    /** Emergency exceptions always come through Guardian holding. */
    public static boolean isEmergency(String text,String exceptionsCsv){
        if(text==null) return false;
        String t=text.toLowerCase();
        String[] kw={"urgent","emergency","sos","জরুরি","বিপদ","hospital","হাসপাতাল","accident","দুর্ঘটনা"};
        for(String k:kw) if(t.contains(k)) return true;
        if(exceptionsCsv!=null) for(String e:exceptionsCsv.split(",")){
            e=e.trim().toLowerCase(); if(!e.isEmpty()&&t.contains(e)) return true;
        }
        return false;
    }
    /** Liquid intent: returns action key, or "unknown"/"ambiguous:a,b".
        Never fakes understanding — caller shows choices when unsure. */
    public static String parseIntent(String raw){
        if(raw==null) return "unknown";
        String t=" "+raw.toLowerCase().trim()+" ";
        if(t.trim().isEmpty()) return "unknown";
        String[][] rules={
          {"sos","sos","বিপদ","emergency","help me","বাঁচাও","bachao"},
          {"blood","blood","রক্ত","rokto","donor"},
          {"send","send","পাঠাও","pathao","message","মেসেজ","খাম","kham","envelope","চিঠি"},
          {"report","report","রিপোর্ট","বন্যা","flood","রাস্তা বন্ধ","road blocked","hazard"},
          {"weather","weather","আবহাওয়া","বৃষ্টি","brishti","rain","রোদ","temperature"},
          {"places","place","জায়গা","পাড়া","para","district","জেলা","bogura","বগুড়া","area"},
          {"offline","offline","অফলাইন","mesh","bluetooth","courier"},
          {"online","online","অনলাইন","internet","ইন্টারনেট"},
          {"fare","fare","ভাড়া","rickshaw","রিকশা","vara"},
          {"medicine","medicine","ওষুধ","oshudh","pharmacy","ফার্মেসি"},
          {"guardian","guardian","routine","রুটিন","পড়া","study","focus","notification","নোটিফিকেশন","ঘুম","sleep"},
          {"queue","queue","token","টোকেন","সিরিয়াল"},
          {"future","future","bazaar","বাজার","x-ray","bus","বাস"},
          {"update","update","আপডেট","version"},
          {"lite","lite","battery saver","হালকা"},
          {"voice","voice","কণ্ঠ","speak","বলো","শোনাও"},
          {"world","world","দুনিয়া","home","বাড়ি"},
        };
        java.util.List<String> hits=new java.util.ArrayList<>();
        for(String[] r:rules) for(int i=1;i<r.length;i++)
            if(t.contains(r[i])){ hits.add(r[0]); break; }
        if(hits.isEmpty()) return "unknown";
        if(hits.size()==1) return hits.get(0);
        // sos/blood always win alone (safety first)
        if(hits.contains("sos")) return "sos";
        if(hits.contains("blood")&&hits.size()==2&&hits.contains("send")) return "blood";
        return "ambiguous:"+String.join(",",hits);
    }
    /** Bengali Guardian summary. Originals stay untouched; this is only a digest. */
    public static String guardianSummary(int total,int urgent,int apps){
        if(total==0) return "কোনো নোটিফিকেশন জমেনি। সব শান্ত।";
        return "মোট "+total+"টা নোটিফিকেশন জমেছে, "+apps+"টা অ্যাপ থেকে। "
             + (urgent>0?urgent+"টা জরুরি ছিল — সেগুলো আটকানো হয়নি, সরাসরি এসেছে।"
                        :"জরুরি কিছু ছিল না।")
             + " আসল নোটিফিকেশনগুলো মুছে ফেলা হয়নি।";
    }
    /** Battery hours-left estimate from drain %/hour; -1 when unknown. */
    public static double batteryHoursLeft(int levelPct,double drainPerHour){
        if(levelPct<0||drainPerHour<=0.05) return -1;
        return levelPct/drainPerHour;
    }
    /** Data days-left from remaining MB and MB/day; -1 when unknown. */
    public static double dataDaysLeft(double remainingMb,double mbPerDay){
        if(remainingMb<0||mbPerDay<=0.5) return -1;
        return remainingMb/mbPerDay;
    }
}
