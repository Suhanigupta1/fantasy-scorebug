package com.fantasyoverlay.tv.overlay;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Turns a team or player name into the one or two letters shown until a photo loads. */
final class Initials {
    private static final String PLACEHOLDER = "?";
    private static final Set<String> SUFFIXES = new HashSet<>(Arrays.asList("JR", "SR", "II", "III", "IV", "V"));

    private Initials() {
    }

    static String of(String name) {
        List<String> words = words(name);
        if (words.isEmpty()) {
            return PLACEHOLDER;
        }
        if (words.size() == 1) {
            String only = words.get(0);
            return only.substring(0, Math.min(2, only.length()));
        }
        return words.get(0).substring(0, 1) + words.get(words.size() - 1).substring(0, 1);
    }

    /** Upper-cased words, letters and digits only, with name suffixes such as "Jr." dropped. */
    private static List<String> words(String name) {
        List<String> out = new ArrayList<>();
        if (name == null) {
            return out;
        }
        for (String raw : name.trim().split("\\s+")) {
            String word = raw.replaceAll("[^\\p{L}\\p{N}]", "").toUpperCase(Locale.US);
            if (!word.isEmpty()) {
                out.add(word);
            }
        }
        if (out.size() > 1 && SUFFIXES.contains(out.get(out.size() - 1))) {
            out.remove(out.size() - 1);
        }
        return out;
    }
}
