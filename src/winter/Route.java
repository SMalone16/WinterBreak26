package winter;

import static winter.Rules.Pose;

/** One party, two roofs and a return. A clock in server ticks, independent of time skips. */
final class Route {
    static final int BOARD=35*20, STOP=75*20, FLIGHT=12*20;
    static final Pose DOCK=new Pose(.5,64,26.5,-90);
    int leg, first;
    long until;
    boolean flying;
    boolean idle(){return until==0;}
    void open(long tick){until=tick+BOARD;}
    int left(long tick){return (int)Math.max(0,(until-tick+19)/20);}
    Plan.Place house(Plan p,int index){return p.homes.get((first+(index-1)*5)%p.homes.size());}
    Pose pad(Plan p,int index){
        if(index==0 || index==3)return DOCK;
        var h=house(p,index);
        return new Pose(h.x()+.5,73,h.z()+4*Integer.signum(h.z())+.5,-90);
    }
    boolean onDeck(Plan p,double x,double y,double z){
        Pose q=pad(p,leg);
        return !flying && Math.abs(x-q.x())<1.5 && Math.abs(z-q.z())<1.5 &&
                y>=q.y()-.05 && y<q.y()+1.35;
    }
    Pose position(Plan p,long tick){
        Pose a=pad(p,leg);
        if(!flying)return a;
        Pose b=pad(p,leg+1);
        double t=Math.clamp(1-(until-tick)/(double)FLIGHT,0,1);
        // Rise clear of the canopy before crossing town. Ease down vertically.
        double u=smooth((t-.22)/.56), lift=smooth(Math.min(t,1-t)/.30);
        double heading=Math.toDegrees(Math.atan2(a.x()-b.x(),b.z()-a.z()));
        return new Pose(a.x()+(b.x()-a.x())*u,(a.y()+(b.y()-a.y())*u)*(1-lift)+96*lift,
                a.z()+(b.z()-a.z())*u,-90+Math.IEEEremainder(heading+90,360)*lift);
    }
    static double smooth(double t){t=Math.clamp(t,0,1);return t*t*(3-2*t);}
    void depart(long tick){flying=true;until=tick+FLIGHT;}
    void land(long tick){
        flying=false;
        if(++leg==3){leg=0;first=(first+1)%8;until=0;}
        else until=tick+STOP;
    }
}
