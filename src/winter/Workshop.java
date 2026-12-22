package winter;

import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import winter.Winter.Guest;

final class Workshop implements Listener {
    static final int BUILD=1, WRAP=2, LOAD=3, READY=4;
    final Winter w;
    final NamespacedKey tag;
    final ItemStack[] parts, toys, papers;
    final String[] toyNames={"Rocking horse","Toy train","Scarlet kite"};
    final String[] prints={"Peppermint stripe","Holly & gold","Midnight snow"};
    final String[][] patterns={{"W  ","PR ","  S"},{"R  ","WPS","   "},{" R ","S W"," P "}};
    final Map<UUID,Inventory> looms=new HashMap<>();
    Workshop(Winter w){
        this.w=w;
        tag=w.key("workshop");
        parts=new ItemStack[]{item(Material.SPRUCE_PLANKS,"Spruce",1),item(Material.STICK,"Axle",2),
                item(Material.RED_WOOL,"Scarlet felt",3),item(Material.WHITE_WOOL,"Soft fleece",4)};
        toys=new ItemStack[]{item(Material.LEATHER_HORSE_ARMOR,toyNames[0]+" • twin set",10),
                item(Material.MINECART,toyNames[1]+" • twin set",11),item(Material.FEATHER,toyNames[2]+" • twin set",12)};
        papers=new ItemStack[]{item(Material.RED_GLAZED_TERRACOTTA,prints[0],20),
                item(Material.GREEN_GLAZED_TERRACOTTA,prints[1],21),item(Material.LIGHT_BLUE_GLAZED_TERRACOTTA,prints[2],22)};
        for(int i=0;i<3;i++){
            var recipe=new ShapedRecipe(w.key("toy_"+i),toys[i]).shape(patterns[i]);
            for(int j=0;j<4;j++)recipe.setIngredient("PSRW".charAt(j),new RecipeChoice.ExactChoice(parts[j]));
            if(!Bukkit.addRecipe(recipe))throw new IllegalStateException("Cannot register toy "+i);
        }
    }
    ItemStack item(Material m,String name,int id){
        ItemStack stack=new ItemStack(m);
        stack.editMeta(meta->{
            meta.displayName(Component.text(name,NamedTextColor.GOLD));
            meta.getPersistentDataContainer().set(tag,PersistentDataType.INTEGER,id);
        });
        return stack;
    }
    int id(ItemStack item){return item==null?0:item.getPersistentDataContainer().getOrDefault(tag,PersistentDataType.INTEGER,0);}
    ItemStack present(Guest g,int count){
        var box=item(papers[g.paper].getType(),toyNames[g.toy]+" • "+prints[g.paper],30+g.toy*3+g.paper);
        box.setAmount(count);
        box.editMeta(m->m.setEnchantmentGlintOverride(true));
        return box;
    }
    boolean table(Block b){
        if(b==null||b.getWorld()!=w.world||b.getY()!=64)return false;
        int x=b.getX(),z=b.getZ();
        return x==-11&&z==25 || x==w.map.wx-3&&z==w.map.wz;
    }
    void kit(Guest g){
        if(g.job>=READY){w.tell(g.p,g.task());return;}
        var inv=g.p.getInventory();
        List<ItemStack> missing=new ArrayList<>();
        if(g.job<=BUILD){
            for(int i=0;i<parts.length;i++){
                int need=1;
                for(var stack:inv.getContents())if(parts[i].isSimilar(stack))need-=stack.getAmount();
                if(need>0)missing.add(parts[i].clone());
            }
        }else{
            ItemStack expected=g.job==WRAP?toys[g.toy]:present(g,2);
            if(!inv.containsAtLeast(expected,expected.getAmount())) {
                inv.removeItem(expected);
                missing.add(expected.clone());
            }
        }
        if(Arrays.stream(inv.getStorageContents()).filter(Objects::isNull).count()<missing.size()){
            w.tell(g.p,"Clear "+missing.size()+" slots and ring the bell again.");return;
        }
        missing.forEach(s->inv.addItem(s));
        if(g.job<=BUILD){
            g.job=BUILD;
            for(int i=0;i<3;i++)g.p.discoverRecipe(w.key("toy_"+i));
            w.tell(g.p,"Use one of each • P plank, S stick, R red, W white. Dots are empty squares.");
            for(int i=0;i<3;i++)w.tell(g.p,toyNames[i]+"   "+String.join(" / ",patterns[i]).replace(' ','.'));
        }
        g.save();g.hud();w.say(g,g.job==BUILD?"welcome":g.job==WRAP?"wrap":"load");
    }
    @EventHandler public void preview(PrepareItemCraftEvent e){
        var inv=e.getInventory();
        if(Arrays.stream(inv.getMatrix()).noneMatch(i->id(i)!=0))return;
        Guest g=w.guests.get(e.getView().getPlayer());
        int result=id(inv.getResult());
        if(g==null||g.job!=BUILD||result<10||result>12||inv.getLocation()==null||!table(inv.getLocation().getBlock()))
            inv.setResult(null);
    }
    @EventHandler(ignoreCancelled=true) public void craft(CraftItemEvent e){
        int toy=id(e.getCurrentItem())-10;
        if(toy<0||toy>2)return;
        Guest g=w.guests.get(e.getWhoClicked());
        if(g==null||g.job!=BUILD||g.ride!=Winter.Ride.WALK||e.getInventory().getLocation()==null||
                !table(e.getInventory().getLocation().getBlock())||e.getClick().isKeyboardClick()||
                e.getAction()==InventoryAction.DROP_ONE_SLOT||e.getAction()==InventoryAction.DROP_ALL_SLOT){
            e.setCancelled(true);return;
        }
        // Commit only after Paper has moved the real output to the cursor or inventory.
        Bukkit.getScheduler().runTask(w,()->{
            if(w.guests.get(g.p)==g && g.job==BUILD && (id(g.p.getItemOnCursor())==10+toy||
                    g.p.getInventory().containsAtLeast(toys[toy],1))){
                g.job=WRAP;g.toy=toy;g.save();g.hud();w.bell(g.p);w.say(g,"wrap");
            }
        });
    }
    void loom(Guest g){
        if(g.job!=WRAP){w.tell(g.p,g.task());return;}
        Inventory menu=Bukkit.createInventory(null,9,Component.text("Choose wrapping paper"));
        for(int i=0;i<3;i++)menu.setItem(2+i*2,papers[i]);
        g.p.openInventory(menu);
        looms.put(g.p.getUniqueId(),menu);
    }
    @EventHandler public void drag(InventoryDragEvent e){
        if(e.getInventory().equals(looms.get(e.getWhoClicked().getUniqueId())))e.setCancelled(true);
    }
    @EventHandler public void close(InventoryCloseEvent e){
        looms.remove(e.getPlayer().getUniqueId(),e.getInventory());
    }
    @EventHandler public void select(InventoryClickEvent e){
        if(!e.getInventory().equals(looms.get(e.getWhoClicked().getUniqueId())))return;
        e.setCancelled(true);
        Guest g=w.guests.get(e.getWhoClicked());
        if(g==null||g.job!=WRAP||g.ride!=Winter.Ride.WALK||!(e.getClick()==ClickType.LEFT||e.getClick()==ClickType.RIGHT))return;
        int slot=e.getRawSlot();
        if(slot!=2&&slot!=4&&slot!=6)return;
        var inv=g.p.getInventory();
        int index=inv.first(toys[g.toy]);
        if(index<0){w.tell(g.p,"Bring your twin set. Ring the bell to replace lost pieces.");return;}
        g.paper=slot/2-1;
        inv.setItem(index,present(g,2));
        g.job=LOAD;g.save();g.hud();w.bell(g.p);w.say(g,"load");
        Bukkit.getScheduler().runTask(w,()->{
            if(g.p.getOpenInventory().getTopInventory().equals(e.getInventory()))g.p.closeInventory();
        });
    }
    @EventHandler public void drop(PlayerDropItemEvent e){
        if(id(e.getItemDrop().getItemStack())!=0)e.setCancelled(true);
    }
}
