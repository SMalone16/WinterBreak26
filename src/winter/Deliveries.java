package winter;

import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.inventory.*;
import winter.Winter.Guest;
import winter.Rules.Pose;
import static winter.Workshop.*;

final class Deliveries implements Listener {
    final Winter w;
    final Workshop shop;
    final Route route=new Route();
    final Map<UUID,Integer> deck=new LinkedHashMap<>();
    final Set<UUID> party=new HashSet<>(), returned=new HashSet<>();
    final Map<UUID,Interaction> mounts=new HashMap<>();
    final Map<Integer,Integer> gifts=new HashMap<>();
    Deliveries(Winter w,Workshop shop){this.w=w;this.shop=shop;}
    UUID key(Guest g){return g.p.getUniqueId();}
    boolean aboard(Guest g){return deck.containsKey(key(g));}
    boolean visiting(Guest g){return !route.flying&&route.leg>0&&party.contains(key(g));}
    boolean ready(Guest g){return route.leg==0?g.job==READY:party.contains(key(g));}
    String task(Guest g){
        if(g.ride==Winter.Ride.SANTA)return route.leg==2?"Flying home":"Flying to "+route.house(w.map,route.leg+1).name()+" cottage";
        if(returned.contains(key(g)))return "Home • step off the gold before riding again";
        if(!route.flying && ready(g)){
            if(route.idle())return "Return to the barrel at −3, 26 • "+g.cargo+" aboard";
            String time=" • Santa leaves in "+route.left(w.tick)+"s";
            if(aboard(g))return (visiting(g)&&g.cargo>0&&!g.delivered?"Step off • chimney between lanterns":"Aboard • walk off to leave")+time;
            if(visiting(g)){
                if(g.delivered)return (g.p.getY()>=72?"Back on the gold!":switch(g.snacks){
                    case 3 -> "Back up the ladder!";
                    case 1 -> "Hold use to drink the milk";
                    case 2 -> "Hold use to eat the cookie";
                    default -> "Treats at the table • climb back up";
                })+time;
                if(g.cargo>0)return (g.descended?"Use the gold rug by the tree":"Down the lit chimney")+time;
                return "Ride home • stay on gold"+time;
            }
            return (deck.size()>=6?"Full • wait for next ride":"Stand on gold at 0, 26")+time;
        }
        return switch(g.job){
            case BUILD->"Craft a twin set • table at −11, 25";
            case WRAP->"Choose paper at the loom • −7, 25";
            case LOAD->"Load both gifts • barrel at −3, 26";
            case READY->"Gifts saved • next ride from the square";
            default->"Ring Santa’s bell at −9, 25"+(g.done>0?" • Delivered × "+g.done:"");
        };
    }
    Pose target(Guest g){
        if(g.ride!=Winter.Ride.WALK)return null;
        if(visiting(g)){
            var h=route.house(w.map,route.leg);
            int side=Integer.signum(h.z());
            if((aboard(g)&&g.delivered) || (g.cargo==0&&!g.delivered))return w.express;
            if(g.delivered&&g.snacks!=3&&g.p.getY()<68)return new Pose(h.x()+3.5,65,h.z()+3*side+.5,0);
            if(g.delivered&&g.p.getY()>72)return w.express;
            if(g.descended&&!g.delivered)return new Pose(h.x()-2.5,64,h.z()+2*side+.5,0);
            return new Pose(h.x()+3.5,73,h.z()+7*side+.5,0);
        }
        return switch(g.job){
            case BUILD -> new Pose(-10.5,64,25.5,0);
            case WRAP -> new Pose(-6.5,64,25.5,0);
            case LOAD -> new Pose(-2.5,64,26.5,0);
            case READY -> route.idle()?new Pose(-2.5,64,26.5,0):Route.DOCK;
            default -> new Pose(-8.5,64,25.5,0);
        };
    }
    void load(Guest g){
        if(visiting(g))return;
        if(g.job==LOAD){
            ItemStack pair=shop.present(g,2);
            if(!g.p.getInventory().containsAtLeast(pair,2)){w.tell(g.p,"Bring both presents or ring the bell to replace them.");return;}
            g.p.getInventory().removeItem(pair);
            g.cargo=2;g.job=READY;g.save();
        }
        if(g.job!=READY){w.tell(g.p,g.task());return;}
        if(w.tick-g.lastLoad<12)return;
        g.lastLoad=w.tick;
        if(route.idle())route.open(w.tick);
        if(route.leg==0&&!route.flying)w.say(g,route.left(w.tick)<=5?"last":route.left(w.tick)<=15?"warn":"board");
        else w.tell(g.p,"Stowed for the next run. Santa is still out.");
        g.hud();w.bell(g.p);
    }
    boolean use(Guest g,Block b){
        if(b==null||b.getWorld()!=w.world)return false;
        int x=b.getX(),y=b.getY(),z=b.getZ();
        if(x==-9&&z==25&&y==64){w.work(g);return true;}
        if(x==-3&&z==26&&y==64){load(g);return true;}
        if(shop.table(b)){
            if(g.job==0)w.work(g);
            return false; // open the actual 3x3 workbench
        }
        if(b.getType()==Material.LOOM&&y==64&&(x==-7&&z==25||w.map.workshop(x,z))){
            shop.loom(g);return true;
        }
        if(y==65&&b.getType()==Material.CAKE)
            for(var home:w.map.homes)if(x==home.x()+3&&z==home.z()+3*Integer.signum(home.z()) &&
                    (!visiting(g)||!home.equals(route.house(w.map,route.leg))))return true;
        if(!visiting(g))return false;
        var h=route.house(w.map,route.leg);
        int f=-Integer.signum(h.z()),cx=h.x(),cz=h.z()-4*f;
        if(y==64 && x==cx-3 && z==cz+2*f){
            if(!g.descended||g.delivered||g.cargo<=0){w.tell(g.p,g.task());return true;}
            if(!g.p.getInventory().containsAtLeast(shop.present(g,1),1)){
                w.tell(g.p,"Free a slot and return to the chimney for your present.");return true;
            }
            g.p.getInventory().removeItem(shop.present(g,1));
            gifts.put(h.x()*100+h.z(),g.paper);
            g.delivered=true;g.cargo--;g.done++;g.heat=100;
            if(g.cargo==0)g.job=0;
            g.save();g.hud();w.say(g,"treat");w.bell(g.p);
            if(g.cargo==0)w.tell(g.p,"Both stockings filled! Your own sleigh now leaves a star trail.");
            w.world.spawnParticle(Particle.END_ROD,b.getLocation().add(.5,.7,.5),18,.24,.28,.24,.035);
            return true;
        }
        if(x==cx+3&&z==cz+f&&(y==64||y==65)){
            if(!g.delivered){w.tell(g.p,g.task());return true;}
            for(int i=0;i<2;i++){
                int id=40+i;
                if((g.snacks&(1<<i))!=0||Arrays.stream(g.p.getInventory().getContents()).anyMatch(a->shop.id(a)==id))continue;
                w.treat(g,i==0?Material.COOKIE:Material.MILK_BUCKET,i==0?"Chimney cookie":"Cold milk",25,id);
            }
            return true;
        }
        return false;
    }
    void snack(Guest g,int id){
        if(id<40||id>41||!visiting(g)||!g.delivered)return;
        g.snacks|=1<<(id-40);
        if(g.snacks==3){g.heat=100;w.say(g,"climb");}
    }
    void clearStop(Guest g){
        for(int slot=0;slot<g.p.getInventory().getSize();slot++){
            int id=shop.id(g.p.getInventory().getItem(slot));
            if(id==40||id==41||(g.job==READY&&id>=30&&id<40))g.p.getInventory().clear(slot);
        }
        g.issued=g.descended=g.delivered=false;g.snacks=0;
    }
    void leave(Guest g){
        UUID id=key(g);
        deck.remove(id);party.remove(id);returned.remove(id);
        Interaction seat=mounts.remove(id);
        if(seat!=null)seat.remove();
        clearStop(g);
    }
    void walk(Guest g){
        Player p=g.p;
        UUID id=key(g);
        if(returned.contains(id)){
            if(route.leg==0&&route.onDeck(w.map,p.getX(),p.getY(),p.getZ()))return;
            returned.remove(id);
        }
        if(!ready(g)||g.ride!=Winter.Ride.WALK||p.isDead()||p.getWorld()!=w.world||p.isInsideVehicle()){
            deck.remove(id);return;
        }
        if(visiting(g)&&g.cargo>0&&!g.delivered){
            var h=route.house(w.map,route.leg);
            if(p.getLocation().getBlockX()==h.x()+3 && p.getLocation().getBlockZ()==h.z()+7*Integer.signum(h.z())){
                if(!g.issued&&p.getY()<=72.9&&p.getY()>=69){
                    if(p.getInventory().addItem(shop.present(g,1)).isEmpty()){
                        g.issued=true;w.bell(p);
                    }else if(w.tick%20==0)w.tell(p,"Free one inventory slot for your gift.");
                }
                if(g.issued&&p.getY()<66)g.descended=true;
            }
        }
        if(!route.onDeck(w.map,p.getX(),p.getY(),p.getZ())){deck.remove(id);return;}
        if(aboard(g))return;
        int seat=Rules.seat(deck.values(),6);
        if(seat>=0){
            if(route.idle())route.open(w.tick);
            deck.put(id,seat);w.bell(p);g.hud();
        }
    }
    @EventHandler public void dismount(EntityDismountEvent e){
        if(e.getEntity() instanceof Player p&&mounts.get(p.getUniqueId())==e.getDismounted()&&p.isOnline()&&!p.isDead())
            e.setCancelled(true);
    }
    Pose seat(int i){return w.express.offset(i%2==0?-.56:.56,.85,-1.3+(i/2)*1.05);}
    void takeOff(){
        for(Guest g:w.guests.values()){
            UUID id=key(g);
            if(!ready(g)||returned.contains(id))continue;
            if(visiting(g))clearStop(g);
            if(!aboard(g)){
                if(party.remove(id)||w.near(g.p,w.express,20)){
                    w.say(g,"missed");w.tell(g.p,"Walk back to Lantern Square. Any undelivered gifts are saved.");
                }
                continue;
            }
            g.p.closeInventory();
            Interaction mount=w.world.spawn(w.at(seat(deck.get(id))),Interaction.class,a->{
                a.setInteractionHeight(.05f);a.setInteractionWidth(.05f);a.setPersistent(false);a.setInvulnerable(true);
            });
            if(!mount.addPassenger(g.p)){
                mount.remove();deck.remove(id);party.remove(id);w.tell(g.p,"Seat unavailable. Your gifts are safe.");continue;
            }
            mounts.put(id,mount);party.add(id);g.change(Winter.Ride.SANTA);
            w.bell(g.p);w.say(g,route.leg==2?"home":"fly");
        }
        route.depart(w.tick);
    }
    void flight(){
        for(Guest g:w.guests.values()){
            Interaction mount=mounts.get(key(g));
            if(mount!=null)mount.teleport(w.at(seat(deck.get(key(g)))));
        }
        if(w.tick<route.until)return;
        route.land(w.tick);
        deck.clear();
        for(Guest g:w.guests.values()){
            Interaction mount=mounts.remove(key(g));
            if(mount==null)continue;
            mount.remove();g.change(Winter.Ride.WALK);
            w.bell(g.p);
            if(route.idle()){
                party.remove(key(g));returned.add(key(g));w.say(g,"finish");
            }else w.say(g,g.cargo==0?"rest":"roof");
            g.hud();
        }
        if(route.idle()){
            party.clear();
            for(Guest g:w.guests.values())if(g.job==READY&&!returned.contains(key(g))&&w.near(g.p,w.express,24)){route.open(w.tick);w.say(g,"board");}
        }
    }
    void tick(){
        w.express=route.position(w.map,w.tick);
        if(route.flying){
            flight();
            if(w.tick%3==0&&!party.isEmpty())w.world.spawnParticle(Particle.END_ROD,
                    w.at(w.express.offset(0,.45,-2.6)),4,.55,.12,.24,.015);
            return;
        }
        // Keep the midnight bell as an extra boarding window.
        if(route.idle()&&w.world.getTime()==17400&&w.guests.values().stream().anyMatch(g->g.job==READY&&!returned.contains(key(g)))){
            route.open(w.tick);
            for(Guest g:w.guests.values())if(g.job==READY)w.say(g,"board");
        }
        for(Guest g:w.guests.values())walk(g);
        if(route.idle())return;
        // Only shorten the wait when everyone is back on board with this stop complete.
        if(route.leg>0 && !party.isEmpty() && deck.keySet().containsAll(party) &&
                route.until-w.tick>300 && w.guests.values().stream().filter(this::visiting).allMatch(g->g.delivered||g.cargo==0)){
            route.until=w.tick+300;
            for(Guest g:w.guests.values())if(visiting(g))w.tell(g.p,"Everyone’s back! Takeoff in 15 seconds.");
        }
        long remaining=route.until-w.tick;
        if(remaining==300||remaining==100)for(Guest g:w.guests.values())if(ready(g)&&!aboard(g)&&!returned.contains(key(g))){
            w.bell(g.p);w.say(g,remaining==300?"warn":"last");
        }
        if(remaining<=0)takeOff();
    }
}
