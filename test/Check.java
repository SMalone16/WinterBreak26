package winter;
import java.util.*;
import static winter.Rules.*;

public class Check {
    static String tile(Plan p,int x,int y,int z){
        var t=p.chunks.getOrDefault(Plan.key(x>>4,z>>4),Map.of()).get(Plan.cell(x,y,z));
        return t==null?"air":t.state();
    }
    public static void main(String[] args){
        assert !naughty(0,6)&&naughty(1,0)&&naughty(0,7);
        assert !sentence(4,3,0,20)&&sentence(4,4,0,20)&&!sentence(5,0,1,20);
        assert TRAIN_SECONDS==180;
        assert seat(List.of(0,1,2,3,4,5),6)==-1 && seat(List.of(1,2,0,5,4),6)==3;
        for(int i=-5;i<=5;i++){
            assert clean(i*180+30)&&clean(i*180-30);
            assert !clean(i*180+31)&&!clean(i*180-31);
        }
        var landing=new Landing();
        landing.launch(179,10);
        assert !landing.touchdown(-179);
        landing.launch(90,20);
        assert !landing.touchdown(-90);
        landing.launch(0,30);
        assert landing.touchdown(90) && !landing.touchdown(90);
        landing.launch(0,40);
        landing.clear();
        assert !landing.touchdown(70);
        var s=new Skates(359);
        s.step(1,true,false,0,false,true);
        s.step(2,false,false,0,false,true);
        for(int t=3;t<=30;t++)s.step(t,true,false,0,false,true);
        assert s.speed>.6;
        s.step(31,false,true,0,false,true);
        s.step(32,false,false,0,false,true);
        s.step(33,false,true,0,false,true);
        assert s.speed==0;
        assert s.step(34,false,false,1,true,true);
        for(int t=35;t<44;t++)s.step(t,false,false,1,true,false);
        assert s.travel==359 && !s.landedBadly(44,true)&&!s.air;
        s.step(45,false,false,0,false,true);
        for(int t=46;t<50;t++)s.step(t,false,false,-1,true,t==46);
        assert s.landedBadly(51,true);
        assert midnight(17399)==null && midnight(17400).y()<65 && midnight(18300).y()>80 && midnight(19800)==null;
        assert train(0).equals(train(8*R));
        Plan p=new Plan(26);
        assert p.homes.size()==8&&p.shops.size()==4;
        for(var h:p.homes){
            assert tile(p,h.x(),64,h.z()).contains("door");
            for(int d=1;d<=4;d++)assert tile(p,h.x(),64,h.z()-Integer.signum(h.z())*d).equals("air");
        }
        assert tile(p,0,64,23).equals("air");
        assert tile(p,0,64,-19).startsWith("chest");
        assert tile(p,p.wx-3,64,p.wz).equals("crafting_table");
        assert tile(p,p.wx+3,64,p.wz+2).equals("loom");
        for(int x=-19;x<=19;x++)for(int z=-25;z<=3;z++)if(Plan.pond(x,z)){
            assert tile(p,x,63,z).equals(Plan.hole(x,z)?"water":"packed_ice");
            assert tile(p,x,60,z).equals("water");
        }
        for(int i=-30;i<8*R;i++){
            Pose q=train(i); int x=(int)Math.floor(q.x()),z=(int)Math.floor(q.z());
            assert tile(p,x,64,z).startsWith("rail");
            assert tile(p,x,65,z).equals("air");
        }
        System.out.println("Passed skate, landing, ride, conduct, quest and layout checks");
    }
}
