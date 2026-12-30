package fox;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;

final class Effects {
    static void flame(FoxLayer layer,PoseStack p,SubmitNodeCollector out,Look a,float t){
        int light=0xf00000|(a.power()*5<<4);
        float pulse=FoxLayer.sin(t*.51f);
        p.pushPose();
        float scale=.6f+a.power()*.21f;
        p.scale(scale,scale,scale);
        layer.box(p,out,light,0xff5418,0,-.8f,0,2.4f,2.8f+pulse*.4f,2.4f);
        layer.box(p,out,light,0xffb52c,pulse*.35f,-2,0,1.7f,2.6f,1.7f);
        layer.box(p,out,light,0xffed86,0,-.55f,0,2.55f,1.6f,2.55f);
        layer.box(p,out,light,0xff8030,pulse*.6f,-3.6f,0,.8f,1.4f+pulse*.6f,.8f);
        if(a.has(Look.SPARKS))for(int j=0;j<5;j++){
            float u=(t*.045f+j*.2f)%1,size=.48f*(1-u)+.06f;
            layer.box(p,out,light,0xffcf48,2*FoxLayer.sin(t*.15f+j),-2-6*u,j%3-1,size,size,size);
        }
        p.popPose();
    }
}
