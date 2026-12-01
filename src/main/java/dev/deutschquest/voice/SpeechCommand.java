package dev.deutschquest.voice;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

/**
 * Builds the Windows PowerShell invocation that reads a German text aloud with the installed System.Speech voice. The text never appears in the command line or
 * in the script source: it is passed as base64 on standard input, so quotes, backticks or {@code $()} in a text cannot run anything.
 * Exit codes of the script: 0 spoken, 3 no German voice installed, 4 speech not available.
 */
public final class SpeechCommand {
    public static final int OK = 0;
    public static final int NO_GERMAN_VOICE = 3;
    public static final int UNAVAILABLE = 4;
    public static final int MAX_CHARS = 1200;

    private SpeechCommand() {}

    static final String SCRIPT = String.join("; ",
            "$ErrorActionPreference='Stop'",
            "try { Add-Type -AssemblyName System.Speech } catch { exit 4 }",
            "$raw=[Console]::In.ReadLine()",
            "$rate=[int][Console]::In.ReadLine()",
            "$text=[System.Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($raw))",
            "$s=New-Object System.Speech.Synthesis.SpeechSynthesizer",
            "$v=$s.GetInstalledVoices() | Where-Object { $_.Enabled -and $_.VoiceInfo.Culture.Name -like 'de*' } | Select-Object -First 1",
            "if ($null -eq $v) { exit 3 }",
            "$s.SelectVoice($v.VoiceInfo.Name)",
            "$s.Rate=$rate",
            "$s.Speak($text)",
            "exit 0");

    /** The command line (no user text in it). */
    public static List<String> command() {
        return List.of("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-Command", SCRIPT);
    }

    /** What to write to the process's standard input: the base64 text line, then the rate line (-10..10). */
    public static String stdin(String text, int rate) {
        String t = text == null ? "" : text.strip();
        if (t.length() > MAX_CHARS) {
            t = t.substring(0, MAX_CHARS);
        }
        return Base64.getEncoder().encodeToString(t.getBytes(StandardCharsets.UTF_8)) + "\n" + Math.max(-10, Math.min(10, rate)) + "\n";
    }

    public static String explain(int exit) {
        return switch (exit) {
            case OK -> "";
            case NO_GERMAN_VOICE -> "Auf diesem Computer ist keine deutsche Stimme installiert (Windows: Einstellungen > Zeit und Sprache > Sprache > Deutsch > Sprachausgabe).";
            case UNAVAILABLE -> "Die Windows-Sprachausgabe ist nicht verfügbar.";
            default -> "Das Vorlesen ist fehlgeschlagen.";
        };
    }
}
