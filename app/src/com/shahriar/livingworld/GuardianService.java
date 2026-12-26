package com.shahriar.livingworld;
import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.Calendar;

/** Life Guardian notification holding.
 *  During the user's own focus routine, non-emergency notifications are
 *  snoozed (Android returns the ORIGINAL automatically when the snooze
 *  ends — nothing is deleted or hidden permanently) and a copy is kept
 *  on-phone for the Bengali summary. Emergency exceptions and calls/alarms
 *  always come through. All data stays on this phone. */
public class GuardianService extends NotificationListenerService {
    public void onNotificationPosted(StatusBarNotification sbn){
        try{
            if(sbn.getPackageName().equals(getPackageName())) return;
            Store store=new Store(this);
            if(!store.kv("guardianOn","0").equals("1")) return;
            int start=Logic.parseIntSafe(store.kv("focusStart","1140")); // 19:00
            int end=Logic.parseIntSafe(store.kv("focusEnd","1260"));     // 21:00
            Calendar c=Calendar.getInstance();
            int now=c.get(Calendar.HOUR_OF_DAY)*60+c.get(Calendar.MINUTE);
            if(!Logic.inFocus(now,start,end)) return;
            Notification n=sbn.getNotification();
            Bundle ex=n.extras;
            String title=ex.getCharSequence(Notification.EXTRA_TITLE)==null?""
                :ex.getCharSequence(Notification.EXTRA_TITLE).toString();
            String text=ex.getCharSequence(Notification.EXTRA_TEXT)==null?""
                :ex.getCharSequence(Notification.EXTRA_TEXT).toString();
            String app=sbn.getPackageName();
            boolean callOrAlarm=Notification.CATEGORY_CALL.equals(n.category)
                ||Notification.CATEGORY_ALARM.equals(n.category);
            boolean urgent=callOrAlarm
                ||Logic.isEmergency(title+" "+text,store.kv("exceptions",""));
            store.add("notif","", "",(urgent?"URGENT · ":"")+app+" · "+title,
                text,"guardian",urgent?"delivered":"held");
            if(!urgent){
                int minsLeft=end>now?end-now:(1440-now)+end;
                long snoozeMs=Math.min(Math.max(minsLeft,1),12*60)*60000L;
                snoozeNotification(sbn.getKey(),snoozeMs); // original returns itself
            }
        }catch(Exception ignored){ /* never break the user's notifications */ }
    }
}
