package fox;
import java.util.*;
import java.net.*;
public class Checks {
    static final String key=Base64.getEncoder().encodeToString(new byte[32]);
    static void require(boolean ok){if(!ok)throw new AssertionError();}
    static void waitFor(java.util.function.BooleanSupplier condition)throws Exception{
        for(int i=0;i<100;i++){if(condition.getAsBoolean())return;Thread.sleep(50);}
        throw new AssertionError("Network timeout");
    }
    static void group(boolean relay)throws Exception{
        var a=UUID.randomUUID();var b=UUID.randomUUID();var c=UUID.randomUUID();
        var ids=Set.of(a,b,c);
        var look=Look.DEFAULT;
        String host="127.0.0.1:";
        try(var hub=new DatagramSocket(0,InetAddress.getLoopbackAddress())){
            String url=host+hub.getLocalPort();
            if(relay)Thread.startVirtualThread(()->{try{Relay.run(hub,key);}catch(Exception e){throw new RuntimeException(e);}});
            try(var x=new Peer(a,42171,relay?url:host+"42172,"+host+"42173",key,look);
                var y=new Peer(b,42172,relay?url:host+"42171,"+host+"42173",key,look);
                var z=new Peer(c,42173,relay?url:host+"42171,"+host+"42172",key,look)){
                for(var p:List.of(x,y,z))p.publish(look,0,ids);
                waitFor(()->x.seen.size()==2&&y.seen.size()==2&&z.seen.size()==2);
                long until=System.currentTimeMillis()+1500;
                x.publish(look.flip(16),until,ids);
                waitFor(()->y.seen.get(a).tongueUntil()==until&&z.seen.get(a).look().has(16));
                y.publish(look,0,Set.of(c));require(!y.seen.containsKey(a));
                y.publish(look,0,ids);waitFor(()->y.seen.containsKey(a));
                if(!relay){
                    z.close();
                    waitFor(()->x.seen.containsKey(b));
                    Thread.sleep(8000);
                    require(!x.seen.containsKey(c));
                    try(var restart=new Peer(c,42173,host+"42171",key,look)){
                        restart.publish(look,0,ids);
                        waitFor(()->x.seen.containsKey(c)&&restart.seen.containsKey(a));
                    }
                }
                System.out.println((relay?"Relay":"Direct")+" OK");
            }
        }
    }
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
        var w=new Wire(key);long now=System.currentTimeMillis();
        var s=new Wire.State(UUID.randomUUID(),now,0,Look.DEFAULT);
        byte[] bytes=w.encode(s);
        require(w.decode(bytes,bytes.length,now).equals(s));
        try{w.decode(bytes,bytes.length-1,now);throw new AssertionError();}catch(IllegalArgumentException good){}
        try{w.decode(bytes,bytes.length,now+11000);throw new AssertionError();}catch(IllegalArgumentException good){}
        bytes[33]^=1;
        try{w.decode(bytes,bytes.length,now);throw new AssertionError();}catch(java.security.GeneralSecurityException good){}
        try{Look.DEFAULT.with(5,999);throw new AssertionError();}catch(IllegalArgumentException good){}
        require(Icons.values().length>=9);collisionChecks();group(false);group(true);
        var migrated=Settings.JSON.fromJson("{\"compat\":false}",Settings.class);
        require(migrated.hideEars);
        require(!Look.DEFAULT.has(3)&&migrated.others);
        var config=Settings.load();
        for(int i=0;i<5;i++)require(Look.DEFAULT.nextKit().with(8,i).kit()==i);
        config.hideEars=false;
        require(config.save()&&!Settings.load().hideEars);
        config.hideEars=true;
        config.look=Look.DEFAULT.flip(16).with(5,80);
        require(config.save()&&Settings.load().look.equals(config.look));
        require(config.transfer(false));
        require(!java.nio.file.Files.readString(Settings.EXPORT).contains(config.key));
        config.look=Look.DEFAULT;
        require(config.transfer(true)&&config.look.has(16));
        System.out.println("Settings OK");
    }
}






