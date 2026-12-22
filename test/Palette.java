package winter;

import java.util.*;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;

public class Palette {
    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        Set<String> palette=new TreeSet<>();
        new Plan(26).chunks.values().forEach(c->c.values().forEach(t->palette.add(t.state())));
        Plan.seams.forEach(seam->palette.add(seam.state()));
        for(String s:palette) BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK,"minecraft:"+s,false);
        System.out.println("Parsed "+palette.size()+" states with the Paper registry");
    }
}
