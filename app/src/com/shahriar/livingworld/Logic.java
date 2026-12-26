package com.shahriar.livingworld;
import java.security.MessageDigest;
import java.util.*;

public class Logic {
    public static final String VERSION = "1.0.0";
    public static final String[] CHANGELOG = {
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
}
