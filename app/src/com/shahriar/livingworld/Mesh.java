package com.shahriar.livingworld;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.Context;
import android.os.ParcelUuid;
import java.util.*;

/** Bluetooth LE gossip: advertise presence (ID+para hash), scan nearby phones.
 *  Packet bodies exchange over the online relay or when phones meet; BLE here
 *  proves nearby peers exist so auto-route can choose the courier path.
 *  Honest limit: multi-phone field test still needed (labelled in UI). */
public class Mesh {
    public static final UUID SERVICE=UUID.fromString("6c697669-6e67-776f-726c-640000000001");
    private final Context ctx; private BluetoothLeAdvertiser adv; private BluetoothLeScanner scan;
    public final Set<String> peers=Collections.synchronizedSet(new HashSet<>());
    public String status="BLE not started";
    public Mesh(Context c){ ctx=c; }
    public void start(String presencePayload){
        try{
            BluetoothManager bm=(BluetoothManager)ctx.getSystemService(Context.BLUETOOTH_SERVICE);
            BluetoothAdapter ad=bm.getAdapter();
            if(ad==null||!ad.isEnabled()){ status="Bluetooth off — mesh courier unavailable"; return; }
            adv=ad.getBluetoothLeAdvertiser(); scan=ad.getBluetoothLeScanner();
            if(adv!=null){
                AdvertiseSettings s=new AdvertiseSettings.Builder()
                    .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
                    .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM).build();
                AdvertiseData d=new AdvertiseData.Builder()
                    .addServiceUuid(new ParcelUuid(SERVICE))
                    .addServiceData(new ParcelUuid(SERVICE),
                        presencePayload.getBytes("UTF-8")).build();
                adv.startAdvertising(s,d,new AdvertiseCallback(){});
            }
            if(scan!=null){
                ScanFilter f=new ScanFilter.Builder()
                    .setServiceUuid(new ParcelUuid(SERVICE)).build();
                scan.startScan(Collections.singletonList(f),
                    new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),
                    new ScanCallback(){
                        public void onScanResult(int t,ScanResult r){
                            peers.add(r.getDevice().getAddress());
                            status="BLE mesh: "+peers.size()+" nearby phone(s)";
                        }
                    });
            }
            status="BLE mesh scanning…";
        }catch(SecurityException e){ status="Bluetooth permission needed for mesh"; }
         catch(Exception e){ status="BLE unavailable on this phone"; }
    }
}
