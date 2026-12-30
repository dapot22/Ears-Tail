package fox;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;

final class FoxLayer extends RenderLayer<AvatarRenderState,PlayerModel> {

    final RenderType fur=RenderTypes.entityCutout(Identifier.fromNamespaceAndPath("foxcharacter","textures/fur.png"));
    final Model.Simple cube=shape(4), plane=shape(0);
    static Model.Simple shape(int depth){
        var mesh=new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("box",CubeListBuilder.create().texOffs(0,0)
            .addBox(-2,-2,-depth/2f,4,4,depth),PartPose.ZERO);
        return new Model.Simple(LayerDefinition.create(mesh,16,16).bakeRoot(),RenderTypes::entityCutout);
    }
    FoxLayer(AvatarRenderer<?> parent){super(parent);}
    void box(PoseStack p,SubmitNodeCollector out,int light,int color,float x,float y,float z,float w,float h,float d){
        p.pushPose();
        p.translate(x/16,y/16,z/16);
        p.scale(w/4,h/4,d==0?1:d/4);
        out.submitModel(d==0?plane:cube,Unit.INSTANCE,p,fur,light,OverlayTexture.NO_OVERLAY,0xff000000|color,null,0);
        p.popPose();
    }
    @Override public void submit(PoseStack p,SubmitNodeCollector out,int light,AvatarRenderState s,float yaw,float pitch){
        var mc=Minecraft.getInstance();
        var actor=Fox.actors.get(s.id);
        if(actor==null||s.isInvisible||s.isSpectator||mc.level==null)return;
        if(!(mc.level.getEntity(s.id) instanceof net.minecraft.world.entity.player.Player player)||!actor.id.equals(player.getUUID()))return;
        Motion anim=actor.motion;
        float partial=mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        long ms=actor.end-System.currentTimeMillis();
        float emote=Math.clamp(Math.min(ms,1500-ms)/180f,0f,1f);
        draw(p,out,light,actor.look,anim.path.phase+partial,anim.path.activity,anim.lean,emote,anim.path,partial);
    }
    void draw(PoseStack p,SubmitNodeCollector out,int light,Look a,float t,float motion,float lean,float emote,TailPath path,float partial){
        var kit=Characters.SETS[a.kit()];
        int white=kit.ivory();
        p.pushPose();
        getParentModel().head.translateAndRotate(p);
        for(int side=-1;side<=1;side+=2){
            if(a.has(Look.EYES))box(p,out,light,side<0?0x235c39:0xd54b1e,side*1.5f,-3.5f,-4.53f,1,1,0);
            if(!a.has(Look.EARS))continue;
            p.pushPose();
            p.translate(side*.203125f,-.45f,0);
            float roll=side*(15+(side<0?a.left():a.right())+emote*13+2*sin(.11f*t+side));
            p.rotateDegrees(Axis.ZP,roll);
            p.rotateDegrees(Axis.XP,-motion*24+5*sin(.14f*t+side*2)-lean*12);
            if(a.kit()==3){
                float depth=a.has(Look.FLAT)?0:1.55f;
                box(p,out,light,kit.tip(),0,-1.7f,0,3.8f,2.4f,depth);
                box(p,out,light,kit.tip(),0,-1.8f,0,2.5f,3.6f,depth);
                box(p,out,light,white,0,-1.9f,-depth/2-.03f,2.6f,1.9f,0);
                box(p,out,light,0xf5ae90,0,-1.6f,-depth/2-.06f,1.55f,1.2f,0);
                box(p,out,light,white,0,-2,depth/2+.03f,1.5f,1.5f,0);
            }else if(a.kit()==4){
                p.rotateDegrees(Axis.ZP,side*(36+7*sin(t*.13f+side)));
                for(int j=0;j<5;j++){
                    p.rotateDegrees(Axis.ZP,-side*(4+2*sin(t*.15f-j*.65f)));
                    float depth=a.has(Look.FLAT)?0:1.45f;
                    float width=j==4?2:j==0?2.45f:3.3f;
                    box(p,out,light,j>=3?kit.tip():a.color(),0,-.94f,0,width,2.1f,depth);
                    if(j<4)box(p,out,light,white,0,-.94f,-depth/2-.04f,width-1,2.05f,0);
                    p.translate(0,-.118f,0);
                }
            }else if(a.has(Look.FLAT)){
                for(int j=0;j<6;j++)box(p,out,light,j>3?kit.tip():a.color(),0,-j-.5f,0,4-j*.6f,1,0);
            }else{
                for(int j=0;j<6;j++){
                    float w=4.4f-j*.65f,d=2.3f-j*.21f;
                    box(p,out,light,j==5&&a.kit()==2?white:j>=4?kit.tip():a.color(),0,-j-.5f,0,w,1,d);
                    if(j<4){
                        box(p,out,light,kit.tip(),0,-j-.5f,-d/2-.04f,w-.25f,1,.13f);
                        box(p,out,light,white,-side*.1f,-j-.5f,-d/2-.15f,w-1.05f,1,.18f);
                    }
                }
                box(p,out,light,a.color(),side*2,-1,.2f,1,1,1.2f);
            }
            p.popPose();
        }
        if(a.has(Look.CREST))for(int j=0;j<3;j++){
            box(p,out,light,white,0,-8.6f,j*2-2,1.2f,1.6f,1.3f);
            box(p,out,light,white,0,-9.6f,j*2-1.8f,.65f,.7f,.7f);
        }
        if(emote>0){
            box(p,out,light,0xa32a41,0,-1+emote*.8f,-4.8f,1.6f,emote*1.9f,.6f);
            box(p,out,light,0xf16a80,0,-1+emote*1.5f,-5.12f,1.35f,.48f,0);
        }
        p.popPose();
        if(!a.has(Look.TAIL))return;
        p.pushPose();
        getParentModel().body.translateAndRotate(p);
        p.translate(0,.62f,.14f);
        if(a.kit()==4){
            p.rotateDegrees(Axis.XP,20+20*sin(t*.14f)+a.lift());
            float q=a.length()/100f;
            p.scale(q,q,q);
            box(p,out,light,a.color(),0,0,2,4.6f,4.6f,4);
            box(p,out,light,kit.brush(),0,-.3f,3.7f,3.4f,3.7f,2.6f);
            box(p,out,light,a.color(),0,-2,2.4f,2.4f,2,2);
            p.translate(0,0,.32f);
            if(a.has(Look.FIRE))Effects.flame(this,p,out,a,t);
            p.popPose();return;
        }
        float angle=0,heading=0,step=path.stride*16;
        for(int j=0;j<path.count;j++){
            float w=kit.widths()[j];
            heading=TailPath.mix(path.oldYaw[j],path.yaw[j],partial);
            angle=TailPath.mix(path.oldPitch[j],path.pitch[j],partial);
            p.rotateDegrees(Axis.YP,heading);
            p.rotateDegrees(Axis.XP,angle);
            int fur=a.kit()==2&&j>=6?white:a.kit()==3?(j==8?white:j%2==1?0x743523:a.color()):a.color();
            box(p,out,light,fur,0,0,step/2,w,w*.79f,step+.35f);
            box(p,out,light,a.kit()>=2?fur:white,0,w*.42f,step/2,w*.85f,w*.21f,step+.3f);
            if(a.has(Look.CREST))box(p,out,light,white,0,-w*.49f,step/2,.84f,w*.35f,1);
            p.translate(0,0,step/16);
            if(j+1<path.count){
                p.rotateDegrees(Axis.XP,-angle);
                p.rotateDegrees(Axis.YP,-heading);
            }
        }
        if(a.kit()==3){
            box(p,out,light,white,0,0,1.2f,2.85f,2.85f,2.7f);
            p.translate(0,0,.18f);
        }else{
        box(p,out,light,kit.brush(),0,0,1.6f,3.3f,3.2f,3.7f);
        for(int i=-1;i<=1;i++)box(p,out,light,kit.brush(),i*1.1f,i*.36f,3,1,1.8f,i==0?4:2);
        p.translate(0,0,.3f);
        }
        p.rotateDegrees(Axis.XP,-angle);
        if(a.has(Look.FIRE))Effects.flame(this,p,out,a,t);
        p.popPose();
    }
    static float sin(float v){return (float)Math.sin(v);}
}






