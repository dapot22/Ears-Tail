package fox;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.io.IOException;
import java.security.GeneralSecurityException;

/** All DNS, socket and encryption work stays on one daemon per active session. */
final class Peer implements AutoCloseable {
    private final UUID me;
    private final int port;
    private final String key,addresses;
    private volatile boolean closed;
    private volatile DatagramSocket socket;
    volatile String status="…";
    private volatile Look local;
    private volatile long tongue;
    private volatile Set<UUID> allowed=Set.of();
    final Map<UUID,Wire.State> seen=new ConcurrentHashMap<>();
    Peer(UUID id,int port,String addresses,String key,Look look){
        me=id;this.port=port;this.addresses=addresses;this.key=key;local=look;
        Thread.ofPlatform().daemon().name("Fox UDP").start(this::run);
    }
    void update(Look look,long until){local=look;tongue=until;}
    void publish(Look look,long until,Set<UUID> visible){
        allowed=Set.copyOf(visible);local=look;tongue=until;
        seen.keySet().retainAll(allowed);
    }
    void run(){
        while(!closed){
            try{session();}
            catch(Exception e){
                if(closed)return;
                status=e.getClass().getSimpleName();
                seen.clear();
                try{Thread.sleep(3000);}catch(InterruptedException ex){return;}
            }
        }
    }
    private void session()throws Exception{
        Wire wire=new Wire(key);
        Set<SocketAddress> peers=new HashSet<>();
        for(String addr:addresses.split(",")){
            int split=addr.lastIndexOf(':');
            InetAddress ip=InetAddress.getByName(addr.substring(0,split).trim());
            if(ip.isMulticastAddress()||ip.isAnyLocalAddress())throw new IllegalArgumentException();
            peers.add(new InetSocketAddress(ip,Integer.parseInt(addr.substring(split+1).trim())));
        }
        if(peers.size()>16||port<1024)throw new IllegalArgumentException();
        try(DatagramSocket sock=new DatagramSocket(port)){
            socket=sock;sock.setSoTimeout(50);
            status="UDP "+port;
            var input=new DatagramPacket(new byte[Wire.SIZE+1],Wire.SIZE+1);
            long last=0,event=-1,window=0;
            Look prev=null;
            int count=0;
            Map<UUID,Long> stamps=new HashMap<>();
            while(!closed){
                long now=System.currentTimeMillis();
                Look look=local;long until=tongue;
                if(now-window>=1000){
                    count=0;window=now;
                    seen.values().removeIf(s->s.stamp()<now-6500||!allowed.contains(s.id()));
                    stamps.values().removeIf(t->t<now-10000);
                }
                if(now-last>=100&&(now-last>=2000||!look.equals(prev)||until!=event||(until>now&&now-last>=300))){
                    byte[] data=wire.encode(new Wire.State(me,now,until,look));
                    for(var peer:peers)sock.send(new DatagramPacket(data,data.length,peer));
                    last=now;prev=look;event=until;
                }
                if(count>=160){Thread.sleep(40);continue;}
                try{
                    input.setLength(input.getData().length);sock.receive(input);count++;
                    if(!peers.contains(input.getSocketAddress()))continue;
                    var state=wire.decode(input.getData(),input.getLength(),now);
                    var id=state.id();
                    if(id.equals(me)||!allowed.contains(id)||state.stamp()<=stamps.getOrDefault(id,0L))continue;
                    stamps.put(id,state.stamp());seen.put(id,state);
                }catch(SocketTimeoutException|GeneralSecurityException|IllegalArgumentException ignored){}
            }
        }
    }
    public void close(){closed=true;var s=socket;if(s!=null)s.close();seen.clear();}
}

