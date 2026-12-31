package fox;
import java.net.*;
import java.util.*;
import java.nio.*;
import java.security.*;
import static fox.SyncProtocol.*;

/** One worker owns every link. Game thread sees immutable snapshots only. */
class Mesh implements AutoCloseable {
    final UUID id;
    final String room;
    final boolean internet,lan;
    volatile Set<UUID> allowed=Set.of();
    volatile Map<UUID,State> seen=Map.of();
    volatile String status="Поиск игроков";
    private volatile State local;
    private volatile boolean closed;
    
    private final Map<UUID,MeshLink> links=new HashMap<>();
    private final Map<UUID,byte[]> tags=new HashMap<>();
    private byte[] me;
    private KeyPair keys;
    private DatagramSocket sock;
    volatile Discovery discovery;
    volatile InetSocketAddress external;

    private final Stun stun=new Stun();
    private long revision=1,lastHello;
    private State current;
    Mesh(String room,State initial,boolean internet){
        this(room,initial,internet,true);
    }
    Mesh(String room,State initial,boolean internet,boolean lan){
        this.lan=lan;
        this.room=room;id=initial.id();local=initial;this.internet=internet;
        Thread.ofVirtual().name("EarsTail Mesh").start(this::run);
    }
    void update(Look look,long until){
        if(!local.look().equals(look)||local.tongueUntil()!=until)local=new State(id,look,until);
    }
    public void close(){closed=true;seen=Map.of();}
    static long now(){return System.nanoTime()/1_000_000L;}
    private void run(){
        while(!closed){
            try(var socket=new DatagramSocket(new InetSocketAddress("0.0.0.0",0))){
                sock=socket;int port=sock.getLocalPort();sock.setSoTimeout(35);
                keys=KeyPairGenerator.getInstance("X25519").generateKeyPair();
                me=MeshLink.tag(room,id);
                var hello=ByteBuffer.allocate(60).put(me).put(keys.getPublic().getEncoded()).array();
                try(var signals=new Discovery(room,hello,lan?port:0,internet)){
                    discovery=signals;
                    loop();
                }
            }catch(Exception e){
                if(!closed){
                    status="Переподключение";
                    try{Thread.sleep(1500);}catch(InterruptedException ignored){}
                }
            }finally{links.clear();seen=Map.of();external=null;}
        }
    }
    private void loop()throws Exception{
        long tick=0,probe=0,window=0,start=now();
        int received=0;
        var packet=new DatagramPacket(new byte[513],513);
        Set<UUID> prior=null;
        while(!closed){
            long time=now();
            if(time-window>=1000){window=time;received=0;links.values().forEach(l->l.count=0);}
            if(time>=tick){
                tick=time+75;
                var roster=allowed;
                if(roster!=prior){
                    tags.keySet().retainAll(roster);
                    for(UUID uuid:roster)if(!uuid.equals(id)&&!tags.containsKey(uuid)&&tags.size()<256)
                        tags.put(uuid,MeshLink.tag(room,uuid));
                    links.keySet().retainAll(tags.keySet());prior=roster;
                }
                if(discovery.stun!=null&&time>=probe){
                    probe=time+(external==null?4000:20000);
                    send(stun.request(),discovery.stun);
                }
                for(int i=0;i<32;i++){
                    var n=discovery.incoming.poll();if(n==null)break;
                    try{notice(n,time);}catch(Exception ignored){}
                }
                if(local!=current){current=local;revision++;}
                Map<UUID,State> next=new HashMap<>();
                boolean failed=false,waiting=false;
                links.values().removeIf(l->l.path==null&&time-l.announced>50000);
                for(var l:links.values()){
                    if(l.path!=null&&time-l.last>12000){
                        l.path=null;l.state=null;l.version=0;l.ack=0;l.started=time;l.lastSignal=0;l.announced=time;
                    }
                    if(l.path==null){
                        if(time-l.started>12000)failed=true;
                        if(external!=null&&time-l.lastSignal>=6000){
                            l.lastSignal=time;
                            byte[] tuple=ByteBuffer.allocate(14).putLong(++l.signalSeq)
                                .put(external.getAddress().getAddress()).putShort((short)external.getPort()).array();
                            discovery.offers.offer(ByteBuffer.allocate(74).put(me).put(l.peer).put(l.seal((byte)2,tuple)).array());
                        }
                    }
                    long interval=l.path==null?(time-l.started<6000?400:3500):
                        l.reply?100:l.ack<revision?250:3500;
                    if(time-l.lastSend>=interval){
                        byte[] bytes=l.packet(current,revision,false);
                        if(l.path!=null)send(bytes,l.path);
                        else{send(bytes,l.lan);send(bytes,l.wan);}
                        l.lastSend=time;l.reply=false;
                    }
                    if(l.state!=null)next.put(l.id,l.state);
                    else if(l.path!=null)waiting=true;
                }
                if(!next.equals(seen))seen=Map.copyOf(next);
                status=failed?"Нет связи · UDP закрыт?":waiting?"Синхронизация":
                    !next.isEmpty()?"Подключено · "+next.size():!links.isEmpty()?(links.values().stream().anyMatch(l->l.last>0)?"Переподключение":"Соединение…"):
                    internet&&time-start>15000&&!discovery.online?"Поиск недоступен":
                    internet&&time-start>15000&&external==null?"Нет STUN · UDP":"Поиск игроков";
            }
            packet.setLength(513);
            try{sock.receive(packet);}catch(SocketTimeoutException timeout){continue;}
            if(++received>512){Thread.sleep(10);continue;}
            try{
                var from=(InetSocketAddress)packet.getSocketAddress();
                byte[] bytes=Arrays.copyOf(packet.getData(),packet.getLength());
                if(from.equals(discovery.stun)){external=stun.read(bytes);continue;}
                if(bytes.length!=69&&bytes.length!=107)continue;
                UUID other=find(bytes);
                var link=links.get(other);
                if(link!=null&&++link.count<=20&&!link.accept(bytes,from,revision,now()))links.remove(other);
            }catch(Exception ignored){}
        }
        for(var link:links.values())if(link.path!=null)send(link.packet(current,revision,true),link.path);
    }
    UUID find(byte[] bytes){
        for(var e:tags.entrySet())if(Arrays.equals(bytes,0,16,e.getValue(),0,16))return e.getKey();
        return null;
    }
    void notice(Discovery.Notice notice,long now)throws Exception{
        byte[] bytes=notice.bytes();
        UUID uuid=find(bytes);if(uuid==null)return;
        var l=links.get(uuid);
        if(bytes.length==74){
            if(l==null||!Arrays.equals(bytes,16,32,me,0,16))return;
            var data=l.open((byte)2,Arrays.copyOfRange(bytes,32,74));
            long seq=data.getLong();check(seq>l.remoteSignal);
            byte[] ip=new byte[4];data.get(ip);
            var addr=InetAddress.getByAddress(ip);
            int port=data.getShort()&65535;
            check(!addr.isMulticastAddress()&&!addr.isAnyLocalAddress()&&!addr.isLoopbackAddress()
                &&!addr.isSiteLocalAddress()&&!addr.isLinkLocalAddress()&&(ip[0]&255)<224&&port>=1024);
            l.remoteSignal=seq;l.wan=new InetSocketAddress(addr,port);
            if(l.path==null&&now-l.lastSignal>2500)l.lastSignal=0;
            return;
        }
        byte[] pub=Arrays.copyOfRange(bytes,16,60);
        if(l==null&&links.size()>=32)return;
        if(l==null||!Arrays.equals(pub,l.pub)){
            if(l!=null&&(l.path!=null||now-l.started<2000))return;
            l=new MeshLink(uuid,pub,me,tags.get(uuid),keys,now);
            links.put(uuid,l);
            if(notice.source()==null&&now-lastHello>2000){lastHello=now;discovery.offers.offer(discovery.hello);}
        }
        l.announced=now;
        if(notice.source()!=null){
            int p=ByteBuffer.wrap(bytes).getShort(60)&65535;check(p>=1024);
            l.lan=new InetSocketAddress(notice.source(),p);
        }
    }
    void send(byte[] data,InetSocketAddress dest){
        if(dest!=null)try{sock.send(new DatagramPacket(data,data.length,dest));}catch(java.io.IOException ignored){}
    }
}
