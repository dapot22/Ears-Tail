package fox;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.ArrayList;
import static fox.Icons.*;
import static fox.Surface.*;

final class Menu extends Screen {
    static final String[] pages={"Мой персонаж","Хвост","Уши","Эффекты","Эмоции","Анимации","Сеть","Совместимость","Общие"};
    static final Icons[] NAV={FOX,TAIL,EARS,FIRE,FACE,MOVE,NET,LINK,GEAR};
    static final int[] colors={0xe58440,0xffab5b,0xb85240,0x9ebddd,0xcba6ec,0xfff3db};
    int page,x,y,w,row,angle=36,index,left,total,h,preview;
    String note="",status="";
    final Settings c=Fox.cfg;
    Surface art;
    boolean dirty,dragging,playerMode;
    java.util.UUID selected;
    final ArrayList<Control> controls=new ArrayList<>();
    Menu(int page){super(Component.literal("Ears & Tail"));this.page=page;}
    public boolean isPauseScreen(){return false;}
    interface Paint {void render(boolean over);}
    final class Control extends Button {
        final Paint paint;
        boolean over;
        Control(String tip,int ax,int by,int bw,int bh,boolean save,Runnable action,Paint painter){
            super(left+ax,y+by,bw,bh,Component.literal(tip),ignored->{
                note="";action.run();
                if(save&&!c.save())note="Ошибка записи";
                if(minecraft.gui.screen()==Menu.this)rebuildWidgets();
            },supplier->supplier.get());
            
            
            paint=painter;
        }
        protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float dt){}
    }
    void button(String tip,int a,int b,int d,int height,boolean save,Runnable action,Paint paint){
        var control=new Control(tip,a,b,d,height,save,action,paint);
        controls.add(control);addRenderableWidget(control);
    }
    void label(Icons icon,String title,int by,int room,boolean over){
        if(over)art.box(x+2,by+1,w-4,27,9,0xeaf2ff);
        icon.paint(art.g,x+14,by+14,13,over?BLUE:c.dark?0xb7c6de:MUTED);
        art.text(title,x+26,by+14,10,false,INK,room-28,false);
    }
    int next(){return 46+row++*29;}
    void action(Icons icon,String title,String tip,boolean save,Runnable run){
        int by=next();
        button(tip,x,by,w,29,save,run,over->{
            label(icon,title,by,w-20,over);RIGHT.paint(art.g,x+w-14,by+14,11,BLUE);
        });
    }
    void toggle(Icons icon,String title,boolean value,Runnable run){
        int by=next();
        button(title+(value?" • включено":" • выключено"),x,by,w,29,true,run,over->{
            label(icon,title,by,w-37,over);
            art.box(x+w-34,by+7,26,15,8,value?BLUE:0xcdd3dd);
            art.box(x+w-(value?21:32),by+9,11,11,6,WHITE);
        });
    }
    void flag(Icons icon,String title,int bit){toggle(icon,title,c.look.has(bit),()->c.look=c.look.flip(bit));}
    void step(Icons symbol,String title,int value,int min,int max,int amount,java.util.function.IntConsumer change){
        int by=next();
        button(title+" • "+value,x,by,w-48,29,true,()->change.accept(value>=max?min:Math.min(max,value+amount)),over->{
            label(symbol,title,by,w-75,over);
            art.text(""+value,x+w-62,by+14,10,true,BLUE,24,true);
            art.box(x+w-48,by+5,42,19,10,0xeff3f9);
            art.box(x+w-28,by+9,1,11,0,0xd7dfea);
        });
        for(int i=0;i<2;i++){
            int v=Math.clamp(value+(i==0?-amount:amount),min,max),ax=x+w-48+i*21;
            Icons mark=i==0?MINUS:PLUS;
            button(title+" → "+v,ax,by,21,29,true,()->change.accept(v),over->{
                if(over)art.box(ax,by+5,21,19,9,0xdbe8ff);
                mark.paint(art.g,ax+10.5,by+14.5,13,v==value?0xabb6c5:BLUE);
            });
        }
    }
    void adjust(Icons symbol,String title,int field,int min,int max,int amount){
        step(symbol,title,c.look.fields()[field],min,max,amount,v->c.look=c.look.with(field,v));
    }
    void palette(){
        int by=next();
        for(int i=0;i<colors.length;i++){
            int rgb=colors[i],a=x+4+i*(w-8)/6,b=x+4+(i+1)*(w-8)/6,mid=(a+b)/2;
            button("Мех #"+String.format("%06X",rgb),a,by,b-a,29,true,()->c.look=c.look.with(1,rgb),over->{
                boolean chosen=c.look.color()==rgb;
                if(chosen||over){
                    art.box(mid-11,by+3,22,22,11,chosen?BLUE:0x9dbfff);
                    art.box(mid-9,by+5,18,18,9,WHITE);
                }
                art.box(mid-8,by+6,16,16,8,rgb);
                if(chosen)CHECK.paint(art.g,mid,by+14,11,rgb==0xfff3db?INK:WHITE);
            });
        }
    }
    private void networkPage(){
        var list=minecraft.level.players().stream().filter(p->p!=minecraft.player)
            .sorted(java.util.Comparator.comparing(p->p.getName().getString())).toList();
        if(playerMode){
            action(LEFT,"Назад","Сеть",false,()->playerMode=false);
            if(list.isEmpty()){note="Подойдите друг к другу";return;}
            int found=0;
            for(int i=0;i<list.size();i++)if(list.get(i).getUUID().equals(selected))found=i;
            int nextIndex=(found+1)%list.size();
            var player=list.get(found);
            var id=player.getUUID();
            selected=id;
            action(PEOPLE,player.getName().getString(),"Следующий игрок",false,()->selected=list.get(nextIndex).getUUID());
            toggle(EYE,"Видимость",!c.blocked.contains(id),()->{
                if(!c.blocked.add(id))c.blocked.remove(id);
            });
            if(note.isEmpty())note=c.blocked.contains(id)?"Игрок скрыт":
                (Fox.sync!=null&&Fox.sync.seen.containsKey(id)||Fox.peer!=null&&Fox.peer.seen.containsKey(id))?"На связи":"Нет данных";
            return;
        }
        action(PEOPLE,"Игроки рядом","Облики и видимость",false,()->playerMode=true);
        toggle(EYE,"Другие игроки",c.others,()->c.others=!c.others);
        toggle(NET,c.peers.isBlank()?"Автообмен · Mosquitto":"Обмен UDP",c.network,()->{c.network=!c.network;Fox.stop();});
    }
    protected void init(){
        total=Math.min(488,width-12);h=226;left=(width-total)/2;y=(height-h)/2;
        w=Math.min(211,(total-47)/2+12);x=total-w-12;preview=x-56;
        if(art==null||art.width!=total||art.scale!=Math.min(4,minecraft.getWindow().getGuiScale())){
            if(art!=null)art.close();
            art=new Surface(total,h);
        }
        controls.clear();dirty=true;
        for(int i=0;i<pages.length;i++){
            int n=i,by=9+i*23;
            button(pages[i],7,by,28,23,false,()->{page=n;playerMode=false;},over->{
                if(page==n||over)art.box(7,by+1,28,21,10,page==n?BLUE:0xd9e6fa);
                NAV[n].paint(art.g,21,by+11.5,15,page==n?WHITE:c.dark?0xcad4eb:0x44556b);
            });
        }
        row=0;
        switch(page){
            case 0->{
                action(FOX,Characters.NAMES[c.look.kit()],"Сменить комплект и включить уши и хвост",true,()->c.look=c.look.nextKit());
                toggle(POWER,"Показывать облик",c.enabled,()->c.enabled=!c.enabled);
                flag(EYE,"Гетерохромия",8);
                flag(SPIKE,"Шипы",4);
                palette();
            }
            case 1->{flag(TAIL,"Хвост",2);adjust(UP,"Подъём °",2,-20,30,5);adjust(RANGE,"Длина %",5,60,120,10);toggle(BLOCK,"Реакция на блоки",c.collision,()->c.collision=!c.collision);adjust(MOVE,"Темп %",7,50,150,10);}
            case 2->{flag(EARS,"Уши",1);flag(GRID,"Плоские",64);adjust(EARS,"Справа °",3,-20,30,5);adjust(EARS,"Слева °",4,-20,30,5);}
            case 3->{flag(FIRE,"Огонёк",16);flag(STAR,"Искры",32);adjust(STAR,"Свечение",6,1,3,1);
                toggle(PEOPLE,"Чужие эффекты",c.otherEffects,()->c.otherEffects=!c.otherEffects);
                toggle(STAR,"Все частицы",c.particles,()->c.particles=!c.particles);}
            case 4->action(FACE,"Показать язык","Показать язык",false,Fox::tongue);
            case 5->{adjust(MOVE,"Темп %",7,50,150,10);
                step(RANGE,"Радиус",c.distance,16,96,16,v->c.distance=v);}
            case 6->networkPage();
            case 7->{toggle(LINK,"Скрывать Ears",c.hideEars,()->c.hideEars=!c.hideEars);flag(EARS,"Свои уши",1);flag(TAIL,"Свой хвост",2);}
            case 8->{
                toggle(STAR,"Тёмная тема",c.dark,()->c.dark=!c.dark);
                toggle(PEOPLE,"Другие игроки",c.others,()->c.others=!c.others);
                action(UP,"Экспорт","Сохранить в fox-look.json",false,()->note=c.transfer(false)?"fox-look.json":"Ошибка записи");
                action(DOWN,"Импорт","Загрузить из fox-look.json",true,()->note=c.transfer(true)?"Импорт готов":"Ошибка файла");
                action(RESET,"Сброс внешности","Вернуть облик Дапота",true,()->c.look=Look.DEFAULT);
            }
        }



        int center=44+preview/2;
        for(int i=-1;i<=1;i++){
            int dir=i,ax=center+26*i;
            button(i<0?"Повернуть влево":i>0?"Повернуть вправо":"Вид спереди",ax-13,h-37,26,22,false,
                ()->angle=dir==0?0:angle+dir*30,over->{
                    if(over)art.box(ax-12,h-36,24,20,10,0xe6efff);
                    (dir<0?LEFT:dir>0?RIGHT:RESET).paint(art.g,ax,h-26,13,dir==0?BLUE:INK);
                });
        }
        button("Готово",x+w-55,h-29,55,22,false,this::onClose,over->{
            art.box(x+w-55,h-29,55,22,11,over?0x0951c9:BLUE);
            art.text("Готово",x+w-28,h-18,10,true,WHITE,49,true);
        });
    }
    void repaint(){
        art.g.setComposite(java.awt.AlphaComposite.Clear);
        art.g.fillRect(0,0,total,h);
        art.g.setComposite(java.awt.AlphaComposite.SrcOver);
        art.box(0,0,total,h,18,BASE);
        art.stage(44,preview,h,Characters.NAMES[c.look.kit()],c.look.kit()==1);
        art.text("EARS & TAIL",x+2,14,8,true,MUTED,w-4,false);
        art.text(pages[page],x+1,31,16,true,INK,w-2,false);
        art.box(x,46,w,row*29,12,c.dark?0x242936:WHITE);
        for(int i=1;i<row;i++)art.box(x+25,45+i*29,w-35,1,0,0xeff1f5);
        for(Control ctrl:controls)ctrl.paint.render(ctrl.over);
        art.text(status,x+2,h-18,9,false,MUTED,w-61,false);
        art.upload();dirty=false;
    }
    public void removed(){
        if(art!=null){art.close();art=null;}
        super.removed();
    }
    public boolean mouseClicked(MouseButtonEvent e,boolean dbl){
        if(e.x()>=left+44&&e.x()<left+x-12&&e.y()>y+9&&e.y()<y+h-40){
            dragging=true;return true;
        }
        return super.mouseClicked(e,dbl);
    }
    public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
        if(dragging){angle=(angle+(int)Math.round(dx*2))%360;return true;}
        return super.mouseDragged(e,dx,dy);
    }
    public boolean mouseReleased(MouseButtonEvent e){
        dragging=false;return super.mouseReleased(e);
    }
    public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        String msg=page==6?(note.isEmpty()?Fox.status():note):
            page==7?(EarsCompat.failed?"Ошибка API":EarsCompat.installed?"Ears найден":"Ears отсутствует"):note;
        String hint="";
        for(Control ctrl:controls){
            boolean hover=ctrl.isMouseOver(mx,my)||ctrl.isFocused();
            if(hover&&(ctrl.getX()<left+44||ctrl.getY()>y+h-40||ctrl.getY()>=y+162&&page==0))hint=ctrl.getMessage().getString();
            if(ctrl.over!=hover){dirty=true;ctrl.over=hover;}
        }
        if(!hint.isEmpty()&&note.isEmpty())msg=hint;
        if(!status.equals(msg)){status=msg;dirty=true;}
        if(dirty)repaint();
        art.draw(g,left,y);
        var player=minecraft.player;
        if(player!=null){
            var state=minecraft.getEntityRenderDispatcher().getRenderer(player).createRenderState(player,1);
            if(state instanceof LivingEntityRenderState s){
                s.shadowPieces.clear();s.outlineColor=0;s.bodyRot=180+angle;s.yRot=0;s.xRot=0;
                float lateral=(float)Math.sin(Math.toRadians(angle));
                float shift=c.enabled&&c.look.has(Look.TAIL)?-.46f*lateral:0;
                float scale=Math.min(55,preview*.335f);
                if(c.look.length()>100)scale*=1-(c.look.length()-100)*.005f;
                g.entity(s,scale,new Vector3f(shift,Math.min(1.33f,64/scale),0),new Quaternionf().rotateZ((float)Math.PI),null,left+44,y+36,left+x-12,y+h-40);
            }
        }
        super.extractRenderState(g,mx,my,dt);
    }
}







