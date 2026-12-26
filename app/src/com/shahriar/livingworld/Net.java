package com.shahriar.livingworld;
import android.content.Context;
import android.net.*;
import java.io.*;
import java.net.*;
import org.json.*;

/** Online paths: real weather (Open-Meteo), free public relay (ntfy.sh topics,
 *  no own server/database), GitHub release update check. */
public class Net {
    public static boolean online(Context c){
        ConnectivityManager cm=(ConnectivityManager)c.getSystemService(Context.CONNECTIVITY_SERVICE);
        Network n=cm.getActiveNetwork(); if(n==null) return false;
        NetworkCapabilities cap=cm.getNetworkCapabilities(n);
        return cap!=null&&cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }
    private static String get(String url) throws Exception{
        HttpURLConnection h=(HttpURLConnection)new URL(url).openConnection();
        h.setConnectTimeout(8000); h.setReadTimeout(8000);
        h.setRequestProperty("User-Agent","LivingWorld/"+Logic.VERSION);
        BufferedReader r=new BufferedReader(new InputStreamReader(h.getInputStream(),"UTF-8"));
        StringBuilder b=new StringBuilder(); String l;
        while((l=r.readLine())!=null) b.append(l); r.close(); return b.toString();
    }
    public interface Cb{ void done(String result); }
    public static void weather(double lat,double lon,Cb cb){
        new Thread(()->{
            try{
                String s=get("https://api.open-meteo.com/v1/forecast?latitude="+lat+"&longitude="+lon
                    +"&current=temperature_2m,weather_code,wind_speed_10m&timezone=Asia%2FDhaka");
                JSONObject cur=new JSONObject(s).getJSONObject("current");
                int code=cur.getInt("weather_code");
                String cond=code==0?"Clear sky":code<=3?"Partly cloudy":code<=48?"Fog"
                    :code<=67?"Rain":code<=77?"Snow":code<=82?"Rain showers":"Thunderstorm";
                cb.done(cond+" · "+Math.round(cur.getDouble("temperature_2m"))+"°C · wind "
                    +Math.round(cur.getDouble("wind_speed_10m"))+" km/h (live, Open-Meteo)");
            }catch(Exception e){ cb.done(null); }
        }).start();
    }
    /** Publish a packet to a free public relay topic. Returns via callback. */
    public static void relayPublish(String topic,String payload,Cb cb){
        new Thread(()->{
            try{
                HttpURLConnection h=(HttpURLConnection)new URL("https://ntfy.sh/"+topic).openConnection();
                h.setRequestMethod("POST"); h.setDoOutput(true);
                h.setConnectTimeout(8000); h.setReadTimeout(8000);
                h.getOutputStream().write(payload.getBytes("UTF-8"));
                cb.done(h.getResponseCode()<300?"delivered":"queued");
            }catch(Exception e){ cb.done("queued"); }
        }).start();
    }
    public static void latestRelease(Cb cb){
        new Thread(()->{
            try{
                String s=get("https://api.github.com/repos/hasan092-sudo/LivingWorld/releases/latest");
                JSONObject o=new JSONObject(s);
                String tag=o.optString("tag_name",""), body=o.optString("body","");
                String apk="";
                JSONArray a=o.optJSONArray("assets");
                if(a!=null) for(int i=0;i<a.length();i++){
                    JSONObject x=a.getJSONObject(i);
                    if(x.optString("name").endsWith(".apk")) apk=x.optString("browser_download_url");
                }
                cb.done(tag+"|"+apk+"|"+body);
            }catch(Exception e){ cb.done(null); }
        }).start();
    }
    public static boolean download(String url,File out){
        try{
            HttpURLConnection h=(HttpURLConnection)new URL(url).openConnection();
            h.setConnectTimeout(15000); h.setReadTimeout(60000);
            InputStream in=h.getInputStream(); FileOutputStream fo=new FileOutputStream(out);
            byte[] buf=new byte[16384]; int n;
            while((n=in.read(buf))>0) fo.write(buf,0,n);
            fo.close(); in.close(); return out.length()>100000;
        }catch(Exception e){ return false; }
    }
}
