package fox;
import java.net.*;
import java.util.*;
import java.nio.file.*;
/** Optional private relay for one group, run with the key file and UDP port. */
public final class Relay {
    public static void main(String[] args)throws Exception{
        run(new DatagramSocket(Integer.parseInt(args[1])),Files.readString(Path.of(args[0])).trim());
    }
    static void run(DatagramSocket socket,String key)throws Exception{
        var group=new Wire(key);
        Map<SocketAddress,Long> clients=new HashMap<>();
        Map<UUID,Long> stamps=new HashMap<>();
        var packet=new DatagramPacket(new byte[Wire.SIZE+1],Wire.SIZE+1);
        int count=0;long window=0;
        while(!socket.isClosed()){
            packet.setLength(Wire.SIZE+1);
            try{socket.receive(packet);}catch(SocketException e){if(socket.isClosed())return;throw e;}
            long now=System.currentTimeMillis();
            if(now-window>=1000){window=now;count=0;stamps.values().removeIf(t->t<now-10000);}
            if(++count>160){Thread.sleep(20);continue;}
            Wire.State state;
            try{state=group.decode(packet.getData(),packet.getLength(),now);}
            catch(java.security.GeneralSecurityException|IllegalArgumentException e){continue;}
            var source=packet.getSocketAddress();
            clients.values().removeIf(t->now-t>8000);
            if((clients.size()>=16&&!clients.containsKey(source))||state.stamp()<=stamps.getOrDefault(state.id(),0L))continue;
            stamps.put(state.id(),state.stamp());clients.put(source,now);
            for(var peer:clients.keySet())if(!peer.equals(source))
                socket.send(new DatagramPacket(packet.getData(),Wire.SIZE,peer));
        }
    }
}
