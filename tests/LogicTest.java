import com.shahriar.livingworld.Logic;
public class LogicTest {
    static int pass=0, fail=0;
    static void ok(boolean c,String name){ if(c){pass++;} else {fail++; System.out.println("FAIL "+name);} }
    public static void main(String[] a){
        int[] f=Logic.fareRange(3.5); ok(f[0]>=80&&f[1]>f[0],"fare range "+f[0]+"-"+f[1]);
        ok(Logic.mergeKey("report","Nataipara","Water on road")
          .equals(Logic.mergeKey("report","nataipara"," water  on road ")),"merge duplicate");
        ok(!Logic.mergeKey("report","Nataipara","a").equals(Logic.mergeKey("report","Kalitola","a")),"merge para differs");
        ok(Logic.expired(0,1000,2000)&&!Logic.expired(0,1000,500),"expiry");
        ok(Logic.routeChoice(true,false).contains("Online"),"route online");
        ok(Logic.routeChoice(false,true).contains("Bluetooth"),"route ble");
        ok(Logic.routeChoice(false,false).contains("Queued"),"route queued honest");
        ok(Logic.newPhrase().split(" ").length==12,"phrase 12 words");
        ok(Logic.shortId("x").startsWith("#"),"short id");
        ok(Logic.ago(0,12*60000).equals("12m ago"),"ago");
        System.out.println("LogicTest: "+pass+" passed, "+fail+" failed");
        if(fail>0) System.exit(1);
    }
}
