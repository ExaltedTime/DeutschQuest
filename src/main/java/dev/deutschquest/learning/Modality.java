package dev.deutschquest.learning;

/** How a skill was exercised. Mastery is tracked separately for each, because recognising a form is not producing it. */
public enum Modality {
    RECOGNITION, PRODUCTION, TRANSFER;

    public static Modality parse(String s) {
        try {
            return valueOf(s);
        } catch (IllegalArgumentException | NullPointerException e) {
            return RECOGNITION;
        }
    }
}
