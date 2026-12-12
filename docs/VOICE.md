# Speaking and listening (M5)

Two features, both optional, both with a text fallback:

* **Listening**: the exercise *Der Funkspruch* (menu K > "Hörübung: Der Funkspruch"). A radio message is read aloud by the **player's own computer**; nothing is uploaded. No text appears. Questions with numbers follow, then a decision, then a logbook report in indirect speech (Konjunktiv I), judged like the other writing stages. "Text lesen (Hilfe)" shows the message and marks the stage as assisted.
* **Speaking**: in the writing screen a **● Sprechen** button records a clip (≤ 30 s) and sends it for transcription. The transcript is appended to the text box; the player reads and corrects it before pressing *Abgeben*. Speech is never graded as pronunciation, only turned into text.

## Privacy

* Off by default, twice: the server setting `voiceUpload` (config/deutschquest/settings.toml, section `[llm]`; also needs a backend other than `OFF`) **and** each player's own switch (K > Einstellungen > Sprachaufnahme).
* The microphone is only open between the two clicks on the button. There is no background recording, no wake word. A red level bar is shown while recording; leaving the screen discards the clip.
* The clip is sent to the game server in 30 kB packets, held in memory, forwarded to Groq (`whisper-large-v3-turbo`, language `de`) and dropped. It is never written to disk or logged. On a multiplayer server the server operator's machine sees the audio in memory while forwarding it; say so to the players.
* The server accepts a clip only while that player has a writing screen open, only as 16 kHz / 16-bit / mono WAV of 0.6–30 s (`Wav.validate`), one every 3 s, one in flight per player.
* Transcripts are treated as player text: control characters, `§` and a leading `/` are removed, length is capped, and they go through the same fenced prompt as typed text.
* Learning data can be exported (JSON file in `deutschquest-export/`) or deleted (skill model and scenario progress) from K > Einstellungen > Meine Lerndaten.

## Budget

A clip costs `max(100, 15 × seconds)` budget units from the same pacer and daily ledger as the other calls (a 30 s clip = 450), so voice cannot exhaust the roughly five hours of play the budget is spread over. When the budget is empty the button reports it and the player types instead.

## Text to speech

Groq has no German TTS, so reading aloud is local and free:

| System | How | Status |
| --- | --- | --- |
| Windows | PowerShell + `System.Speech`, first installed voice whose culture starts with `de` (e.g. Microsoft Hedda or Katja). The text is passed base64 on stdin, never on the command line. | **Not tested on Windows** (written and unit-tested for command construction only; this was built on Linux). |
| macOS | `say -v Anna` | Not tested. |
| Other | message in chat; use "Text lesen (Hilfe)" | - |

If no German voice is installed, the player sees why and how to install one (Windows: Settings > Time & language > Language > German > Speech). `System.Speech` does not see the newer "Natural" voices of Windows 11; classic Hedda/Katja work.

## What has and has not been verified

* Verified: WAV validation, chunk reassembly and its abuse cases, command construction without injection, budget accounting and failure reasons of the gateway's transcription path (scripted provider), the listening scenario's data contract and flow on a real Forge server with the real API (report judged by the model).
* **Not verified** (needs a Windows machine with a microphone and a graphical client): the recording button and level bar, the real Groq transcription of a recorded clip, audible TTS, the writing-screen layout with the extra button, the packet sizes under a real network. Please test those and report.
