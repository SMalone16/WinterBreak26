package winter;
import java.util.*;
import static winter.Rules.*;

public class Check {
    static String tile(Plan p,int x,int y,int z){
        var t=p.chunks.getOrDefault(Plan.key(x>>4,z>>4),Map.of()).get(Plan.cell(x,y,z));
        return t==null?"air":t.state();
    }
    public static void main(String[] args){
        assert !naughty(0)&&naughty(1);
        assert !sentence(4,0,20)&&sentence(5,0,20)&&!sentence(5,1,20);
        assert !canPark(false,100,0)&&!canPark(true,99,100)&&canPark(true,100,100);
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
        assert midnight(17399)==null && midnight(17400).y()<65 && midnight(18300).y()>80 && midnight(19800)==null;
        assert train(0).equals(train(8*R));
        Plan p=new Plan(26);
        Map<Integer,String> ore=new HashMap<>(), repeat=new HashMap<>();
        p.ores(0,0,(x,y,z,state)->{throw new AssertionError("Town ore");});
        p.ores(6,6,(x,y,z,state)->{
            assert x>=0 && x<16 && z>=0 && z<16 && y>=-60 && y<=58;
            ore.put(Plan.cell(x,y,z),state);
        });
        p.ores(6,6,(x,y,z,state)->repeat.put(Plan.cell(x,y,z),state));
        assert ore.equals(repeat)&&ore.containsValue("iron_ore")&&ore.containsValue("diamond_ore");
        assert p.homes.size()==8&&p.shops.size()==4;
        for(var h:p.homes){
            assert tile(p,h.x(),64,h.z()).contains("door");
            for(int d=1;d<=4;d++)assert tile(p,h.x(),64,h.z()-Integer.signum(h.z())*d).equals("air");
        }
        assert tile(p,0,64,23).equals("air");
        assert tile(p,0,64,-19).equals("air");
        for(int x=-17;x<=17;x++)for(int z=-12;z<=-10;z++){
            assert tile(p,x,63,z).equals("packed_ice");
            for(int y=64;y<=67;y++)assert tile(p,x,y,z).equals("air");
        }
        assert p.protectedArea(57,57)&&!p.protectedArea(58,0)&&!p.protectedArea(-58,-58);
        assert p.protectedArea(p.wx,p.wz)&&p.protectedArea(-86,22);
        assert tile(p,p.wx-3,64,p.wz).equals("crafting_table");
        assert tile(p,p.wx+3,64,p.wz+2).equals("loom");
        for(int x=-19;x<=19;x++)for(int z=-25;z<=3;z++)if(Plan.pond(x,z)){
            assert tile(p,x,63,z).equals("packed_ice");
            assert tile(p,x,60,z).equals("water");
        }
        for(int i=-30;i<8*R;i++){
            Pose q=train(i); int x=(int)Math.floor(q.x()),z=(int)Math.floor(q.z());
            assert tile(p,x,64,z).startsWith("rail");
            assert tile(p,x,65,z).equals("air");
        }
        System.out.println("Passed rink, landing, parking, ride, conduct, quest, ore and layout checks");
    }
}
