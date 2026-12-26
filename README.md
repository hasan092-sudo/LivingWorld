# Living World — Android app

**Engineered by Shahriar Hasan**

One real Android app combining Living World + Future World. Not a website.

## What is inside
- **Living World home** — the accepted preview look in the real app:
  dusk/sunny/rain preview scenes by real clock + live weather (Open-Meteo),
  large distinct walking people with avatar name chips (example friends
  labelled), layered rain, logo-free cinematic Online/Offline switch
  (blocked honestly without internet), honest FPS meter at native refresh
  with adaptive quality, no opening splash, sticky message composer.
- **Liquid UI** — Bangla/English intent (type or voice) assembles the
  screen from safe prebuilt blocks by context (time, battery, mode,
  routine); undo/back, ordinary menu always one tap away, confirmation
  before sending/SOS, and when unsure it asks instead of faking
  understanding. Habits are learned on the phone only.
- **Life Guardian** — user-set routine (study/sleep/exam/prayer times);
  during focus, non-urgent notifications are held by snoozing (Android
  returns the original automatically — never deleted), emergency
  exceptions and calls/alarms always come through, Bengali summary,
  morning brief, data/battery forecast from real counters, large-text
  and Bangla voice options. Notification access is asked once, only
  when the feature is first used; everything works offline and no
  Guardian data leaves the phone.
- **Whole Bangladesh, maximum areas** — 8 divisions, 64 districts,
  497 upazilas, 4,541 unions/wards (BBS via nuhil/bangladesh-geocode),
  **102,439 BBS villages/mauzas** with Bangla names (BBS list via
  github.com/IamLazy007/bdvillages) and **26,647 areas/paras/localities**
  from GeoNames (CC BY 4.0) + OpenStreetMap place nodes
  (© OpenStreetMap contributors, ODbL), deduplicated, assigned to
  division/district/upazila, no invented names. Every district has
  villages (Bogura 2,975 villages + 514 areas; Dhaka 3,178 + 1,136;
  Cumilla 3,844 + 772). Browse hierarchy with counts at every level;
  search partial English or Bangla with full locality path;
  add-my-area for anything still missing. Para level is still partial
  (not every para exists in open data) and labelled as such.
- **No central database** — signed packets stored in SQLite on the phone,
  Bluetooth LE mesh gossip, free public relay (ntfy) via internet phones,
  auto-route (no manual network choice), queued/carrying/delivered,
  48h expiry, duplicate merge, confirm/deny votes.
- **Presence** — GPS + manual para, signed ID+para packet, last-known
  freshness, honest Unknown, privacy toggle (para / district / hide).
- **Report Centre** — para-first Live Board, alerts, My Reports, SOS.
- **Para Help** — Blood donor finder, Lost & Found, Load shedding/water
  board, Medicine finder, Daily work + rickshaw fair fare, Identity
  recovery (12-word phrase, no database), Lite mode, Voice everything.
- **Future World** — Bazaar X-Ray, Reality Shield, Silent Bangla,
  Living Bus, Home Twin, Universal Mesh, BdSL Interpreter,
  Road & Flood Guardian, Elder Care Twin, Queue Twin.
  Model estimates are labelled; example people are labelled Example.
- English UI, messages in any language. Update check with big launch box,
  changelog and one-tap install.

## Honest limits
- Multi-phone BLE mesh field test still needed.
- Silent Bangla / BdSL / Bazaar weight are model estimates, not proven AI.
- Guardian holding needs the one-time notification-access grant; without
  it the app says so plainly and holding stays off.
- Premium/working verdict belongs to Shahriar's iQOO Neo10.

## Build
`bash app/build.sh` (JDK 17 + Android SDK build-tools 35, manual javac/aapt2/d8).
Logic tests: `tests/LogicTest.java`.
