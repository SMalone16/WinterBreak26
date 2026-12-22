package winter;

import java.nio.charset.StandardCharsets;
import java.util.*;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.boss.*;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.event.world.*;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.*;
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation;
import static winter.Rules.*;
import winter.Rules.Pose;

public final class Winter extends JavaPlugin implements Listener {
    static final String CHANNEL="pawling:winter";
    static final String GLIDE="pawling:runners";
    final Valley valley=new Valley();
    World world;
    Plan map;
    int threshold;
    long tick;
    Pose express=Route.DOCK;
    Workshop shop;
    Deliveries run;
    static final String VOICE="pawling:santa";
    void say(Guest g,String cue){
        if(g.p.getListeningPluginChannels().contains(VOICE))
            g.p.sendPluginMessage(this,VOICE,cue.getBytes(StandardCharsets.UTF_8));
        else tell(g.p,"Santa • "+g.task());
    }
    final Map<Player,Guest> guests=new LinkedHashMap<>();
    final Map<UUID,Integer> trainSeats=new HashMap<>();
    enum Ride { WALK, FLY, SANTA, TRAIN }
    class Guest {
        final Player p;
        final BossBar warmth=Bukkit.createBossBar("Warmth",BarColor.YELLOW,BarStyle.SEGMENTED_10);
        int heat,hits,served,seconds,job,toy,paper,cargo,done,snacks;
        boolean delivered,issued,descended;
        long fall, lastUse=-100, lastLoad=-100, movingUntil;
        final Landing landing=new Landing();
        boolean localMotion() { return p.getListeningPluginChannels().contains(GLIDE); }
        Ride ride=Ride.WALK;
        Guest(Player p) {
            this.p=p;
            heat=read("heat",100); hits=read("hits",0);
            // Old builds counted legitimate mining toward train rides.
            served=Math.min(read("served",0),hits*4/threshold);
            seconds=served>0?read("seconds",0):0;
            job=read("shift",0); toy=read("toy",0); paper=read("paper",0); cargo=read("cargo",0); done=read("done",0);
            warmth.addPlayer(p);
        }
        int read(String key,int def) {
            return p.getPersistentDataContainer().getOrDefault(key(key),PersistentDataType.INTEGER,def);
        }
        void write(String key,int val) {
            p.getPersistentDataContainer().set(key(key),PersistentDataType.INTEGER,val);
        }
        void save() {
            write("heat",heat);write("hits",hits);
            write("seconds",seconds);write("served",served);write("shift",job);write("toy",toy);write("paper",paper);write("cargo",cargo);write("done",done);
        }
        void change(Ride mode) {
            if(mode==Ride.TRAIN||mode==Ride.FLY)run.leave(this);
            trainSeats.remove(p.getUniqueId());
            landing.clear(); movingUntil=0;
            ride=mode;
            p.setFallDistance(0);
            if(!p.isDead()) p.setVelocity(new Vector());
        }
        void mischief() {
            if(naughty(hits) && !naughty(read("hits",0))) tell(p,"Naughty list • help Santa with the gifts!");
            if(seconds==0 && sentence(hits,served,threshold)) {
                served++;seconds=TRAIN_SECONDS;
                boardTrain(this);
                tell(p,"Three minutes on the Merry Express. Enjoy the view!");
            }
            save();
        }
        String task(){return run.task(this);}
        void hud() {
            warmth.setProgress(heat/100.);
            warmth.setColor(heat<=20?BarColor.RED:heat<50?BarColor.BLUE:BarColor.YELLOW);
            warmth.setTitle("❄  Warmth "+heat+"%   •   "+(naughty(hits)?"Naughty":"Nice")+"   •   "+
                    (seconds>0?"Express "+seconds+"s":heat<=20?"Get hot cocoa!":task()));
        }
    }
    NamespacedKey key(String name){return new NamespacedKey(this,name);}
    @Override public ChunkGenerator getDefaultWorldGenerator(String name,String id){return valley;}
    @Override public void onEnable(){
        shop=new Workshop(this);
        run=new Deliveries(this,shop);
        getServer().getPluginManager().registerEvents(shop,this);
        getServer().getPluginManager().registerEvents(run,this);
        getServer().getMessenger().registerOutgoingPluginChannel(this,VOICE);
        saveDefaultConfig(); threshold=Math.max(1,getConfig().getInt("train-threshold",20));
        getServer().getPluginManager().registerEvents(this,this);
        getServer().getMessenger().registerOutgoingPluginChannel(this,CHANNEL);
        getServer().getMessenger().registerOutgoingPluginChannel(this,GLIDE);
        getServer().getScheduler().runTaskTimer(this,this::run,1,1);
    }
    @Override public void onDisable(){
        for(Guest g:guests.values()) {run.leave(g);g.save();g.warmth.removeAll();}
        guests.clear();
    }
    @EventHandler public void init(WorldInitEvent event) {
        World w=event.getWorld();
        if(w.getGenerator()!=valley || world!=null) return;
        world=w; map=valley.plan(w);
        w.setGameRule(GameRules.SPAWN_MOBS,true);
        w.setGameRule(GameRules.RANDOM_TICK_SPEED,3);
        w.setGameRule(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER,0);
        w.setGameRule(GameRules.ADVANCE_WEATHER,false);
        w.setGameRule(GameRules.KEEP_INVENTORY,true);
        w.setGameRule(GameRules.RESPAWN_RADIUS,0);
        w.setGameRule(GameRules.NATURAL_HEALTH_REGENERATION,true);
        w.setGameRule(GameRules.ADVANCE_TIME,true);
        w.setGameRule(GameRules.SPAWN_WANDERING_TRADERS,false);
        w.getWorldBorder().setCenter(0,0); w.getWorldBorder().setSize(480);
        if(w.getFullTime()==0) w.setTime(13200);
        w.setStorm(true); w.setThundering(false); w.setWeatherDuration(Integer.MAX_VALUE);
        w.setDifficulty(Difficulty.NORMAL);
    }
    Location spawn(){return valley.getFixedSpawnLocation(world,null);}
    Location at(Pose q){return new Location(world,q.x(),q.y(),q.z(),(float)q.yaw(),0);}
    boolean near(Player p,Pose q,double range){return q!=null&&p.getWorld()==world&&p.getLocation().distanceSquared(at(q))<=range*range;}
    void home(Guest g){run.leave(g);g.change(Ride.WALK);g.p.teleport(spawn());}
    void tell(Player p,String msg){p.sendMessage(Component.text("❆  "+msg,NamedTextColor.GOLD));}
    void bell(Player p){p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_CHIME,.8f,1.6f);}
    void guide(Guest g){
        tell(g.p,"Lantern Hollow • /village returns here. Right-click stalls for warm food and cocoa.");
        tell(g.p,"Rink • W glide, WW race, A/D turn, S brake, SS stop. Space jumps. Spin in the air and land within 30° forward or backward.");
        tell(g.p,"Mine and build from |X| or |Z| 58 onward. The workshop and green depot are protected.");
        tell(g.p,"/sleigh or /slay on flat ground • /ride near the train. Turn toward the red awning at −9, 25 and ring Santa’s bell.");
        tell(g.p,"Snowball hits "+g.hits+" • "+g.task());
    }
    @EventHandler public void join(PlayerJoinEvent e){
        Player p=e.getPlayer();
        if(world==null||p.getWorld()!=world)return;
        if(p.getGameMode()!=GameMode.SURVIVAL)p.setGameMode(GameMode.SURVIVAL);
        Guest g=new Guest(p); guests.put(p,g);
        if(g.read("kit",0)==0) {
            p.getInventory().addItem(new ItemStack(Material.SNOWBALL,16));
            g.write("kit",1);
        }
        home(g);
        if(g.seconds>0)boardTrain(g);
        g.hud();guide(g);
    }
    @EventHandler public void leave(PlayerQuitEvent e) {
        Guest g=guests.remove(e.getPlayer());
        if(g==null)return;
        run.leave(g);g.save();g.warmth.removeAll();g.change(Ride.WALK);
    }
    @EventHandler public void respawn(PlayerRespawnEvent e) {
        Guest g=guests.get(e.getPlayer());
        if(g==null)return;
        run.leave(g);e.setRespawnLocation(spawn());g.heat=100;g.fall=0;g.change(Ride.WALK);
        if(g.seconds>0)boardTrain(g);
    }
    @EventHandler public void portal(PlayerPortalEvent e){if(guests.containsKey(e.getPlayer()))e.setCancelled(true);}
    @EventHandler public void sleep(PlayerBedEnterEvent e){if(guests.containsKey(e.getPlayer())) e.setCancelled(true);}
    @EventHandler public void snow(BlockFormEvent e) {
        if(e.getBlock().getWorld()==world && (e.getNewState().getType()==Material.SNOW || e.getNewState().getType()==Material.ICE))e.setCancelled(true);
    }
    boolean protectedAt(Location l) {
        return l.getWorld()==world && map.protectedArea(l.getBlockX(),l.getBlockZ());
    }
    @EventHandler public void hunger(FoodLevelChangeEvent e){
        Guest g=guests.get(e.getEntity());
        if(g!=null && (g.ride!=Ride.WALK || protectedAt(g.p.getLocation()))
                && e.getFoodLevel()<g.p.getFoodLevel())e.setCancelled(true);
    }
    @EventHandler public void spawnMob(CreatureSpawnEvent e){
        if(e.getEntity() instanceof Enemy && protectedAt(e.getLocation()))e.setCancelled(true);
    }
    @EventHandler public void explosion(EntityExplodeEvent e){
        if(e.getLocation().getWorld()==world)e.blockList().removeIf(b->map.protectedArea(b.getX(),b.getZ()));
    }
    @EventHandler public void explosion(BlockExplodeEvent e){
        if(e.getBlock().getWorld()==world)e.blockList().removeIf(b->map.protectedArea(b.getX(),b.getZ()));
    }
    @EventHandler public void harm(EntityDamageEvent e) {
        if(e.getEntity().getWorld()!=world)return;
        Guest g=guests.get(e.getEntity());
        if(g==null)return;
        if(e instanceof EntityDamageByEntityEvent attack) {
            Entity source=attack.getDamager();
            if(source instanceof Player || source instanceof Projectile shot && shot.getShooter() instanceof Player
                    || protectedAt(g.p.getLocation()) || g.ride!=Ride.WALK)e.setCancelled(true);
        }
        if(e.getCause()==EntityDamageEvent.DamageCause.FALL &&
                (g.ride!=Ride.WALK || protectedAt(g.p.getLocation())))e.setCancelled(true);
    }
    @EventHandler public void upgrade(ChunkLoadEvent e){
        if(e.getWorld()!=world)return;
        Chunk c=e.getChunk();
        var tiles=map.retrofit.get(Plan.key(c.getX(),c.getZ()));
        if(tiles==null||c.getPersistentDataContainer().has(key("roofs")))return;
        if(!e.isNewChunk())for(var t:tiles){
            Block b=c.getBlock(t.x()&15,t.y(),t.z()&15);
            if(b.getState() instanceof org.bukkit.block.Container container&&!container.getInventory().isEmpty())continue;
            b.setBlockData(Bukkit.createBlockData("minecraft:"+t.state()),false);
        }
        c.getPersistentDataContainer().set(key("roofs"),PersistentDataType.INTEGER,1);
    }
    // Close the old fishing holes when their protected chunks first load.
    // Preserve any nonempty chest and leave all wilderness builds alone.
    @EventHandler public void rink(ChunkLoadEvent e) {
        if(e.getWorld()!=world || e.isNewChunk())return;
        Chunk c=e.getChunk();
        if(c.getZ()!=-2 || (c.getX()!=0 && c.getX()!=-1))return;
        for(int x=5;x<=7;x++)for(int z=-19;z<=-17;z++){
            Block b=c.getBlock((c.getX()==0?x:-x)&15,63,z&15);
            if(b.getType()==Material.WATER || b.getType()==Material.ICE)b.setType(Material.PACKED_ICE,false);
        }
        if(c.getX()==0){
            Block b=c.getBlock(0,64,(-19)&15);
            if(b.getState() instanceof org.bukkit.block.Chest chest && chest.getBlockInventory().isEmpty())
                b.setType(Material.AIR,false);
        }
    }
    @EventHandler(ignoreCancelled=true) public void hit(ProjectileHitEvent e) {
        if(e.getEntity() instanceof Snowball ball && ball.getShooter() instanceof Player p &&
                e.getHitEntity() instanceof Player other && !other.equals(p) && guests.containsKey(other)) {
            Guest g=guests.get(p);
            if(g!=null){g.hits++;g.mischief();}
        }
    }
    @EventHandler public void throwBall(ProjectileLaunchEvent e){
        if(e.getEntity().getShooter() instanceof Player p && guests.containsKey(p) && (guests.get(p).seconds>0||guests.get(p).ride==Ride.SANTA))e.setCancelled(true);
    }
    @EventHandler public void protect(BlockBreakEvent e) {
        Guest g=guests.get(e.getPlayer()); if(g==null)return;
        Block b=e.getBlock();int x=b.getX(),z=b.getZ();
        if(g.ride!=Ride.WALK || map.protectedArea(x,z)) e.setCancelled(true);
    }
    @EventHandler public void place(BlockPlaceEvent e) {
        Guest g=guests.get(e.getPlayer());if(g==null)return;
        Block b=e.getBlock();int x=b.getX(),z=b.getZ();
        if(shop.id(e.getItemInHand())!=0||g.ride!=Ride.WALK || map.protectedArea(x,z))e.setCancelled(true);
    }
    void vendors(){
        for(var s:map.shops){
            Location l=new Location(world,s.x()+.5,64,s.z()+.5,s.z()==8?0:180,0);
            if(!world.isChunkLoaded(s.x()>>4,s.z()>>4)) continue;
            if(!world.getNearbyEntitiesByType(Villager.class,l,2).isEmpty())continue;
            world.spawn(l,Villager.class,v->{
                v.setAI(false);v.setInvulnerable(true);v.setCollidable(false);v.setSilent(true);
                v.setPersistent(false);v.setVillagerType(Villager.Type.SNOW);v.setProfession(Villager.Profession.BUTCHER);
                v.customName(Component.text(s.name()+" • Free",NamedTextColor.GOLD));v.setCustomNameVisible(true);
            });
        }
    }
    @EventHandler public void merchant(PlayerInteractEntityEvent e){
        Guest g=guests.get(e.getPlayer());
        if(g==null||!(e.getRightClicked() instanceof Villager v))return;
        e.setCancelled(true);
        if(e.getHand()!=EquipmentSlot.HAND)return;
        for(var s:map.shops)if(Math.hypot(s.x()-v.getX(),s.z()-v.getZ())<2)serve(g,s.name());
    }
    void serve(Guest g,String name) {
        if(tick-g.lastUse<10 || g.seconds>0)return;
        g.lastUse=tick;
        switch(name){
            case "Cocoa" -> treat(g,Material.HONEY_BOTTLE,"Peppermint hot chocolate",60);
            case "Bakery" -> treat(g,Material.COOKIE,"Warm gingerbread",25);
            default -> treat(g,Material.BAKED_POTATO,"Hearth-roasted potato",45);
        }
    }
    void treat(Guest g,Material mat,String title,int heat){
        treat(g,mat,title,heat,0);
    }
    void treat(Guest g,Material mat,String title,int heat,int id){
        ItemStack item=id==0?new ItemStack(mat):shop.item(mat,title,id);
        item.editMeta(m->{
            m.displayName(Component.text(title,NamedTextColor.GOLD));
            m.getPersistentDataContainer().set(key("warm"),PersistentDataType.INTEGER,heat);
            m.lore(List.of(Component.text("+"+heat+" warmth"+(mat==Material.HONEY_BOTTLE?" • full heal":""),NamedTextColor.YELLOW)));
        });
        item.setData(DataComponentTypes.FOOD,FoodProperties.food().nutrition(5).saturation(5).canAlwaysEat(true));
        item.setData(DataComponentTypes.CONSUMABLE,Consumable.consumable().consumeSeconds(1.2f)
                .animation(mat==Material.HONEY_BOTTLE||mat==Material.MILK_BUCKET?ItemUseAnimation.DRINK:ItemUseAnimation.EAT));
        if(mat==Material.HONEY_BOTTLE||mat==Material.MILK_BUCKET)item.unsetData(DataComponentTypes.USE_REMAINDER);
        if(g.p.getInventory().addItem(item).isEmpty()) {bell(g.p);tell(g.p,"Enjoy your "+title+"! Hold use to eat or drink.");}
        else tell(g.p,"Make space in your inventory.");
    }
    @EventHandler(ignoreCancelled=true) public void consume(PlayerItemConsumeEvent e) {
        Guest g=guests.get(e.getPlayer()); if(g==null)return;
        int heat=e.getItem().getPersistentDataContainer().getOrDefault(key("warm"),PersistentDataType.INTEGER,0);
        if(heat==0)return;
        run.snack(g,shop.id(e.getItem()));
        g.heat=Math.min(100,g.heat+heat);
        if(e.getItem().getType()==Material.HONEY_BOTTLE)g.p.setHealth(g.p.getAttribute(Attribute.MAX_HEALTH).getValue());
        g.hud();bell(g.p);
    }
    void work(Guest g) {
        if(g.ride!=Ride.WALK || run.visiting(g) || tick-g.lastUse<10)return;
        if(!near(g.p,santa(),6)&&!near(g.p,new Pose(map.wx+.5,64,map.wz+.5,0),6))return;
        g.lastUse=tick;bell(g.p);shop.kit(g);
    }
    @EventHandler public void interact(PlayerInteractEvent e) {
        Guest g=guests.get(e.getPlayer());
        if(g==null)return;
        if(g.seconds>0){e.setCancelled(true);return;}
        if(!e.getAction().isRightClick())return;
        if(e.getHand()!=EquipmentSlot.HAND){
            if(shop.id(e.getItem())>0&&shop.id(e.getItem())<40)e.setCancelled(true);
            return;
        }
        Block b=e.getClickedBlock();Player p=g.p;
        if(g.ride==Ride.SANTA){e.setCancelled(true);return;}
        if(g.ride==Ride.WALK&&run.use(g,b)){e.setCancelled(true);return;}
        if(shop.id(e.getItem())>0&&shop.id(e.getItem())<40&&!shop.table(b)){
            e.setCancelled(true);return;
        }
        if(b==null)return;
        int x=b.getX(),z=b.getZ();
        for(var s:map.shops)if(Math.abs(x-s.x())<=3&&Math.abs(z-s.z())<=2&&b.getY()>=64) {
            e.setCancelled(true);serve(g,s.name());return;
        }
    }
    Pose santa(){return new Pose(-8.5,64,26.55,180);}
    Pose car(int i){return train(tick*.22-5.5*i);}
    void boardTrain(Guest g) {
        g.change(Ride.TRAIN);
        trainSeats.put(g.p.getUniqueId(),seat(trainSeats.values(),20));
        g.heat=100;
    }
    @Override public boolean onCommand(CommandSender sender,Command command,String alias,String[] args){
        if(!(sender instanceof Player p))return true;
        Guest g=guests.get(p); if(g==null)return true;
        if(command.getName().equals("winter")){guide(g);return true;}
        if(g.seconds>0){tell(p,"Express ride • "+g.seconds+"s remaining");return true;}
        if(g.ride==Ride.SANTA){tell(p,"Walk off the gold when Santa lands.");return true;}
        if(command.getName().equals("work")){work(g);return true;}
        if(command.getName().equals("village")){home(g);return true;}
        if(g.ride==Ride.TRAIN) {home(g);return true;}
        if(command.getName().equals("sleigh")){
            if(!g.localMotion()){tell(p,"Reload the TigerCraft browser to use the sleigh.");return true;}
            if(g.ride==Ride.FLY){
                if(!canPark(p.isOnGround(),tick,g.movingUntil)){
                    tell(p,"Descend onto level ground and hold S until stopped.");return true;
                }
                g.change(Ride.WALK);frame(g);tell(p,"Parked. Back on foot.");return true;
            }
            if(!p.isOnGround() || p.isInWater() || p.isInsideVehicle() || g.fall>tick){
                tell(p,"Stand on level ground with a clear runway first.");return true;
            }
            g.change(Ride.FLY);
            frame(g);bell(p);
            tell(p,"Try crossing the rink east-west • W to roll • Space at 17 blocks/s • A/D bank • look to pitch • S to slow");
            tell(p,"Descend, level out and brake on the ground. /sleigh when stopped to exit.");
            return true;
        }
        if(g.ride==Ride.FLY){tell(p,"Park the sleigh before boarding.");return true;}
        for(int i=0;i<=5;i++) if(near(p,car(i),7)){
            boardTrain(g);tell(p,"All aboard! /board again to leave.");return true;
        }
        tell(p,"Use /board near the Merry Express. Walk onto gold to ride with Santa.");
        return true;
    }
    void ride(Guest g){
        Player p=g.p;
        if(g.ride==Ride.FLY){
            Location l=p.getLocation();
            if(p.isInWater() || !g.localMotion()){
                g.change(Ride.WALK);frame(g);return;
            }
            if(tick%4==0)world.spawnParticle(g.done>0?Particle.END_ROD:Particle.SNOWFLAKE,l,3,.35,.08,.35,.005);
        }else if(g.ride==Ride.TRAIN&&tick%2==0){
            int i=trainSeats.get(p.getUniqueId());
            Pose q=car(1+i/4).offset(i%2==0?-.5:.5,.55,i%4<2?-.85:.85);
            Location to=at(q);
            if(p.getLocation().distanceSquared(to)<16){to.setYaw(p.getYaw());to.setPitch(p.getPitch());}
            p.teleport(to);
        }
        p.setFallDistance(0);
    }
    void wipe(Guest g){
        if(g.fall>tick || g.ride!=Ride.WALK || g.p.isDead())return;
        Player p=g.p;
        g.landing.clear();g.fall=tick+30;
        p.setHealth(Math.max(0,p.getHealth()-4));
        world.spawnParticle(Particle.SNOWFLAKE,p.getLocation(),32,.5,.3,.5,.13);
        p.playSound(p.getLocation(),Sound.BLOCK_GLASS_BREAK,.65f,.65f);
        tell(p,"Wipeout! −2 hearts");
    }
    // Read actual takeoff and touchdown packets, including when network jitter
    // batches several positions into one server tick. Never steer a local client
    // back toward a stale heading or overwrite its collision-resolved velocity.
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void movement(PlayerMoveEvent event) {
        Guest g=guests.get(event.getPlayer());
        if(g==null || !event.hasChangedPosition() || !g.localMotion())return;
        Location from=event.getFrom(),to=event.getTo();
        if(g.ride==Ride.FLY){
            if(Math.hypot(to.getX()-from.getX(),to.getZ()-from.getZ())>.075)g.movingUntil=tick+4;
            return;
        }
        if(g.ride!=Ride.WALK || g.fall>tick)return;
        if(to.getWorld()!=world || from.getWorld()!=world || from.distanceSquared(to)>16){
            g.landing.clear();return;
        }
        double dy=to.getY()-from.getY();
        if(!g.landing.active && dy>.18 && from.clone().subtract(0,.08,0).getBlock().getType()==Material.PACKED_ICE){
            g.landing.launch(from.getYaw(),tick);
        }
        if(!g.landing.active)return;
        if(tick-g.landing.tick>60 || to.getBlock().isLiquid()){g.landing.clear();return;}
        if(dy<=0 && to.clone().subtract(0,.012,0).getBlock().isSolid()
                && g.landing.touchdown(to.getYaw()))wipe(g);
    }
    void skate(Guest g){
        if(tick%5!=0 || !g.localMotion() || g.fall>tick)return;
        Player p=g.p;
        if(p.getCurrentInput().isForward() && p.getLocation().subtract(0,.08,0).getBlock().getType()==Material.PACKED_ICE)
            world.spawnParticle(Particle.SNOWFLAKE,p.getLocation(),2,.1,.05,.1,.015);
    }
    void run(){
        if(world==null)return;
        tick++;
        if(guests.isEmpty()&&run.route.idle())return;
        run.tick();
        if(tick%40==1)vendors();
        if(tick%5==0) {
            Pose chimney=car(0).offset(0,3.3,1.62);
            if(world.isChunkLoaded((int)Math.floor(chimney.x())>>4,(int)Math.floor(chimney.z())>>4))
                world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE,at(chimney),2,.12,.10,.12,.015);
        }
        for(Guest g:guests.values()){
            Player p=g.p;if(p.isDead()||p.getWorld()!=world)continue;
            if(tick%20==0){
                if(g.seconds>0&&--g.seconds==0){home(g);g.save();tell(p,"End of the line. Welcome back!");}
                if(tick%100==0) {
                    if(g.ride==Ride.TRAIN||g.ride==Ride.SANTA)g.heat=100;
                    else if(g.heat>0)g.heat--;
                    else p.setHealth(Math.max(0,p.getHealth()-2));
                    g.save();
                }
                g.hud();
            }
            if(p.isDead())continue;
            if(g.ride==Ride.WALK)skate(g);else ride(g);
        }
        if(tick%2==0) for(Guest g:guests.values()) frame(g);
    }
    static int centi(double d){return (int)Math.round(100*d);}
    void row(StringBuilder b,String id,Pose q){
        b.append('\n').append(id).append(' ').append(centi(q.x())).append(' ').append(centi(q.y()))
                .append(' ').append(centi(q.z())).append(' ').append(centi(q.yaw()));
    }
    void frame(Guest g){
        Player p=g.p;
        String channel=g.localMotion()?GLIDE:CHANNEL;
        if(!p.getListeningPluginChannels().contains(channel)||p.getWorld()!=world)return;
        StringBuilder b=new StringBuilder();
        // Retain the old yaw and broken-block fields for snapshot compatibility.
        b.append(g.ride).append(" - ").append(g.seconds).append(' ').append(g.heat)
                .append(' ').append(g.hits).append(" 0 ").append(g.task());
        Pose target=run.target(g);
        if(target!=null)row(b,"target",target);
        if(near(p,express,88))row(b,"north",express);
        if(run.route.leg==0&&!run.route.flying&&near(p,santa(),90))row(b,"santa",santa());
        if(near(p,new Pose(map.wx+.5,64,map.wz+.5,0),18))row(b,"elf",new Pose(map.wx+.5,64,map.wz+.5,0));
        if(g.ride==Ride.SANTA)row(b,"seat",run.seat(run.deck.get(p.getUniqueId())));
        if(run.route.leg==0&&!run.route.flying&&g.job==Workshop.READY&&near(p,express,24))
            row(b,"parcel"+g.paper,new Pose(-2.5,65,26.5,0));
        for(var h:map.homes){
            if(Math.hypot(p.getX()-h.x(),p.getZ()-h.z())>=24)continue;
            boolean here=run.visiting(g)&&h.equals(run.route.house(map,run.route.leg));
            Integer color=run.gifts.get(h.x()*100+h.z());
            if(here && g.delivered)color=g.paper;
            if(here && !g.delivered && g.cargo>0)color=null;
            if(!here||g.snacks!=3)row(b,"treats"+(here?g.snacks:0),
                    new Pose(h.x()+3.5,65.51,h.z()+3*Integer.signum(h.z())+.5,0));
            if(color!=null)
                row(b,"parcel"+color,new Pose(h.x()-2.5,64.08,h.z()+2*Integer.signum(h.z())+.5,0));
        }
        for(int i=0;i<=5;i++)if(near(p,car(i),55))row(b,"rail"+i,car(i));
        for(Guest other:guests.values()){
            Player op=other.p;
            if(op.getWorld()!=world||op.getLocation().distanceSquared(p.getLocation())>4096)continue;
            if(other.ride==Ride.FLY)row(b,"fly"+op.getEntityId(),new Pose(op.getX(),op.getY(),op.getZ(),op.getYaw()));
            if(other.fall>tick)row(b,"fall"+op.getEntityId(),new Pose(op.getX(),op.getY(),op.getZ(),other.fall-tick));
        }
        // Send static details separately, only to players within viewing distance.
        if(tick%20==0){
            StringBuilder detail=new StringBuilder("lights");
            if(near(p,santa(),34))row(detail,"Workshop",new Pose(-8.5,67.2,22.95,180));
            for(var tree:map.lights)if(Math.hypot(tree.x()-p.getX(),tree.z()-p.getZ())<55)
                row(detail,"fir"+tree.size(),new Pose(tree.x()+.5,64,tree.z()+.5,0));
            for(var figure:map.people)if(Math.hypot(figure.x()-p.getX(),figure.z()-p.getZ())<42)
                row(detail,figure.name(),new Pose(figure.x()+.5,64,figure.z()+.5,figure.x()>0?90:-90));
            for(var stall:map.shops)if(Math.hypot(stall.x()-p.getX(),stall.z()-p.getZ())<38)
                row(detail,stall.name(),new Pose(stall.x()+.5,67.6,stall.z()+.5+(stall.z()==8?2.53:-2.53),stall.z()==8?0:180));
            if(Math.hypot(p.getX(),48-p.getZ())<46)row(detail,"Station",new Pose(.5,68.5,47.93,180));
            for(var home:map.homes)if(Math.hypot(home.x()-p.getX(),home.z()-p.getZ())<45)
                row(detail,"eave",new Pose(home.x()+.5,67,home.z()+.5+Math.signum(-home.z())*2.1,0));
            p.sendPluginMessage(this,channel,detail.toString().getBytes(StandardCharsets.UTF_8));
        }
        p.sendPluginMessage(this,channel,b.toString().getBytes(StandardCharsets.UTF_8));
    }
}
