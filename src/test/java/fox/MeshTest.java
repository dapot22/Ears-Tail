package fox;
import java.util.*;
import java.util.function.BooleanSupplier;
import static fox.SyncProtocol.*;

public class MeshTest {
    static final List<Mesh> clients=new ArrayList<>();
    static Mesh join(String room,UUID id){
        var m=new Mesh(room,new State(id,Look.DEFAULT,0),false);
        clients.add(m);return m;
    }
    static void await(String name,BooleanSupplier condition)throws Exception{
        for(int i=0;i<400;i++){
            if(condition.getAsBoolean()){System.out.println(name+" OK");return;}
            Thread.sleep(50);
        }
        throw new AssertionError(name+clients.stream().map(m->m.seen.size()).toList());
    }
    static void group(int n)throws Exception{
        String room=room("group"+n+".test");
        var list=new ArrayList<Mesh>();
        var ids=new HashSet<UUID>();
        for(int i=0;i<n;i++){
            UUID id=UUID.randomUUID();ids.add(id);list.add(join(room,id));
        }
        for(var c:list)c.allowed=Set.copyOf(ids);
        await("mesh "+n,()->list.stream().allMatch(c->c.seen.size()==n-1&&!c.seen.containsKey(c.id)));
        list.forEach(Mesh::close);
    }
    static class Faulty extends Mesh {
        volatile boolean blocked;
        Faulty(String r,UUID id){super(r,new State(id,Look.DEFAULT,0),false);}
        @Override void send(byte[] data,java.net.InetSocketAddress dest){
            if(!blocked)super.send(data,dest);
        }
    }
    static void loss()throws Exception{
        String room=room("loss.test");
        try(var a=new Faulty(room,UUID.randomUUID());var b=new Faulty(room,UUID.randomUUID())){
            a.allowed=Set.of(b.id);b.allowed=Set.of(a.id);
            await("before loss",()->a.seen.size()==1&&b.seen.size()==1);
            a.blocked=b.blocked=true;
            b.update(Look.HIDDEN,0);
            await("expiry",()->a.seen.isEmpty()&&b.seen.isEmpty());
            await("blocked UDP",()->a.status.startsWith("Нет связи")&&b.status.startsWith("Нет связи"));
            a.blocked=b.blocked=false;
            await("recovery",()->a.seen.containsKey(b.id)&&a.seen.get(b.id).look().equals(Look.HIDDEN)&&b.seen.size()==1);
        }
    }
    static void validation()throws Exception{
        var g=java.security.KeyPairGenerator.getInstance("X25519");
        var a=g.generateKeyPair();var b=g.generateKeyPair();
        UUID x=UUID.randomUUID(),y=UUID.randomUUID();
        byte[] tx=MeshLink.tag(room("localhost"),x),ty=MeshLink.tag(room("localhost"),y);
        var p=new MeshLink(y,b.getPublic().getEncoded(),tx,ty,a,0);
        var q=new MeshLink(x,a.getPublic().getEncoded(),ty,tx,b,0);
        var msg=p.packet(new State(x,Look.DEFAULT,0),1,false);
        q.accept(msg,null,1,1);
        try{q.accept(msg,null,1,2);throw new AssertionError();}catch(IllegalArgumentException ok){}
        msg[20]^=1;
        try{q.accept(msg,null,1,3);throw new AssertionError();}catch(javax.crypto.AEADBadTagException ok){}
        try{q.accept(new byte[108],null,1,4);throw new AssertionError();}catch(IllegalArgumentException ok){}
        System.out.println("packet validation OK");
    }
    public static void main(String[] args)throws Exception{
        String r=room("EXAMPLE.org.");
        check(r.equals(room("example.org:25565"))&&!r.equals(room("example.org:25566")));
        check(room("[::1]:25565").equals(room("0:0:0:0:0:0:0:1")));
        try{
            UUID a=UUID.randomUUID(),b=UUID.randomUUID();
            var x=join(r,a);x.allowed=Set.of(b);
            Look kit=Look.DEFAULT.flip(2).nextKit();
            x.update(kit,0);Thread.sleep(500);
            var y=join(r,b);y.allowed=Set.of(a);
            await("late snapshot",()->x.seen.containsKey(b)&&y.seen.containsKey(a)&&y.seen.get(a).look().equals(kit));
            x.update(Look.HIDDEN,0);
            await("hidden",()->y.seen.get(a).look().equals(Look.HIDDEN));
            x.update(kit,System.currentTimeMillis()+1500);
            await("restore + emote",()->y.seen.get(a).tongueUntil()>System.currentTimeMillis());
            y.close();
            await("leave",()->x.seen.isEmpty());
            var z=join(r,b);z.allowed=Set.of(a);
            await("rejoin",()->x.seen.size()==1&&z.seen.size()==1);
            z.close();
            var other=join(room("different.test"),b);other.allowed=Set.of(a);
            await("switch room",()->x.seen.isEmpty());
            validation();loss();group(5);group(10);group(20);
            check(other.seen.isEmpty()&&x.seen.isEmpty());
        }finally{clients.forEach(Mesh::close);}
    }
}
