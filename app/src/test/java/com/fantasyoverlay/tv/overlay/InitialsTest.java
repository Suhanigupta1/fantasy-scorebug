package com.fantasyoverlay.tv.overlay;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class InitialsTest {

    @Test
    public void usesFirstAndLastWord() {
        assertEquals("CC", Initials.of("Couch Commanders"));
        assertEquals("RR", Initials.of("Remote Control Raiders"));
    }

    @Test
    public void skipsNameSuffixes() {
        assertEquals("OB", Initials.of("Odell Beckham Jr."));
        assertEquals("RG", Initials.of("Robert Griffin III"));
    }

    @Test
    public void singleWordUsesItsFirstTwoLetters() {
        assertEquals("GR", Initials.of("gridiron"));
        assertEquals("Q", Initials.of("q"));
    }

    @Test
    public void ignoresPunctuationAndExtraSpaces() {
        assertEquals("DM", Initials.of("  D.K.  Metcalf "));
        assertEquals("AB", Initials.of("Amon-Ra St. Brown"));
    }

    @Test
    public void blankNamesFallBackToAPlaceholder() {
        assertEquals("?", Initials.of(null));
        assertEquals("?", Initials.of("   "));
        assertEquals("?", Initials.of("!!"));
    }
}
