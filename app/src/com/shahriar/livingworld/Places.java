package com.shahriar.livingworld;
import android.content.Context;
import java.io.*;
import java.util.*;

/** Whole Bangladesh: 8 divisions, 64 districts, 497 upazilas, 4,541 unions/wards
 *  (nuhil/bangladesh-geocode, BBS via UN OCHA) + para layer (curated town paras,
 *  partial — labelled in UI — plus add-my-area). */
public class Places {
    public static class District{ public String division,name; public double lat,lon; }
    public final List<District> districts=new ArrayList<>();
    public final Map<String,List<String>> upazilas=new HashMap<>();
    public final Map<String,List<String>> unions=new HashMap<>(); // district|upazila -> unions
    public final Map<String,List<String>> paras=new HashMap<>();  // district -> paras
    private static Places inst;
    public static Places get(Context c){
        if(inst==null){ inst=new Places(); inst.load(c); } return inst;
    }
    private void load(Context c){
        try{
            BufferedReader r=new BufferedReader(new InputStreamReader(
                c.getAssets().open("places.txt"),"UTF-8"));
            String line;
            while((line=r.readLine())!=null){
                String[] p=line.split("\\|",-1);
                if(p[0].equals("D")){ District d=new District(); d.division=p[1]; d.name=p[2];
                    d.lat=Double.parseDouble(p[3]); d.lon=Double.parseDouble(p[4]); districts.add(d); }
                else if(p[0].equals("U")) add(upazilas,p[1],p[2]);
                else if(p[0].equals("N")) add(unions,p[1]+"|"+p[2],p[3]);
            }
            r.close();
        }catch(Exception ignored){}
        seedParas();
    }
    private void add(Map<String,List<String>> m,String k,String v){
        List<String> l=m.get(k); if(l==null){ l=new ArrayList<>(); m.put(k,l);} l.add(v);
    }
    private void seedParas(){
        String[][] seed={
          {"Bogura","Nataipara,Chalopara,Chelopara,Kalitola,Kalitala,Mokamtala,Jaleshwaritala,Satmatha,Thanthania,Sutrapur,Fuldighi,Badurtola,Khandar,Matidali,Charmatha,Borogola,Katnarpara,Seujgari,Malatinagar,Uposhohor,Chaksutrapur,Erulia,Gokul,Sabgram"},
          {"Dhaka","Mirpur,Uttara,Dhanmondi,Mohammadpur,Gulshan,Banani,Baridhara,Badda,Rampura,Khilgaon,Motijheel,Paltan,Shahbagh,Azimpur,Lalbagh,Jatrabari,Demra,Pallabi,Kafrul,Tejgaon,Mohakhali,Karwan Bazar,Farmgate,Shyamoli,Adabor,Hazaribagh,Kamrangirchar,Old Dhaka,Wari,Gendaria"},
          {"Barishal","Nathullabad,Rupatali,Sadar Road,Band Road,Chowmatha,Notun Bazar,Amtala,Kashipur,Sagardi,Alekanda,Charmonai"},
          {"Chattogram","Agrabad,Halishahar,Pahartali,Khulshi,Nasirabad,GEC,Chawkbazar,Andarkilla,Kotwali,Bakalia,Patenga,Karnaphuli"},
          {"Khulna","Sonadanga,Khulna Sadar,Daulatpur,Khalishpur,Boyra,Rupsha,Labanchara"},
          {"Rajshahi","Shaheb Bazar,Boalia,Motihar,Rajpara,Shiroil,Uposhohor,Padma Garden"},
          {"Sylhet","Zindabazar,Ambarkhana,Shibganj,Subidbazar,Akhalia,Tilagor,Upashahar"},
          {"Rangpur","Jahaj Company,Modern Mor,Medical Mor,Dhap,Shapla Chattar,Station Road"},
          {"Mymensingh","Ganginarpar,Charpara,Maskanda,Shambhuganj,Town Hall"},
          {"Cumilla","Kandirpar,Tomsom Bridge,Jhawtala,Bagichagaon,Chawkbazar"},
          {"Narayanganj","Chashara,Shibu Market,Fatullah,Bandar,Port"},
          {"Gazipur","Chowrasta,Joydebpur,Tongi,Board Bazar,Konabari"},
        };
        for(String[] s:seed) for(String p:s[1].split(",")) add(paras,s[0],p);
    }
    public District district(String name){
        for(District d:districts) if(d.name.equals(name)) return d;
        return districts.isEmpty()?null:districts.get(0);
    }
    /** Search any district/upazila/union/para. Returns "District › Upazila › Place". */
    public List<String> search(String q,int limit){
        q=q.trim().toLowerCase(); List<String> out=new ArrayList<>();
        if(q.isEmpty()) return out;
        for(District d:districts) if(d.name.toLowerCase().contains(q))
            out.add(d.division+" › "+d.name);
        for(Map.Entry<String,List<String>> e:upazilas.entrySet())
            for(String u:e.getValue()) if(u.toLowerCase().contains(q))
                out.add(e.getKey()+" › "+u);
        for(Map.Entry<String,List<String>> e:paras.entrySet())
            for(String p:e.getValue()) if(p.toLowerCase().contains(q))
                out.add(e.getKey()+" › "+p+" (para)");
        for(Map.Entry<String,List<String>> e:unions.entrySet()){
            if(out.size()>=limit) break;
            for(String u:e.getValue()) if(u.toLowerCase().contains(q)){
                out.add(e.getKey().replace("|"," › ")+" › "+u); if(out.size()>=limit) break; }
        }
        return out.size()>limit?out.subList(0,limit):out;
    }
    public int upazilaCount(){ int n=0; for(List<String> l:upazilas.values()) n+=l.size(); return n; }
    public int unionCount(){ int n=0; for(List<String> l:unions.values()) n+=l.size(); return n; }
}
