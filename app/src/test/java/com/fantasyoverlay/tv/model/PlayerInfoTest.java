package com.fantasyoverlay.tv.model;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PlayerInfoTest {

    @Test
    public void keepsTheFullNameWhenGiven() {
        assertEquals("Josh Allen", new PlayerInfo("4984", "Josh Allen", "Josh", "Allen", "BUF", "QB").fullName);
    }

    @Test
    public void buildsANameFromFirstAndLastWhenFullNameIsMissing() {
        // Sleeper lists team defenses with only a first and last name.
        assertEquals("Buffalo Bills", new PlayerInfo("BUF", "", "Buffalo", "Bills", "BUF", "DEF").fullName);
        assertEquals("Bills", new PlayerInfo("BUF", null, "", "Bills", "BUF", "DEF").fullName);
    }

    @Test
    public void fallsBackToTheIdWhenThereIsNoNameAtAll() {
        assertEquals("1234", new PlayerInfo("1234", "", "", "", "", "").fullName);
        assertEquals("1234", PlayerInfo.unknown("1234").fullName);
    }
}
