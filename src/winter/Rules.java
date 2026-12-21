package winter;

import java.util.*;

final class Rules {
    static final int TRAIN_SECONDS = 180;
    static boolean naughty(int hits, int blocks) { return hits > 0 || blocks > 6; }
    static boolean sentence(int hits, int blocks, int served, int threshold) {
        return (hits * 4L + blocks) >= (long)threshold * (served + 1L);
    }
    static int seat(Collection<Integer> taken, int capacity) {
        for(int i=0;i<capacity;i++) if(!taken.contains(i)) return i;
        return -1;
    }
    static boolean clean(double delta) { return Math.abs(Math.IEEEremainder(delta,180)) <= 30; }

    static final class Landing {
        boolean active;
        double takeoff;
        long tick;
        void launch(double yaw,long now){active=true;takeoff=yaw;tick=now;}
        void clear(){active=false;}
        boolean touchdown(double yaw){
            if(!active)return false;
            clear();
            return !clean(yaw-takeoff);
        }
    }

    static final class Skates {
        double yaw, speed, takeoff, travel;
        boolean w,s,j,air,fast;
        long lastW=-100,lastS=-100, jumped;
        Skates(double yaw) { this.yaw=yaw; }
        // The direction of travel is locked during a jump, independently of spin.
        boolean step(long tick, boolean forward, boolean back, int turn, boolean jump, boolean grounded) {
            if(forward && !w) { fast=tick-lastW<=7; lastW=tick; }
            if(back && !s) {
                if(tick-lastS<=7) speed=0;
                lastS=tick;
                fast=false;
            }
            boolean launch=jump && !j && grounded && !air;
            w=forward; s=back; j=jump;
            if(launch) { air=true; jumped=tick; takeoff=yaw; travel=yaw; }
            yaw+=turn*(air?18:5);
            if(!air) travel=yaw;
            if(back) speed=Math.max(0,speed-.048);
            else if(forward) speed=Math.min(fast?.66:.34,speed+.027);
            else speed=Math.max(0,speed-.003);
            return launch;
        }
        boolean landedBadly(long tick, boolean grounded) {
            if(!air || tick-jumped<4 || !grounded) return false;
            air=false;
            return !clean(yaw-takeoff);
        }
    }
    record Pose(double x,double y,double z,double yaw) {
        Pose offset(double side, double up, double ahead) {
            double a=Math.toRadians(yaw);
            return new Pose(x+Math.cos(a)*side-Math.sin(a)*ahead,y+up,z+Math.sin(a)*side+Math.cos(a)*ahead,yaw);
        }
    }
    static final int R=54;
    static Pose train(double d) {
        double side=R*2, t=(d%(side*4)+side*4)%(side*4);
        int k=(int)(t/side);
        double v=t-k*side-R;
        return switch(k) {
            case 0 -> new Pose(v+.5,64.1,R+.5,-90);
            case 1 -> new Pose(R+.5,64.1,-v+.5,180);
            case 2 -> new Pose(-v+.5,64.1,-R+.5,90);
            default -> new Pose(-R+.5,64.1,v+.5,0);
        };
    }
    // Park before midnight, then lift off into two circuits and ease back to the same platform.
    static Pose midnight(long time) {
        if(time<17400 || time>=19800) return null;
        double t=Math.max(0,(time-18000)/1800.0);
        double a=4*Math.PI*(t-Math.sin(2*Math.PI*t)/(2*Math.PI));
        return new Pose(.5+32*Math.sin(a),64.3+24*Math.min(1,Math.sin(Math.PI*t)*3),
                -6+33*Math.cos(a),-90-Math.toDegrees(a));
    }
}
