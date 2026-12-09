# LG webOS TV: network control

The LG remote talks to the TV over Wi-Fi with the webOS SSAP protocol. When the TV can't be reached, each button sends its IR code instead.

## Setup

1. Put the phone and TV on the same Wi-Fi network.
2. Open **LG webOS TV** → **Settings** and tap **Find TVs**, or type the TV's IP address (TV Settings › Network).
3. Optional: enter the TV's Wi-Fi MAC address so **Wake** can turn the TV on. The app reads it automatically after the first connection.
4. Tap **Save & connect**, then approve the pairing prompt on the TV. The pairing key is stored encrypted with an Android Keystore key.

For Wake-on-LAN the TV needs **Turn on via Wi-Fi** (or *Wake on LAN* on 2025+ sets) enabled. If waking only works briefly after switching off, enable Quick Start+ or Always Ready.

## What uses the network and what uses IR

| Control | Network | IR fallback |
| --- | --- | --- |
| Power | Turn off over the network. When the TV is offline and a MAC is saved, sends Wake-on-LAN instead. | Power code, only when no MAC is saved |
| Screen off | Yes | None |
| Inputs | Lists the TV's inputs; tap to switch | Input cycle code |
| Apps | Lists launch points (first 12); tap to open | None |
| D-pad, OK, Back, Home | Pointer socket buttons | Matching IR codes |
| Volume | `audio/volumeUp` and `volumeDown` | Volume codes |
| Mute | Toggles from `audio/getStatus` | Mute code |
| Play / Pause | `media.controls` | Play / pause codes |
| Settings, Q.Menu, Info, Exit, channels | No | IR only |

## Security

- The TV uses a self-signed certificate. The app records its SHA-256 fingerprint when pairing and rejects a different certificate afterwards. Unpair and pair again if you replace the TV or its certificate changes.
- The app never falls back to an unencrypted socket when TLS fails. It only tries `ws://…:3000` when the TV doesn't answer on `wss://…:3001` for reasons other than the certificate.

## Test checklist (not yet run against a TV)

These parts were written from the webOS protocol as documented by the community and have not been checked on hardware. Test them in this order and note what fails:

1. **Discovery:** Find TVs returns your TV's IP and name.
2. **Pairing:** Save & connect shows *Approve on TV*, and the status becomes *Connected* after you accept.
3. **Reconnect:** Close and reopen the app; it connects without asking again.
4. **Inputs and apps:** the input and app chips appear after connecting. Confirm the input switch actually changes the input.
5. **Buttons:** D-pad, OK, Back and Home move on screen. If they don't, check the pointer socket name values (`UP`, `DOWN`, `LEFT`, `RIGHT`, `ENTER`, `BACK`, `HOME`, `EXIT`).
6. **Volume and mute:** the volume rocker and mute work over the network. Check that mute toggles both ways.
7. **Screen off:** check the TV's panel turns off but the TV stays on. If it doesn't, the URI `ssap://com.webos.service.tvpower/power/turnOffScreen` may differ on your webOS version.
8. **Wake:** turn the TV off, tap Wake, and check it turns on. Enter the MAC manually if it wasn't read automatically.
9. **IR fallback:** disconnect the Wi-Fi on the phone, press Vol +, and check the IR code fires.
10. **Certificate pin:** after pairing, check that a changed certificate is refused (optional; hard to test).

The manifest sent during pairing lists the permissions the app asks for. If pairing fails with an error, check the TV's pairing prompt first.
