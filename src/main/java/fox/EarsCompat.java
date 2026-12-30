package fox;

import java.lang.reflect.Proxy;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.player.Player;

/** Optional Ears API. Suppression follows the same identity checks as FoxLayer. */
final class EarsCompat {
    static final boolean installed=FabricLoader.getInstance().isModLoaded("ears");
    static boolean failed;

    static boolean suppress(Object target){
        if(!Fox.cfg.hideEars || Fox.actors.isEmpty())return false;
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.level!=Fox.world)return false;
        Player player;
        if(target instanceof AvatarRenderState state){
            if(state.isInvisible || state.isSpectator ||
                !(mc.level.getEntity(state.id) instanceof Player p))return false;
            player=p;
        }else if(target instanceof Player p && p.level()==mc.level)player=p;
        else return false;
        var actor=Fox.actors.get(player.getId());
        return actor!=null && (actor.look.flags()&15)!=0 && actor.id.equals(player.getUUID());
    }

    static void install(){
        if(!installed)return;
        try{
            Class<?> hook=Class.forName("com.unascribed.ears.api.iface.EarsInhibitor");
            Class<?> registry=Class.forName("com.unascribed.ears.api.registry.EarsInhibitorRegistry");
            var callback=Proxy.newProxyInstance(hook.getClassLoader(),new Class<?>[]{hook},
                (self,method,args)->switch(method.getName()){
                    case "shouldInhibit" -> suppress(args[1]);
                    case "hashCode" -> System.identityHashCode(self);
                    case "equals" -> self==args[0];
                    case "toString" -> "Ears & Tail Ears inhibitor";
                    default -> throw new UnsupportedOperationException(method.getName());
                });
            registry.getMethod("register",String.class,hook).invoke(null,"foxcharacter",callback);
        }catch(ReflectiveOperationException|LinkageError|RuntimeException e){
            failed=true;
            System.err.println("Ears & Tail: Ears integration unavailable: "+e);
        }
    }
}


