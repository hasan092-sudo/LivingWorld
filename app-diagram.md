# Living World — Android app diagram (serial, follow exactly)

```
1 HOME (Living World)
   World canvas (crystal domes, day/night real clock, real weather online,
   rain, walking friends, aurora night) + Online/Offline switch (cinematic
   logo-free morph) + home para chip + sticky message composer
2 REPORT CENTRE
   Live Board (para-first) | Pins | Alerts | My Reports | New Report
3 MESH / MESSAGE
   Sticky composer -> auto-route (BLE mesh / Wi-Fi / online relay)
   -> queued/carrying/delivered -> friend house
4 PARA HELP (8)
   Blood | Lost & Found | Power/Water | Medicine | Work/Fare |
   Identity Recovery | Lite Mode | Voice
5 FUTURE WORLD (10)
   Bazaar X-Ray | Reality Shield | Silent Bangla | Living Bus |
   Home Twin | Universal Mesh | BdSL | Road & Flood | Elder Care | Queue
6 PLACES
   Division -> District (64) -> Upazila (497) -> Union/Ward (4,541)
   -> Para/Village (search + add-my-area) ; home para centre
7 ME / SETTINGS
   Name + #ID, presence privacy (para/district/hide), Lite mode,
   identity backup/restore, update check, honest limits, changelog
```

Data flow (no central database):
```
Packet signed on phone -> SQLite on phone -> BLE/Wi-Fi gossip to nearby
-> internet phone bridges via free public relay (ntfy) -> every phone
builds its own para board. Expiry, merge, confirm/deny vote packets.
```
