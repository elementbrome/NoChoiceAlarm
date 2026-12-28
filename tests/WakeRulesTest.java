package com.qralarm.app;

import java.util.Random;

public final class WakeRulesTest {
    public static void main(String[] args) {
        assert WakeRules.maxCheck(1)==50 && WakeRules.maxCheck(2)==110 && WakeRules.maxCheck(3)==120;
        assert WakeRules.checkStart(WakeRules.reminderDue(60000,1),15)==105000;
        for(int minutes=1;minutes<=60;minutes++) for(int requested=0;requested<=120;requested++){
            int seconds=WakeRules.checkDuration(minutes,requested);
            assert seconds%5==0 && seconds<=120 && (seconds==0)==(requested==0);
            for(long ringing:new long[]{0,60000,900000}){
                long stopped=86400000L+ringing;
                long deadline=WakeRules.reminderDue(stopped,minutes);
                assert deadline-stopped==minutes*60000L;
                long start=WakeRules.checkStart(deadline,seconds);
                assert start-stopped>=10000;
                assert !WakeRules.checkOpen(start-1,deadline,seconds);
                assert WakeRules.checkOpen(start,deadline,seconds)==(seconds>0);
                assert WakeRules.checkOpen(deadline-1,deadline,seconds)==(seconds>0);
                assert !WakeRules.checkOpen(deadline,deadline,seconds);
            }
        }
        System.out.println("PASS: 21780 reminder timing combinations");
        long due=8*3600000L;
        assert WakeRules.shouldWarn(0,due,8,10,10,true,0);
        assert WakeRules.shouldWarn(1,due,8,10,5,true,0);
        assert !WakeRules.shouldWarn(-1,due,8,10,10,true,0);
        assert !WakeRules.shouldWarn(0,due,8,10,11,true,0);
        assert !WakeRules.shouldWarn(0,due,8,10,9,false,0);
        assert !WakeRules.shouldWarn(0,due,8,10,-1,true,0);
        assert !WakeRules.shouldWarn(0,due,8,10,9,true,due);
        assert !WakeRules.shouldWarn(due,due,8,10,9,true,0);
        for(int level=1;level<=WakeRules.MAX_LEVEL;level++) {
            int hits=0;
            for(int[] gates:new int[][]{WakeRules.PALETTE_LEVEL,WakeRules.CLOCK_LEVEL,WakeRules.BONUS_LEVEL})
                for(int gate:gates) if(gate==level) hits++;
            assert hits>=1:level;
        }
        System.out.println("PASS: battery window, charging, thresholds, duplicate alerts and reward coverage");
        assert WakeRules.minutes("0") == 1;
        assert WakeRules.minutes("") == 5;
        assert WakeRules.minutes("17") == 17;
        assert WakeRules.minutes("99") == 60;
        for(int m=1;m<=60;m++){
            assert WakeRules.step(""+m,-1)==Math.max(1,m-1);
            assert WakeRules.step(""+m,1)==Math.min(60,m+1);
        }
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
        for (int mask = 0; mask < 512; mask++) {
            int count = Integer.bitCount(mask);
            assert WakeRules.validModes(mask) == (count <= 3);
            for (int bit = 1; bit <= 256; bit <<= 1) {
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
        for (int day = 1; day <= 1251; day++) {
            for (int alarm = 0; alarm < 5; alarm++) {
                if (WakeRules.earnsPoint(false, false, 0, day, last)) {
                    last = day;
                    points++;
                }
            }
            assert points == day;
            int level=WakeRules.level(points);
            assert day>=WakeRules.GOALS[level];
            assert level==WakeRules.MAX_LEVEL || day<WakeRules.GOALS[level+1];
            for (int id = 0; id < WakeRules.PALETTE_LEVEL.length; id++) {
                assert WakeRules.available(id, points) == (level >= WakeRules.PALETTE_LEVEL[id]);
            }
        }
        assert WakeRules.level(999) == 19;
        assert !WakeRules.available(10, 999);
        assert !WakeRules.canGiveUp(4);
        assert WakeRules.canGiveUp(5);
        assert WakeRules.canGiveUp(6);
        assert WakeRules.weekMask(1, 6) == 64;
        assert WakeRules.weekMask(127, 7) == 0;
        assert WakeRules.weekMask(3, 2) == 12;
        System.out.println("PASS: 4608 challenge toggles, durations, light sensor timing, 3000 memory sequences, weekly history and 21 rewards and five-failure threshold");
    }
}
