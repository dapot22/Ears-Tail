package fox;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import java.util.ArrayList;

final class Motion implements TailPath.Solid {
    final TailPath path=new TailPath();
    final ArrayList<AABB> obstacles=new ArrayList<>();
    float lean,swish;
    boolean swinging;
    double x,y,z,sin,cos;
    public boolean hits(double dx,double dy,double dz,double r){
        double px=x+dx*cos+dz*sin,py=y+dy,pz=z+dx*sin-dz*cos;
        for(int i=0;i<obstacles.size();i++)
            if(obstacles.get(i).intersects(px-r,py-r,pz-r,px+r,py+r,pz+r))return true;
        return false;
    }
    void tick(Player p,Look look,boolean nearby,float emotion){
        boolean swim=p.isVisuallySwimming()||p.isFallFlying(),sleep=p.isSleeping();
        float speed=sleep?0:swim?.8f:Math.min(1,Math.max(p.walkAnimation.speed()*.72f,(float)p.getDeltaMovement().horizontalDistance()*3.8f));
        if(p.isSprinting())speed=Math.max(speed,.82f);
        float target=sleep?-.35f:swim?-1.7f:p.isPassenger()?.48f:p.isCrouching()?.24f:
            !p.onGround()?(p.getY()>p.yo?-.2f:.73f):speed*.44f;
        lean+=(target-lean)*.31f;
        float delta=(p.yBodyRot-p.yBodyRotO)%360;
        if(p.isSwinging()&&!swinging)swish=1;
        swinging=p.isSwinging();
        swish*=.83f;
        path.animate(look,speed,lean*45+swish*17,delta>180?delta-360:delta< -180?delta+360:delta,
            p.onGround(),sleep,emotion,p.getUUID().hashCode()&255);
        for(int i=0;i<path.count;i++)path.swing[i]+=swish*i*2.7f;
        obstacles.clear();
        if(nearby&&!swim&&!sleep&&look.has(Look.TAIL)&&Fox.cfg.collision){
            x=p.getX();y=p.getY()+(p.isCrouching()?.66:.88);z=p.getZ();
            sin=Math.sin(Math.toRadians(p.yBodyRot));cos=Math.cos(Math.toRadians(p.yBodyRot));
            double reach=path.count*path.stride+.6;
            // Only inspect loaded collision shapes in the rear half of the player's vicinity.
            double bx=x+sin*reach*.5,bz=z-cos*reach*.5;
            AABB area=new AABB(bx-reach,y-.97,bz-reach,bx+reach,y+reach,bz+reach);
            for(var shape:p.level().getBlockCollisions(p,area)){
                shape.forAllBoxes((a,b,c,d,e,f)->{
                    if(e>y-.97 && !(b<y-1 && e<=p.getY() && !p.isCrouching() && look.lift()>=0))obstacles.add(new AABB(a,b,c,d,e,f));
                });
            }
        }
        path.resolve(obstacles.isEmpty()?null:this);
    }
}



