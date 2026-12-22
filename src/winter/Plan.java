package winter;

import java.util.*;
import static winter.Rules.R;

/** Immutable after construction. Coordinates are block positions, floor at y=63.
 * Materials use the same block state language as Paper. No world access on generator threads. */
final class Plan {
    record Tile(int x,int y,int z,String state) {}
    record Place(int x,int z,String name) {}
    record Fir(int x,int z,int size) {}
    final Map<Long,Map<Integer,Tile>> chunks=new HashMap<>();
    final List<Place> homes=new ArrayList<>(), shops=new ArrayList<>(), people=new ArrayList<>();
    final List<Fir> lights=new ArrayList<>();
    final int wx,wz;
    final long seed;
    static long key(int x,int z) {return ((long)x<<32)^(z&0xffffffffL);}
    static int cell(int x,int y,int z) {return (y<<8)|((x&15)<<4)|(z&15);}
    void put(int x,int y,int z,String type) {
        chunks.computeIfAbsent(key(x>>4,z>>4),k->new HashMap<>()).put(cell(x,y,z),new Tile(x,y,z,type));
    }
    void box(int x,int y,int z,int w,int h,int d,String type) {
        for(int i=0;i<w;i++) for(int j=0;j<h;j++) for(int k=0;k<d;k++) put(x+i,y+j,z+k,type);
    }
    static boolean pond(int x,int z) {return x*x/361.0+(z+11)*(z+11)/196.0<=1;}
    boolean workshop(int x,int z) {return Math.abs(x-wx)<=14 && Math.abs(z-wz)<=14;}
    // Vacant parcel for the future Grinch story. Its own clearing and entrance are
    // independent of the workshop and rail loop, with no quest behaviour yet.
    boolean reserve(int x,int z) {return Math.abs(x+86)<=10 && Math.abs(z-22)<=11;}
    boolean protectedArea(int x,int z){
        return Math.max(Math.abs(x),Math.abs(z))<=57 || workshop(x,z) || reserve(x,z);
    }
    // Walk small veins through the stone layer only during initial chunk generation.
    record Seam(String state,int count,int size,int bottom,int top) {}
    static final List<Seam> seams=List.of(
        new Seam("coal_ore",16,14,0,58), new Seam("copper_ore",9,10,-16,54),
        new Seam("iron_ore",15,9,-48,54), new Seam("gold_ore",5,7,-60,20),
        new Seam("lapis_ore",4,6,-48,32), new Seam("redstone_ore",8,8,-60,0),
        new Seam("diamond_ore",3,5,-60,-15), new Seam("emerald_ore",2,3,16,54));
    interface OreSink { void set(int x,int y,int z,String state); }
    void ores(int cx,int cz,OreSink sink) {
        Random r=new Random(seed ^ 0x51c2aL ^ (cx*341873128712L+cz*132897987541L));
        for(Seam seam:seams)for(int i=0;i<seam.count;i++) {
            int x=r.nextInt(16),z=r.nextInt(16),y=r.nextInt(seam.bottom,seam.top+1);
            for(int k=0;k<seam.size;k++){
                if(!protectedArea(cx*16+x,cz*16+z))sink.set(x,y,z,seam.state);
                switch(r.nextInt(3)){
                    case 0 -> x=Math.clamp(x+(r.nextBoolean()?1:-1),0,15);
                    case 1 -> y=Math.clamp(y+(r.nextBoolean()?1:-1),seam.bottom,seam.top);
                    default -> z=Math.clamp(z+(r.nextBoolean()?1:-1),0,15);
                }
            }
        }
    }
    int ground(int x,int z) {
        double blend=Math.clamp((Math.max(Math.abs(x),Math.abs(z))-56)/22.,0,1);
        blend=Math.min(blend,Math.clamp((Math.hypot(x-wx,z-wz)-16)/11,0,1));
        blend=Math.min(blend,Math.clamp((Math.hypot(x+86,z-22)-12)/9,0,1));
        return 63+(int)Math.round(blend*(7+3*Math.sin(.093*x)+3*Math.cos(.134*z)+2*Math.sin(.08*(x+z))));
    }
    Plan(long seed) {
        this.seed=seed;
        Random rng=new Random(seed^0x7ab46);
        double a=rng.nextDouble()*Math.PI*2;
        wx=(int)Math.round(Math.cos(a)*174);
        wz=(int)Math.round(Math.sin(a)*174);
        for(int x=-R;x<=R;x++) for(int z=-R;z<=R;z++) {
            int ax=Math.abs(x),az=Math.abs(z);
            if(pond(x,z)) {
                put(x,59,z,"prismarine");
                box(x,60,z,1,3,1,"water");
                put(x,63,z,"packed_ice");
                if((x*x+z*z)%17==0) put(x,59,z,"sea_lantern");
            } else if(ax<=2 || Math.abs(ax-22)<=1 || Math.abs(ax-36)<=1 ||
                    Math.abs(az-28)<=1 || Math.abs(z-15)<=1 || z>=5&&z<=24&&ax<=18 ||
                    z<=-3&&z>=-22&&ax<=21 || ax<=9&&z>40) {
                put(x,63,z,(ax+az)%5==0?"andesite":rng.nextInt(5)==0?"stone_bricks":"cobblestone");
            }
            if(ax==R || az==R) {
                put(x,63,z,(x+z)%3==0?"dark_oak_planks":"gravel");
                String shape=ax==az?(z>0?"north":"south")+(x>0?"_west":"_east"):ax==R?"north_south":"east_west";
                put(x,64,z,"rail[shape="+shape+"]");
            }
        }
        for(int i:new int[]{-1,1}) {
            lamp(3*i,-26);
            for(int j:new int[]{-1,1}) {
                home(10*i,36*j, -j,homes.size());
                home(28*i,36*j, -j,homes.size());
                for(int z:new int[]{6,19}) lamp(j>0?7*i:19*i,j*z);
                lamp(i*34,26*j);
                lamp(i*21,24*j);
                tree(19*i,38*j,9,true);
                tree(41*i,32*j,11,true);
                snowfolk(i*6,28*j,i*j==1);
                tree(30*i,7*j,10,true);
                for(int n=0;n<6;n++) if(j<0||n>0) tree((4+n*8)*i,47*j,6+rng.nextInt(5),false);
            }
            shop(14*i,8,"Cocoa");
            shop(14*i,21,i<0?"Bakery":"Hearth");
            tree(22*i,0,8,true);
            tree(22*i,15,9,true);
            tree(30*i,-19,9,true);
            snowfolk(10*i,15,i>0);
            snowfolk(16*i,-23,i<0);
            for(int n=-4;n<=4;n++) tree(47*i,n*10,7+rng.nextInt(5),false);
            for(int z:new int[]{-11,2,16}) {
                bench(25*i,z,-i);
                lamp(25*i,z-3);
            }
        }
        // Snow banks, candy-cane markers and a low stone shore.
        for(int k:new int[]{-1,1}){
            for(int z:new int[]{4,23,44}){
                for(int h=0;h<4;h++)put(4*k,64+h,z,h%2==0?"red_concrete":"white_concrete");
                put(5*k,67,z,"red_concrete");
                put(6*k,67,z,"white_concrete");
                put(6*k,66,z,"lantern[hanging=true]");
            }
            for(int z=-21;z<=-2;z++)if(z<-14||z>-9)
                put(k*21,64,z,z%4==0?"mossy_stone_brick_slab":"stone_brick_slab");
        }
        tree(0,14,15,true);
        for(int x=-3;x<=3;x++) for(int z:new int[]{10,18})
            if(x!=0) gift(x,64,z,x%2==0);
        // Ticket pavilion and a continuous boarding apron.
        box(-9,63,49,19,1,4,"spruce_planks");
        box(-9,68,48,19,1,5,"red_nether_bricks");
        box(-9,69,48,19,1,5,"snow");
        for(int x:new int[]{-8,-4,4,8}) {
            box(x,64,49,1,4,1,"stripped_spruce_log");
            put(x,67,50,"lantern[hanging=true]");
        }
        // Shuttered green depot with an empty workroom, ready for a later quest.
        box(-90,63,18,9,1,9,"dark_oak_planks");
        for(int i=-4;i<=4;i++) for(int j=-4;j<=4;j++) {
            if(Math.abs(i)==4||Math.abs(j)==4)
                box(-86+i,64,22+j,1,4,1,Math.abs(i)==4&&Math.abs(j)==4?"spruce_log":"green_terracotta");
        }
        box(-91,68,17,11,1,11,"dark_oak_planks");
        box(-91,69,17,11,1,11,"snow");
        box(-82,64,22,1,2,1,"air");
        put(-82,66,22,"lime_glazed_terracotta");
        put(-86,67,22,"lantern[hanging=true]");
        home(wx,wz,1,8);
        for(int i:new int[]{-1,1}) {
            tree(wx+10*i,wz+4,10,true);
            tree(wx+9*i,wz-7,8,true);
            lamp(wx+3*i,wz+9);
            gift(wx+3*i,64,wz+6,i>0);
        }
        deliveries();
    }
    // The same small footprint is applied once to existing protected village chunks.
    final Map<Long,List<Tile>> retrofit=new HashMap<>();
    void fit(int x,int y,int z,String state){
        put(x,y,z,state);
        retrofit.computeIfAbsent(key(x>>4,z>>4),k->new ArrayList<>()).add(new Tile(x,y,z,state));
    }
    void deck(int x,int y,int z){
        for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)fit(x+i,y,z+j,"gold_block");
    }
    void deliveries(){
        deck(0,63,26);
        fit(-3,64,26,"barrel[facing=up]");
        fit(-3,63,26,"red_wool");
        // Open-front toy booth, facing the square.
        for(int x=-12;x<=-6;x++){
            for(int z=23;z<=26;z++)fit(x,68,z,(x%2==0?"red":"white")+"_wool");
            fit(x,67,23,x%2==0?"spruce_leaves[persistent=true]":"red_wool");
            if(x==-12||x==-6)for(int y=64;y<68;y++)fit(x,y,26,"spruce_log");
        }
        fit(-11,64,25,"crafting_table");
        fit(-7,64,25,"loom");
        fit(-9,64,25,"bell[attachment=floor]");
        fit(-9,67,25,"lantern[hanging=true]");
        for(var h:homes){
            int x=h.x(),f=-Integer.signum(h.z()),z=h.z()-4*f;
            for(int i=-2;i<=4;i++)for(int j=-3;j<=3;j++)fit(x+i,72,z+j,"snow_block");
            deck(x,72,z);
            // The chimney is a real ladder shaft. Keep two blocks of headroom into the room.
            int shaft=z-3*f;
            for(int y=64;y<=72;y++){
                fit(x+3,y,shaft-f,"bricks");
                fit(x+3,y,shaft,"ladder[facing="+(f==1?"south":"north")+"]");
                if(y>=67){
                    fit(x+2,y,shaft,"bricks");
                    fit(x+4,y,shaft,"bricks");
                    fit(x+3,y,shaft+f,"bricks");
                }
            }
            fit(x+3,73,shaft,"air");
            for(int i:new int[]{2,4})fit(x+i,73,shaft,"lantern");
            fit(x+3,64,shaft+f,"air");
            fit(x+3,65,shaft+f,"air");
            fit(x+3,63,shaft,"shroomlight");
            fit(x-3,64,z+2*f,"yellow_carpet");
            fit(x-3,65,z+2*f,"air");
            fit(x+3,64,z+f,"spruce_planks");
            fit(x+3,65,z+f,"cake");
        }
    }
    void lamp(int x,int z) {
        put(x,64,z,"stone_bricks");
        box(x,65,z,1,2,1,"dark_oak_fence");
        put(x,67,z,"lantern");
    }
    void bench(int x,int z,int dir) {
        for(int k=-1;k<=1;k++) put(x,64,z+k,"spruce_stairs[facing="+(dir==1?"west":"east")+"]");
    }
    void gift(int x,int y,int z,boolean red) {
        put(x,y,z,red?"red_glazed_terracotta":"green_glazed_terracotta");
        put(x,y+1,z,red?"yellow_carpet":"red_carpet");
    }
    void snowfolk(int x,int z,boolean scarf) {
        people.add(new Place(x,z,scarf?"bonnet":"tophat"));
        box(x,64,z,1,2,1,"snow_block");
        put(x,66,z,"snow_block");



    }
    void tree(int x,int z,int h,boolean lit) {
        if(lit) lights.add(new Fir(x,z,h));
        for(int j=2;j<h;j++) {
            int r=radius(h,j);
            for(int dx=-r;dx<=r;dx++) for(int dz=-r;dz<=r;dz++) {
                if(dx*dx+dz*dz>r*r+1) continue;
                boolean bauble=lit && dx*dx+dz*dz>=r*r && (dx*5+dz*3+j)%7==0;
                put(x+dx,64+j,z+dz,bauble?"shroomlight":"spruce_leaves[persistent=true]");
                if(j%3==2) put(x+dx,65+j,z+dz,"snow");
            }
        }
        box(x,64,z,1,h-1,1,"spruce_log");
        put(x,64+h,z,lit?"glowstone":"snow");
        if(h>12) {
            for(int i=-1;i<=1;i++) put(x+i,65+h,z,"gold_block");
            put(x,66+h,z,"glowstone");
        }
    }
    static int radius(int h,int j) {return Math.max(1,(h-j+2)/3+(j%3==2?1:0));}
    void shop(int x,int z,String name) {
        shops.add(new Place(x,z,name));
        boolean red=!name.equals("Bakery") && x<0 || name.equals("Hearth");
        int front=z==8?1:-1;
        box(x-3,63,z-2,7,1,5,"spruce_planks");
        for(int i=-3;i<=3;i++) {
            put(x+i,64,z+front,"dark_oak_planks");
            box(x+i,64,z-2*front,1,3,1,"spruce_planks");
            box(x+i,68,z-2,1,1,5,i%2==0?"white_wool":red?"red_wool":"green_wool");
            box(x+i,69,z-2,1,1,5,"snow");
            put(x+i,67,z+2*front,i%2==0?"white_wool":red?"red_wool":"green_wool");
            if(Math.abs(i)==3) box(x+i,64,z+front,1,4,1,"stripped_dark_oak_log");
        }
        for(int k:new int[]{-2,2}) {
            put(x+k,65,z+front,"lantern");
            put(x+k,65,z-front,name.equals("Cocoa")?"smoker[lit=true]":"barrel");
            put(x+k,64,z-front,"bookshelf");
        }
        put(x-1,65,z+front,"flower_pot");
        put(x+1,65,z+front,"cake");
    }
    void home(int x,int z,int f,int n) {
        boolean workshop=n==8;
        String[] colors={"red","cyan","green","blue","orange","purple","pink","lime","red"};
        String color=colors[n],front=f==1?"south":"north",back=f==1?"north":"south";
        if(!workshop) homes.add(new Place(x,z+4*f,color));
        String wall=switch(n%3){case 0->"stripped_spruce_log";case 1->"birch_planks";default->"stripped_oak_log";};
        String roof=switch(n%3){case 0->"dark_oak";case 1->"red_nether_brick";default->"deepslate_tile";};
        box(x-5,63,z-4,11,1,9,"spruce_planks");
        for(int i=-5;i<=5;i++) for(int j=-4;j<=4;j++) {
            if(Math.abs(i)!=5 && Math.abs(j)!=4) continue;
            boolean post=Math.abs(i)==5&&Math.abs(j)==4 || Math.abs(i)==1&&Math.abs(j)==4;
            box(x+i,64,z+j,1,4,1,post?"dark_oak_log":wall);
            if(!post && (Math.abs(i)==3||Math.abs(i)==5&&Math.abs(j)==1))
                box(x+i,65,z+j,1,2,1,"yellow_stained_glass");
        }
        for(int i=-6;i<=6;i++) {
            int y=68+(6-Math.abs(i))/2;
            for(int d:new int[]{-1,1}) {
                if(Math.abs(i)<6) box(x+i,68,z+4*d,1,y-68,1,wall);
                if(Math.abs(i)==4) put(x+i,67,z+5*d,"lantern[hanging=true]");
            }
            box(x+i,y,z-5,1,1,11,i==0?"dark_oak_planks":roof+"_stairs[facing="+(i<0?"east":"west")+"]");
            if(i%2==0) box(x+i,y+1,z-5,1,1,11,"snow_block");
            else box(x+i,y+1,z-5,1,1,11,"snow");
        }
        box(x-5,68,z-3,11,1,7,"spruce_planks");
        box(x-2,63,z+(f==1?5:-7),5,1,3,"oak_planks");
        for(int i:new int[]{-2,2}) {
            box(x+i,64,z+5*f,1,4,1,"spruce_fence");
            put(x+i,64,z+6*f,"spruce_leaves[persistent=true]");
            put(x+i,65,z+6*f,"lantern");
        }
        box(x-2,67,z+(f==1?5:-6),5,1,2,"dark_oak_slab");
        for(int i=-4;i<=4;i++) put(x+i,68,z+5*f,i%2==0?"spruce_leaves[persistent=true]":"red_wool");
        put(x,69,z+5*f,"gold_block");
        put(x,66,z+4*f,color+"_wool");
        for(int i:new int[]{-3,3}) {
            put(x+i,64,z+5*f,"spruce_trapdoor[half=top]");
            put(x+i,65,z+5*f,"potted_spruce_sapling");
        }
        put(x,64,z+4*f,"spruce_door[half=lower,facing="+front+"]");
        put(x,65,z+4*f,"spruce_door[half=upper,facing="+front+"]");
        // Hearth, flue, library, sleeping nook, dining table and tree.
        box(x+3,64,z-3*f,1,9,1,"bricks");
        put(x+3,73,z-3*f,"campfire");
        put(x+3,64,z-2*f,"smoker[lit=true,facing="+front+"]");
        put(x+3,65,z-2*f,"flower_pot");
        for(int i:new int[]{2,4}) box(x+i,64,z-3*f,1,3,1,"bookshelf");
        box(x-2,64,z-1,5,1,3,color+"_carpet");
        put(x,67,z,"lantern[hanging=true]");
        put(x-4,64,z-3*f,color+"_bed[part=head,facing="+back+"]");
        put(x-4,64,z-2*f,color+"_bed[part=foot,facing="+back+"]");
        put(x-3,64,z-3*f,"barrel");
        put(x-3,65,z-3*f,"lantern");
        put(x-4,64,z+2*f,"spruce_log");
        box(x-4,65,z+2*f,1,2,1,"spruce_leaves[persistent=true]");
        put(x-4,67,z+2*f,"glowstone");
        gift(x-3,64,z+2*f,n%2==0);
        put(x+3,64,z+f,"dark_oak_fence");
        put(x+3,65,z+f,"oak_pressure_plate");
        for(int i:new int[]{-1,1}) put(x+3,64,z+f+i,"oak_stairs[facing="+(i==1?"south":"north")+"]");
        box(x-1,64,z-3*f,3,1,1,"spruce_planks");
        put(x-1,65,z-3*f,"potted_poppy");
        put(x+1,65,z-3*f,"cake");
        if(workshop) {
            put(x-3,64,z,"crafting_table");
            put(x+3,64,z+2,"loom");
            for(int k=-1;k<=1;k++) gift(x+k,65,z-3,k==0);
        }
    }
}
