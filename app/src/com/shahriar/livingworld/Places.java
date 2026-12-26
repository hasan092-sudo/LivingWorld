package com.shahriar.livingworld;
import android.content.Context;
import java.io.*;
import java.util.*;

/** Whole Bangladesh, maximum real coverage, no invented names:
 *  8 divisions, 64 districts, 497 upazilas, 4,541 unions/wards
 *  (nuhil/bangladesh-geocode, BBS via UN OCHA) + 102,439 BBS villages/mauzas
 *  with Bangla names (BBS list via github.com/IamLazy007/bdvillages)
 *  + 26,647 areas/paras/localities from GeoNames (CC BY 4.0) and
 *  OpenStreetMap place nodes (OpenStreetMap contributors, ODbL),
 *  deduplicated against villages. Para coverage is still partial
 *  (not every para is in any open dataset) — labelled in UI, add-my-area. */
public class Places {
    public static class District{ public String division,name; public double lat,lon; }
    public final List<District> districts=new ArrayList<>();
    public final Map<String,List<String>> upazilas=new HashMap<>();
    public final Map<String,List<String>> unions=new HashMap<>(); // district|upazila -> unions
    public final Map<String,List<String>> paras=new HashMap<>();  // district -> curated paras
    // village/area rows: [district, upazila, union, name, bangla, type, searchLower]
    public final List<String[]> places=new ArrayList<>();
    public final Map<String,int[]> districtCounts=new HashMap<>(); // [villages, areas]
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
                else if(p[0].equals("V")&&p.length>=6) addPlace(p[1],p[2],p[3],p[4],p[5],"village",0);
                else if(p[0].equals("A")&&p.length>=6) addPlace(p[1],p[2],"",p[3],p[4],p[5],1);
            }
            r.close();
        }catch(Exception ignored){}
        seedParas();
    }
    private void addPlace(String dist,String up,String union,String name,String bn,String type,int kind){
        places.add(new String[]{dist,up,union,name,bn,type,
            (name+" "+bn).toLowerCase(Locale.ROOT)});
        int[] cnt=districtCounts.get(dist);
        if(cnt==null){ cnt=new int[2]; districtCounts.put(dist,cnt); }
        cnt[kind]++;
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
    /** Partial search, English or Bangla. Prefix matches first.
     *  Returns "District › Upazila › Union › Name (type) · Bangla". */
    public List<String> search(String q,int limit){
        q=q.trim().toLowerCase(Locale.ROOT); List<String> out=new ArrayList<>();
        if(q.isEmpty()) return out;
        for(District d:districts) if(d.name.toLowerCase(Locale.ROOT).contains(q))
            out.add(d.division+" › "+d.name);
        for(Map.Entry<String,List<String>> e:upazilas.entrySet())
            for(String u:e.getValue()) if(u.toLowerCase(Locale.ROOT).contains(q))
                out.add(e.getKey()+" › "+u+" (upazila)");
        List<String> prefix=new ArrayList<>(), contains=new ArrayList<>();
        for(String[] p:places){
            if(p[3].toLowerCase(Locale.ROOT).startsWith(q)||p[6].startsWith(q)){
                if(prefix.size()<limit) prefix.add(format(p));
            }else if(p[6].contains(q)){
                if(contains.size()<limit) contains.add(format(p));
            }
            if(prefix.size()>=limit&&contains.size()>=limit) break;
        }
        out.addAll(prefix); out.addAll(contains);
        for(Map.Entry<String,List<String>> e:paras.entrySet())
            for(String p:e.getValue()) if(p.toLowerCase(Locale.ROOT).contains(q))
                out.add(e.getKey()+" › "+p+" (para)");
        for(Map.Entry<String,List<String>> e:unions.entrySet()){
            if(out.size()>=limit) break;
            for(String u:e.getValue()) if(u.toLowerCase(Locale.ROOT).contains(q)){
                out.add(e.getKey().replace("|"," › ")+" › "+u+" (union)");
                if(out.size()>=limit) break; }
        }
        return out.size()>limit?new ArrayList<>(out.subList(0,limit)):out;
    }
    public String format(String[] p){
        StringBuilder b=new StringBuilder(p[0]);
        if(!p[1].isEmpty()) b.append(" › ").append(p[1]);
        if(!p[2].isEmpty()) b.append(" › ").append(p[2]);
        b.append(" › ").append(p[3]).append(" (").append(p[5]).append(")");
        if(!p[4].isEmpty()) b.append(" · ").append(p[4]);
        return b.toString();
    }
    public Map<String,Integer> upazilaCounts(String district){
        Map<String,Integer> m=new TreeMap<>();
        for(String[] p:places) if(p[0].equals(district)&&!p[1].isEmpty())
            m.merge(p[1],1,Integer::sum);
        return m;
    }
    public List<String> browse(String district,String upazila,int limit){
        List<String> out=new ArrayList<>();
        for(String[] p:places){
            if(!p[0].equals(district)) continue;
            if(upazila!=null&&!p[1].equalsIgnoreCase(upazila)) continue;
            out.add(format(p)); if(out.size()>=limit) break;
        }
        return out;
    }
    public int upazilaCount(){ int n=0; for(List<String> l:upazilas.values()) n+=l.size(); return n; }
    public int unionCount(){ int n=0; for(List<String> l:unions.values()) n+=l.size(); return n; }
    public int villageCount(){ int n=0; for(int[] c:districtCounts.values()) n+=c[0]; return n; }
    public int areaCount(){ int n=0; for(int[] c:districtCounts.values()) n+=c[1]; return n; }
}
