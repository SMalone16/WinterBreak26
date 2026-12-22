package winter;

import java.util.*;

final class Rules {
    static final int TRAIN_SECONDS = 180;
    static boolean naughty(int hits) { return hits > 0; }
    static boolean sentence(int hits, int served, int threshold) {
        return hits * 4L >= (long)threshold * (served + 1L);
    }
    static boolean canPark(boolean grounded,long tick,long movingUntil) {
        return grounded && tick>=movingUntil;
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
