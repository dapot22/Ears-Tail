package fox;
import java.util.*;

public class Checks {
    static void require(boolean ok){if(!ok)throw new AssertionError();}
    static void collisionChecks(){
        var path=new TailPath();
        TailPath.Solid step=(x,y,z,r)->z+r>.85&&y-r<.12;
        TailPath.Solid wall=(x,y,z,r)->z+r>.85;
        for(int i=0;i<140;i++){
            path.animate(Look.DEFAULT,0,0,i==110?27:0,i!=115,false,0,0);
            path.resolve(i<20||i>=80?null:i<50?step:wall);
            for(int j=0;j<path.count;j++){
                require(Float.isFinite(path.pitch[j])&&Float.isFinite(path.yaw[j]));
                require(Math.abs(path.pitch[j]-path.oldPitch[j])<60);
            }
            if(i==19)require(path.clearance==0);
            if(i==42)require(path.clearance>10);
            if(i==76)require(Math.abs(path.side)>40||path.clearance>70);
            if(i==109)require(path.clearance<1&&Math.abs(path.side)<1);
            if(i==110)require(path.turn<0);
            if(i==116)require(path.kick>0);
        }
        System.out.println("Tail movement OK");
    }
    public static void main(String[] args)throws Exception{
        UUID id=UUID.randomUUID();
        var actor=Fox.actorFor(42,id);
        actor.look=Look.DEFAULT;
        require(Fox.actorFor(42,id)==actor&&Fox.actors.size()==1);
        require(Fox.actorFor(42,UUID.randomUUID())!=actor&&Fox.actors.size()==1);
        Fox.stop();require(Fox.actors.isEmpty());
        System.out.println("Actor lifecycle OK");
        try{Look.DEFAULT.with(5,999);throw new AssertionError();}catch(IllegalArgumentException good){}
        require(Icons.values().length>=9);collisionChecks();
        var migrated=Settings.JSON.fromJson("{\"compat\":false}",Settings.class);
        require(migrated.hideEars);
        require(migrated.network&&migrated.sharedLook().has(1)&&migrated.sharedLook().has(2));
        migrated.look=migrated.look.flip(1).nextKit();
        require(!migrated.sharedLook().has(1)&&migrated.sharedLook().has(2));
        migrated.enabled=false;
        require(migrated.sharedLook().flags()==0);
        migrated.enabled=true;
        require(migrated.sharedLook().equals(migrated.look));
        require(Settings.JSON.fromJson(Settings.JSON.toJson(migrated),Settings.class).sharedLook().equals(migrated.look));
        var config=Settings.load();
        for(int i=0;i<5;i++)require(Look.DEFAULT.nextKit().with(8,i).kit()==i);
        config.hideEars=false;
        require(config.save()&&!Settings.load().hideEars);
        config.hideEars=true;
        config.look=Look.DEFAULT.flip(16).with(5,80);
        require(config.save()&&Settings.load().look.equals(config.look));
        require(config.transfer(false));
        require(!java.nio.file.Files.readString(Settings.EXPORT).contains("\"network\""));
        config.look=Look.DEFAULT;
        require(config.transfer(true)&&config.look.has(16));
        System.out.println("Settings OK");
    }
}
