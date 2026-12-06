package net.nixoria.drills.client;
public class SpinCheck {
 static void check(boolean ok,String msg) { if(!ok) throw new AssertionError(msg); }
 static double delta(float a,float b) { return (b-a+360)%360; }
 public static void main(String[] args) {
    DrillSpin spin = new DrillSpin();
    long t=0; float a=spin.update(t,false), b=spin.update(t+=50_000_000L,false);
    check(Math.abs(delta(a,b)-4.5)<.001,"Idle speed");
    for(int i=0;i<30;i++)a=spin.update(t+=50_000_000L,true);
    b=spin.update(t+=50_000_000L,true);
    check(Math.abs(delta(a,b)-72)<.001,"Mining speed");
    a=b;b=spin.update(t+=50_000_000L,false);
    check(delta(a,b)>4.5 && delta(a,b)<72,"Smooth deceleration");
    for(int i=0;i<30;i++)a=spin.update(t+=50_000_000L,false);
    b=spin.update(t+=50_000_000L,false);
    check(Math.abs(delta(a,b)-4.5)<.001,"Returns to idle");
    System.out.println("SPIN TEST PASS: idle 90 deg/s, mining 1440 deg/s, smooth transitions");
 }
}
