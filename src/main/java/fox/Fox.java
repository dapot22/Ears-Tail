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
    static Mesh sync;
    static String serverAddress;
    static Object world;
    static final Map<Integer,Actor> actors=new HashMap<>();
    static final class Actor {
        final UUID id;
        final Motion motion=new Motion();
        Look look;

        long end;
        Actor(UUID id){this.id=id;}
    }
    static Actor actorFor(int number,UUID id){
        Actor actor=actors.get(number);
        if(actor==null||!actor.id.equals(id)){actor=new Actor(id);actors.put(number,actor);}
        return actor;
    }
    static void stop(){
        if(sync!=null)sync.close();
        sync=null;serverAddress=null;
        actors.clear();until=0;
    }
    static void toggle(int bit){cfg.look=cfg.look.flip(bit);cfg.save();}
    static void tongue(){until=System.currentTimeMillis()+1500;}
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
        var server=mc.getCurrentServer();
        String address=cfg.network&&server!=null?server.ip:null;
        UUID me=mc.player.getUUID();
        if(!Objects.equals(address,serverAddress)||sync!=null&&!me.equals(sync.id)){
            if(sync!=null)sync.close();
            sync=null;serverAddress=address;
            if(address!=null){
                try{
                    sync=new Mesh(SyncProtocol.room(address),
                        new SyncProtocol.State(me,cfg.sharedLook(),cfg.enabled?until:0),true);
                }catch(IllegalArgumentException ignored){System.err.println("Invalid Minecraft server address");}
            }
        }
        if(sync!=null){
            sync.update(cfg.sharedLook(),cfg.enabled?until:0);
            if(mc.player.tickCount%10==0||sync.allowed.isEmpty()){
                var roster=new HashSet<UUID>();
                for(var player:mc.level.players())if(player!=mc.player)roster.add(player.getUUID());
                if(!sync.allowed.equals(roster))sync.allowed=Set.copyOf(roster);
            }
        }
        Map<UUID,SyncProtocol.State> appearances=sync==null?Map.of():sync.seen;
        actors.entrySet().removeIf(e->mc.level.getEntity(e.getKey())==null);
        for(var player:mc.level.players()){
            int number=player.getId();
            boolean own=player==mc.player;
            var id=player.getUUID();
            var remote=own?null:appearances.get(id);
            Look look=own?cfg.look:remote!=null?remote.look():null;
            if(own?!cfg.enabled:look==null||(look.flags()==0&&remote.tongueUntil()==0)||player.distanceToSqr(mc.player)>cfg.distance*cfg.distance){
                actors.remove(number);continue;
            }
            Actor actor=actorFor(number,id);

            if(!own&&!cfg.otherEffects&&look.has(16))look=look.flip(16);
            if(!cfg.particles&&look.has(32))look=look.flip(32);
            actor.look=look;actor.end=own?until:remote==null?0:remote.tongueUntil();
            long ms=actor.end-System.currentTimeMillis();
            actor.motion.tick(player,look,own||player.distanceToSqr(mc.player)<144,Math.clamp(Math.min(ms,1500-ms)/180f,0f,1f));


        }
    }
}
