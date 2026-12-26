# Living World — Android app diagram (serial, follow exactly)

```
1 HOME (Living World)
   Preview-artwork world (dusk/sunny/rain by real clock + real weather)
   + large distinct walking people with avatar name chips (Example labelled)
   + Online/Offline switch (cinematic logo-free morph, blocked without net)
   + honest FPS meter + adaptive quality + sticky message composer
2 LIQUID UI
   Bangla/English intent (type/voice) -> safe prebuilt blocks assembled
   by context (time/battery/mode/routine) -> undo/back -> confirmation
   before consequential actions -> unsure = choices, never fake understanding
   Ordinary menu always one tap away (bottom bar + menu button)
3 LIFE GUARDIAN
   User-set routine (study/sleep/exam/prayer times) -> notification holding
   during focus (snooze; original returns, never deleted) -> emergency
   exceptions always through -> Bengali summary -> morning brief
   -> data/battery forecast (real counters) -> large text + Bangla voice
   Notification access asked once, only when feature first used
4 REPORT CENTRE
   Live Board (para-first) | Pins | Alerts | My Reports | New Report
5 MESH / MESSAGE
   Sticky composer -> auto-route (BLE mesh / Wi-Fi / online relay)
   -> queued/carrying/delivered -> friend house
6 PARA HELP (8)
   Blood | Lost & Found | Power/Water | Medicine | Work/Fare |
   Identity Recovery | Lite Mode | Voice
7 FUTURE WORLD (10)
   Bazaar X-Ray | Reality Shield | Silent Bangla | Living Bus |
   Home Twin | Universal Mesh | BdSL | Road & Flood | Elder Care | Queue
8 PLACES
   Division -> District (64) -> Upazila (497) -> Union/Ward (4,541)
   -> Para/Village (search + add-my-area) ; home para centre
9 ME / SETTINGS
   Name + #ID, presence privacy (para/district/hide), Lite mode,
   identity backup/restore, update check, honest limits, changelog
```

Data flow (no central database):
```
Packet signed on phone -> SQLite on phone -> BLE/Wi-Fi gossip to nearby
-> internet phone bridges via free public relay (ntfy) -> every phone
builds its own para board. Expiry, merge, confirm/deny vote packets.
Guardian data (routine, held copies, forecasts) never leaves the phone.
```
