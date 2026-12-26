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
        ok(Logic.compareVersion("1.10.0","1.9.0")>0,"version numeric 1.10>1.9");
        ok(Logic.compareVersion("v1.1.0","1.1.0")==0,"version equal");
        ok(Logic.compareVersion("1.0.0","1.1.0")<0,"version older");
        ok(Logic.sceneFor(10,false).equals("sunny"),"scene sunny");
        ok(Logic.sceneFor(19,false).equals("dusk"),"scene dusk");
        ok(Logic.sceneFor(10,true).equals("rain"),"scene rain wins");
        ok(Logic.inFocus(20*60,19*60,21*60),"focus inside");
        ok(!Logic.inFocus(12*60,19*60,21*60),"focus outside");
        ok(Logic.inFocus(23*60,22*60,6*60)&&Logic.inFocus(5*60,22*60,6*60),"focus overnight");
        ok(!Logic.inFocus(12*60,22*60,6*60),"focus overnight outside");
        ok(Logic.isEmergency("URGENT call",""),"emergency urgent");
        ok(Logic.isEmergency("Ammu calling","Ammu, Abbu"),"emergency exception name");
        ok(!Logic.isEmergency("sale offer today","Ammu"),"non emergency held");
        ok(Logic.parseIntent("বন্ধুকে খাম পাঠাও").equals("send"),"intent bangla send");
        ok(Logic.parseIntent("রক্ত লাগবে").equals("blood"),"intent blood");
        ok(Logic.parseIntent("আবহাওয়া কেমন").equals("weather"),"intent weather");
        ok(Logic.parseIntent("xyzzy plugh").equals("unknown"),"intent unknown honest");
        ok(Logic.parseIntent("send report").startsWith("ambiguous:"),"intent ambiguous asks");
        ok(Logic.parseIntent("SOS বিপদ").equals("sos"),"intent sos wins");
        ok(Logic.guardianSummary(0,0,0).contains("শান্ত"),"summary empty bangla");
        ok(Logic.guardianSummary(5,1,3).contains("5"),"summary counts");
        ok(Logic.batteryHoursLeft(50,5)==10.0,"battery forecast");
        ok(Logic.batteryHoursLeft(50,0)==-1,"battery unknown honest");
        ok(Logic.dataDaysLeft(1000,100)==10.0,"data forecast");
        System.out.println("LogicTest: "+pass+" passed, "+fail+" failed");
        if(fail>0) System.exit(1);
    }
}
