package com.shahriar.livingworld;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import java.util.*;

/** No central database: signed packets live in SQLite on this phone only. */
public class Store extends SQLiteOpenHelper {
    public Store(Context c){ super(c,"livingworld.db",null,1); }
    public void onCreate(SQLiteDatabase db){
        db.execSQL("CREATE TABLE packets(id TEXT PRIMARY KEY,type TEXT,para TEXT,district TEXT,"
          +"title TEXT,body TEXT,sender TEXT,created INTEGER,ttl INTEGER,state TEXT,"
          +"confirms INTEGER,denies INTEGER,mkey TEXT,sig TEXT)");
        db.execSQL("CREATE TABLE kv(k TEXT PRIMARY KEY,v TEXT)");
    }
    public void onUpgrade(SQLiteDatabase db,int o,int n){}
    public static class Pkt{
        public String id,type,para,district,title,body,sender,state,mkey,sig;
        public long created,ttl; public int confirms,denies;
    }
    public synchronized Pkt add(String type,String para,String district,String title,String body,
                                String sender,String state){
        long now=System.currentTimeMillis();
        String mkey=Logic.mergeKey(type,para,title+" "+body);
        SQLiteDatabase db=getWritableDatabase();
        Cursor c=db.rawQuery("SELECT id,confirms FROM packets WHERE mkey=?",new String[]{mkey});
        if(c.moveToFirst()){ // duplicate merges into one node, count rises
            String id=c.getString(0); int cf=c.getInt(1)+1; c.close();
            db.execSQL("UPDATE packets SET confirms=?,created=? WHERE id=?",
                new Object[]{cf,now,id});
            return get(id);
        }
        c.close();
        Pkt p=new Pkt(); p.id=Logic.sha(sender+now+title).substring(0,16);
        p.type=type;p.para=para;p.district=district;p.title=title;p.body=body;
        p.sender=sender;p.created=now;p.ttl=48L*3600*1000;p.state=state;p.mkey=mkey;
        p.sig=Logic.sha(p.id+sender+title).substring(0,16);
        ContentValues v=new ContentValues();
        v.put("id",p.id);v.put("type",type);v.put("para",para);v.put("district",district);
        v.put("title",title);v.put("body",body);v.put("sender",sender);v.put("created",now);
        v.put("ttl",p.ttl);v.put("state",state);v.put("confirms",0);v.put("denies",0);
        v.put("mkey",mkey);v.put("sig",p.sig);
        db.insert("packets",null,v); return p;
    }
    public Pkt get(String id){
        Cursor c=getReadableDatabase().rawQuery("SELECT * FROM packets WHERE id=?",new String[]{id});
        Pkt p=c.moveToFirst()?row(c):null; c.close(); return p;
    }
    private Pkt row(Cursor c){ Pkt p=new Pkt();
        p.id=c.getString(0);p.type=c.getString(1);p.para=c.getString(2);p.district=c.getString(3);
        p.title=c.getString(4);p.body=c.getString(5);p.sender=c.getString(6);
        p.created=c.getLong(7);p.ttl=c.getLong(8);p.state=c.getString(9);
        p.confirms=c.getInt(10);p.denies=c.getInt(11);p.mkey=c.getString(12);p.sig=c.getString(13);
        return p; }
    public List<Pkt> list(String typeOrNull){
        prune();
        String q="SELECT * FROM packets"+(typeOrNull==null?"":" WHERE type=?")
                +" ORDER BY created DESC LIMIT 200";
        Cursor c=typeOrNull==null?getReadableDatabase().rawQuery(q,null)
                                 :getReadableDatabase().rawQuery(q,new String[]{typeOrNull});
        List<Pkt> out=new ArrayList<>(); while(c.moveToNext()) out.add(row(c)); c.close(); return out;
    }
    public void vote(String id,boolean confirm){
        getWritableDatabase().execSQL("UPDATE packets SET "+(confirm?"confirms=confirms+1":"denies=denies+1")
            +" WHERE id=?",new Object[]{id});
    }
    public void setState(String id,String state){
        getWritableDatabase().execSQL("UPDATE packets SET state=? WHERE id=?",new Object[]{state,id});
    }
    public int prune(){
        return getWritableDatabase().delete("packets","created+ttl<?",
            new String[]{String.valueOf(System.currentTimeMillis())});
    }
    public String kv(String k,String def){
        Cursor c=getReadableDatabase().rawQuery("SELECT v FROM kv WHERE k=?",new String[]{k});
        String v=c.moveToFirst()?c.getString(0):def; c.close(); return v;
    }
    public void kvSet(String k,String v){
        ContentValues cv=new ContentValues(); cv.put("k",k); cv.put("v",v);
        getWritableDatabase().insertWithOnConflict("kv",null,cv,SQLiteDatabase.CONFLICT_REPLACE);
    }
}
