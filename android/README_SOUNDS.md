# DEA Labs Land Chat — Custom Sound Assets (`app/src/main/res/raw`)

All `.wav` files in `app/src/main/res/raw/` are 16-bit PCM 22050Hz synthesized sound effects ready for Android `SoundPool` playback.

## Sound Packs
1. **Crimson (Default)**:
   - `crimson_sent.wav` — soft whoosh/pop on message send
   - `crimson_received_chat.wav` — crisp subtle pop-ding in open chat
   - `crimson_received_notif.wav` — rich two-note chime for background notification
   - `crimson_join.wav` — rising 3-note triad chime
   - `crimson_leave.wav` — soft 2-note falling tone
   - `crimson_reaction.wav` — tiny tick-pop on emoji reaction
   - `crimson_rec_start.wav` — upward click tone on voice record start
   - `crimson_rec_stop.wav` — downward click tone on voice record stop
   - `crimson_error.wav` — low double tone on disconnect / error

2. **Minimal Pack**:
   - `minimal_sent.wav`, `minimal_received_chat.wav`, `minimal_received_notif.wav`

3. **Retro Pack**:
   - `retro_sent.wav`, `retro_received_chat.wav`, `retro_received_notif.wav`

To replace any sound, drop an `.ogg` or `.wav` file (44.1kHz or 22.05kHz, <1.5s) into `app/src/main/res/raw/` with the exact same lowercase filename.
