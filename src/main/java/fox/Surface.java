package fox;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Cached panel artwork at native GUI density. Only updated when a control changes. */
final class Surface {
    static final int BLUE=0x1468ed,INK=0x192334,MUTED=0x617087,WHITE=0xffffff,BASE=0xf2f4f8;
    static final Identifier ID=Identifier.fromNamespaceAndPath("foxcharacter","studio");
    final int width,height,scale;
    final BufferedImage img;
    final DynamicTexture texture;
    final Graphics2D g;
    Surface(int w,int h){
        width=w;height=h;
        var mc=Minecraft.getInstance();
        scale=Math.clamp(mc.getWindow().getGuiScale(),1,4);
        img=new BufferedImage(w*scale,h*scale,BufferedImage.TYPE_INT_ARGB);
        g=img.createGraphics();g.scale(scale,scale);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        texture=new DynamicTexture("Fox studio",w*scale,h*scale,false);
        mc.getTextureManager().register(ID,texture);
    }
    void close(){g.dispose();Minecraft.getInstance().getTextureManager().release(ID);}
    void upload(){
        int[] pixels=((DataBufferInt)img.getRaster().getDataBuffer()).getData();
        var target=texture.getPixels();
        for(int j=0,k=0;j<img.getHeight();j++)for(int i=0;i<img.getWidth();i++)target.setPixel(i,j,pixels[k++]);
        texture.upload();
    }
    void draw(GuiGraphicsExtractor out,int x,int y){
        out.blit(RenderPipelines.GUI_TEXTURED,ID,x,y,0,0,width,height,img.getWidth(),img.getHeight(),img.getWidth(),img.getHeight());
    }
    static int tint(int rgb){
        if(!Fox.cfg.dark)return rgb;
        return switch(rgb){
            case BASE->0x11151e; case INK->0xf2f5ff; case MUTED->0xb2bed3;
            case 0xeff1f5->0x343b4b;case 0xeaf2ff,0xd9e6fa,0xdbe8ff->0x364767;
            case 0xeff3f9,0xcdd3dd->0x454e61;case BLUE->0x367df4;default->rgb;
        };
    }
    void box(int x,int y,int w,int h,int radius,int rgb){
        g.setColor(new Color(tint(rgb)));g.fillRoundRect(x,y,w,h,radius*2,radius*2);
    }
    void text(String s,int x,int centerY,int size,boolean bold,int color,int room,boolean centered){
        var f=new Font("Segoe UI",bold?Font.BOLD:Font.PLAIN,size);
        while(size>7&&f.getStringBounds(s,g.getFontRenderContext()).getWidth()>room)f=f.deriveFont((float)--size);
        g.setFont(f);g.setColor(new Color(tint(color)));
        var m=g.getFontMetrics();
        if(m.stringWidth(s)>room){
            while(s.length()>1&&m.stringWidth(s+"…")>room)s=s.substring(0,s.length()-1);
            s+="…";
        }
        g.drawString(s,x-(centered?m.stringWidth(s)/2:0),centerY+(m.getAscent()-m.getDescent())/2);
    }
    void stage(int x,int w,int h,String name,boolean icy){
        var old=g.getClip();
        g.clip(new RoundRectangle2D.Float(x,8,w,h-16,26,26));
        g.setPaint(new GradientPaint(x,8,new Color(Fox.cfg.dark?0x24304c:icy?0xd7e9ff:0xffe6d3),x+w,h,new Color(Fox.cfg.dark?0x503b58:icy?0xc6caf6:0xf9c6b6)));
        g.fillRect(x,8,w,h-16);
        int mid=x+w/2;
        g.setColor(new Color(255,255,255,Fox.cfg.dark?18:75));
        g.fillOval(mid-w/2-8,h/2-w/2-8,w+16,w+16);
        g.setStroke(new BasicStroke(.8f));
        g.drawOval(mid-w/2+5,h/2-w/2+5,w-10,w-10);
        g.setColor(new Color(255,255,255,Fox.cfg.dark?22:92));g.fillOval(x-w/3,h-63,w*2,120);
        g.setColor(new Color(95,59,72,29));g.fillOval(mid-w/3,h-53,w*2/3,10);
        Icons.STAR.paint(g,x+17,56,13,WHITE);
        Icons.STAR.paint(g,x+w-17,84,9,WHITE);
        g.setClip(old);
        text(name,mid,24,13,true,INK,w-12,true);
        box(mid-40,h-37,80,22,11,WHITE);
    }
}


