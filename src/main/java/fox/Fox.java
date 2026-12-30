package fox;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.*;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;
import java.util.*;

public final class Fox implements ClientModInitializer {
    static Settings cfg;
    static long until;
    static Peer peer;
    static PublicSync sync;
    static Object world;
    static final Map<Integer,Actor> actors=new HashMap<>();
    static final class Actor {
        final UUID id;
        final Motion motion=new Motion();
        Look look;

        long end;
        Actor(UUID id){this.id=id;}
    }
    static void stop(){
        if(sync!=null)sync.close();
        sync=null;
        if(peer!=null)peer.close();
        peer=null;actors.clear();until=0;
    }
    static void toggle(int bit){cfg.look=cfg.look.flip(bit);cfg.save();}
    static void tongue(){until=System.currentTimeMillis()+1500;}
    static String status(){
        if(!cfg.network)return "Обмен выключен";
        if(sync!=null)return sync.status+" · "+sync.seen.size();
        if(cfg.peers.isBlank())return "Ждём игроков";
        if(!cfg.enabled)return "Облик выключен";
        if(cfg.peers.isBlank())return "Нет узла связи";
        if(cfg.key.isBlank())return "Нет ключа UDP";
        if(peer==null)return "Ожидание мира";
        if(!peer.status.startsWith("UDP "))return peer.status;
        return peer.seen.isEmpty()?"UDP • нет связи":"UDP • на связи "+peer.seen.size();
    }
    public void onInitializeClient(){
        cfg=Settings.load();
        EarsCompat.install();
        var category=KeyMapping.Category.register(Identifier.fromNamespaceAndPath("foxcharacter","menu"));
        String[] names={"open","tongue","fire","sparks","emotion"};
        int[] codes={75,74,72,78,66};
        KeyMapping[] keys=new KeyMapping[5];
        for(int i=0;i<5;i++)keys[i]=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.foxcharacter."+names[i],codes[i],category));
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc->stop());
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(world!=mc.level){stop();world=mc.level;}
            if(mc.player==null||mc.level==null)return;
            if(keys[0].consumeClick())mc.gui.setScreen(new Menu(0));
            if(keys[1].consumeClick())tongue();
            if(keys[2].consumeClick())toggle(16);
            if(keys[3].consumeClick())toggle(32);
            if(keys[4].consumeClick())mc.gui.setScreen(new Menu(4));
            update(mc);
        });
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof AvatarRenderer<?> player) helper.register(new FoxLayer(player));
        });
    }
    static void update(Minecraft mc){
        if(cfg.network&&cfg.peers.isBlank()&&mc.level.players().size()>1){
            if(sync==null||mc.player.tickCount%20==0){
                Set<UUID> nearby=new HashSet<>();
                for(var p:mc.level.players())if(p!=mc.player&&!cfg.blocked.contains(p.getUUID())&&nearby.size()<64)nearby.add(p.getUUID());
                var update=new PublicSync.Update(cfg.enabled?cfg.look:Look.DEFAULT,cfg.enabled?until:0,Set.copyOf(nearby));
                if(sync==null)sync=new PublicSync(mc.player.getUUID(),update);
                else sync.update=update;
            }else if(!sync.update.look().equals(cfg.enabled?cfg.look:Look.DEFAULT)||sync.update.until()!=(cfg.enabled?until:0))
                sync.update=new PublicSync.Update(cfg.enabled?cfg.look:Look.DEFAULT,cfg.enabled?until:0,sync.update.nearby());
        }else if(sync!=null){sync.close();sync=null;}
        boolean online=cfg.enabled&&cfg.network&&!cfg.peers.isBlank()&&!cfg.key.isBlank()&&(mc.getCurrentServer()!=null||mc.level.players().size()>1);
        if(!online&&peer!=null)stop();
        if(online&&peer==null)peer=new Peer(mc.player.getUUID(),cfg.port,cfg.peers,cfg.key,cfg.look);
        if(peer!=null&&mc.player.tickCount%10==0){
            Set<UUID> ids=new HashSet<>();
            for(var p:mc.level.players())if(!cfg.blocked.contains(p.getUUID()))ids.add(p.getUUID());
            peer.publish(cfg.look,until,ids);
        }else if(peer!=null)peer.update(cfg.look,until);
        actors.entrySet().removeIf(e->mc.level.getEntity(e.getKey())==null);
        for(var player:mc.level.players()){
            int number=player.getId();
            boolean own=player==mc.player;
            var id=player.getUUID();
            var remote=own?null:sync!=null?sync.seen.get(id):peer==null?null:peer.seen.get(id);
            Look look=own?cfg.look:remote!=null?remote.look():null;
            if(own?!cfg.enabled:look==null||!cfg.others||cfg.blocked.contains(id)||player.distanceToSqr(mc.player)>cfg.distance*cfg.distance){
                actors.remove(number);continue;
            }
            Actor actor=actors.get(number);
            if(actor==null||!actor.id.equals(id)){actor=new Actor(id);actors.put(number,actor);}

            if(!own&&!cfg.otherEffects&&look.has(16))look=look.flip(16);
            if(!cfg.particles&&look.has(32))look=look.flip(32);
            actor.look=look;actor.end=own?until:remote==null?0:remote.tongueUntil();
            long ms=actor.end-System.currentTimeMillis();
            actor.motion.tick(player,look,own||player.distanceToSqr(mc.player)<144,Math.clamp(Math.min(ms,1500-ms)/180f,0f,1f));


        }
    }
}






