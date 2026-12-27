package com.jcw690290.zjalgorithm;

public final class SheetMotionTest {
    private static int checks;
    static void check(int expected,int actual){
        if(expected!=actual)throw new AssertionError("expected "+expected+", got "+actual);
        checks++;
    }
    public static void main(String[] args){
        check(480,SheetMotion.half(1000,360));
        check(240,SheetMotion.half(600,360));
        check(0,SheetMotion.half(320,360));
        check(0,SheetMotion.target(180,480,1000,0,820,false));
        check(480,SheetMotion.target(300,480,1000,0,820,true));
        check(480,SheetMotion.target(560,480,1000,0,820,false));
        check(1000,SheetMotion.target(700,480,1000,0,820,false));
        check(0,SheetMotion.target(400,480,1000,-950,820,false));
        check(480,SheetMotion.target(100,480,1000,950,820,true));
        check(1000,SheetMotion.target(540,480,1000,950,820,false));
        check(480,SheetMotion.target(790,480,1000,-950,820,false));
        check(0,SheetMotion.target(20,0,320,0,820,true));
        check(320,SheetMotion.target(180,0,320,0,820,true));
        System.out.println("PASS "+checks+" sheet checks");
    }
}
