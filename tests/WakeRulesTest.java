package com.qralarm.app;

import java.util.Random;

public final class WakeRulesTest {
    public static void main(String[] args) {
        assert WakeRules.minutes("0") == 1;
        assert WakeRules.minutes("") == 5;
        assert WakeRules.minutes("17") == 17;
        assert WakeRules.minutes("99") == 60;
        assert WakeRules.step("2", -5) == 1;
        assert WakeRules.step("9", 5) == 14;
        assert WakeRules.step("59", 5) == 60;
        WakeRules.LightHold hold = new WakeRules.LightHold();
        hold.sample(100, 1000);
        hold.sample(150, 2000);
        assert hold.elapsed(2999) < WakeRules.HOLD_MS;
        assert hold.elapsed(3000) == WakeRules.HOLD_MS;
        hold.sample(99, 3001);
        assert !hold.active();
        hold.sample(120, 3100);
        assert hold.elapsed(3200) == 100;
        hold.reset();
        assert !hold.active() && hold.elapsed(9000) == 0;
        WakeRules.PaletteTaps taps = new WakeRules.PaletteTaps();
        assert taps.remaining(100) == 6;
        assert taps.remaining(2300) == 6;
        for (int i = 2; i <= 14; i++) assert taps.remaining(2300 + i * 150) == (14 - i) % 7;
        for (int mask = 0; mask < 32; mask++) {
            int count = Integer.bitCount(mask);
            assert WakeRules.validModes(mask) == (count <= 3);
            for (int bit = 1; bit <= 16; bit <<= 1) {
                assert WakeRules.canToggle(mask, bit) == ((mask & bit) != 0 || count < 3);
            }
        }
        Random rng = new Random(17);
        for (int level = 0; level < 3; level++) {
            for (int trial = 0; trial < 1000; trial++) {
                int[] sequence = WakeRules.sequence(rng, level);
                assert sequence.length == 4 + 2 * level;
                for (int i = 0; i < sequence.length; i++) {
                    assert sequence[i] >= 0 && sequence[i] < 9;
                    assert i == 0 || sequence[i] != sequence[i - 1];
                }
            }
        }
        assert !WakeRules.earnsPoint(true, false, 0, 1, 0);
        assert !WakeRules.earnsPoint(false, true, 0, 1, 0);
        assert !WakeRules.earnsPoint(false, false, 5, 1, 0);
        assert !WakeRules.earnsPoint(false, false, 0, 1, 2);
        int points = 0, last = 0;
        for (int day = 1; day <= 301; day++) {
            for (int alarm = 0; alarm < 5; alarm++) {
                if (WakeRules.earnsPoint(false, false, 0, day, last)) {
                    last = day;
                    points++;
                }
            }
            assert points == day;
            assert WakeRules.level(points) == day / 100;
            for (int id = 0; id <= 3; id++) {
                assert WakeRules.available(id, points, false) == (day >= id * 100);
                assert WakeRules.available(id, points, true);
            }
        }
        assert WakeRules.level(999) == 3;
        assert !WakeRules.available(4, 999, true);
        assert !WakeRules.canGiveUp(4);
        assert WakeRules.canGiveUp(5);
        assert WakeRules.canGiveUp(6);
        assert WakeRules.weekMask(1, 6) == 64;
        assert WakeRules.weekMask(127, 7) == 0;
        assert WakeRules.weekMask(3, 2) == 12;
        System.out.println("PASS: 160 challenge toggles, durations, light sensor timing, 3000 memory sequences, weekly history and three rewards, palette preview and five-failure threshold");
    }
}
