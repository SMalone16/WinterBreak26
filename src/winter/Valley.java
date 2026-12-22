package winter;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.*;
import org.bukkit.block.Biome;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.*;

final class Valley extends ChunkGenerator {
    private volatile Plan layout;
    private final Map<String,BlockData> states=new ConcurrentHashMap<>();
    synchronized Plan plan(WorldInfo world) {
        if(layout==null) layout=new Plan(world.getSeed());
        return layout;
    }
    private BlockData state(String id) {
        return states.computeIfAbsent(id,s->Bukkit.createBlockData("minecraft:"+s));
    }
    @Override public BiomeProvider getDefaultBiomeProvider(WorldInfo world) {
        return new BiomeProvider(){
            public Biome getBiome(WorldInfo w,int x,int y,int z){return Biome.SNOWY_TAIGA;}
            public List<Biome> getBiomes(WorldInfo w){return List.of(Biome.SNOWY_TAIGA);}
        };
    }
    @Override public Location getFixedSpawnLocation(World w,Random rng){return new Location(w,.5,64,23.5,180,0);}
    @Override public int getBaseHeight(WorldInfo w,Random r,int x,int z,HeightMap map){return plan(w).ground(x,z)+1;}
    @Override public void generateNoise(WorldInfo w,Random r,int cx,int cz,ChunkData data) {
        Plan p=plan(w);
        int bx=cx*16,bz=cz*16;
        data.setRegion(0,w.getMinHeight(),0,16,w.getMinHeight()+1,16,Material.BEDROCK);
        data.setRegion(0,w.getMinHeight()+1,0,16,59,16,Material.STONE);
        for(int i=0;i<16;i++) for(int j=0;j<16;j++){
            int h=p.ground(bx+i,bz+j);
            data.setRegion(i,59,j,i+1,h,j+1,Material.DIRT);
            data.setBlock(i,h,j,Material.SNOW_BLOCK);
        }
        p.ores(cx,cz,(x,y,z,ore)->data.setBlock(x,y,z,state(ore)));
        // A deterministic forest grid with a halo so branches meet across chunk borders.
        for(int gx=(bx-6)>>3;gx<=(bx+21)>>3;gx++) for(int gz=(bz-6)>>3;gz<=(bz+21)>>3;gz++){
            Random rng=new Random(w.getSeed() ^ (gx*341873128712L+gz*132897987541L));
            int x=gx*8+rng.nextInt(5), z=gz*8+rng.nextInt(5);
            if(Math.max(Math.abs(x),Math.abs(z))<61||p.workshop(x,z)||p.reserve(x,z)||rng.nextInt(6)==0) continue;
            int h=6+rng.nextInt(7),base=p.ground(x,z)+1;
            for(int k=2;k<h;k++){
                int radius=Plan.radius(h,k);
                for(int i=Math.max(0,x-bx-radius);i<=Math.min(15,x-bx+radius);i++)
                    for(int j=Math.max(0,z-bz-radius);j<=Math.min(15,z-bz+radius);j++) {
                        int dx=bx+i-x,dz=bz+j-z;
                        if(dx*dx+dz*dz>radius*radius+1) continue;
                        data.setBlock(i,base+k,j,state("spruce_leaves[persistent=true]"));
                        if(k%3==2) data.setBlock(i,base+k+1,j,Material.SNOW);
                    }
            }
            if((x>>4)==cx&&(z>>4)==cz) {
                data.setRegion(x&15,base,z&15,(x&15)+1,base+h-1,(z&15)+1,Material.SPRUCE_LOG);
                data.setBlock(x&15,base+h,z&15,Material.SNOW);
            }
        }
        var tiles=p.chunks.get(Plan.key(cx,cz));
        if(tiles!=null) for(var t:tiles.values()) data.setBlock(t.x()&15,t.y(),t.z()&15,state(t.state()));
    }
}
