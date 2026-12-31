package fox;

import java.io.*;
import java.util.*;
import java.net.*;
import java.nio.*;
import java.util.concurrent.*;
import javax.net.ssl.*;

/** Only rendezvous frames. No appearance or animation data. */
final class Discovery implements AutoCloseable {
    record Notice(byte[] bytes,InetAddress source){}
    final BlockingQueue<Notice> incoming=new ArrayBlockingQueue<>(256);
    final BlockingQueue<byte[]> offers=new ArrayBlockingQueue<>(128);
    final String topic;
    final byte[] hello;
    volatile InetSocketAddress stun;
    volatile boolean closed,online;
    volatile MulticastSocket group;
    volatile Socket socket;
    Thread lan,cloud;
    Discovery(String room,byte[] hello,int port,boolean internet){
        this.hello=hello;topic="eat/6/"+room;
        lan=Thread.startVirtualThread(()->{if(port!=0)local(port);});
        if(internet)cloud=Thread.startVirtualThread(this::internet);
    }
    void local(int port){
        try(var sock=new MulticastSocket(null)){
            group=sock;sock.setReuseAddress(true);sock.bind(new InetSocketAddress(38763));
            sock.setSoTimeout(250);sock.setTimeToLive(1);
            var dest=new InetSocketAddress("239.255.84.63",38763);
            var interfaces=new ArrayList<NetworkInterface>();
            for(var nic:Collections.list(NetworkInterface.getNetworkInterfaces())){
                if(!nic.isUp()||!nic.supportsMulticast())continue;
                if(nic.inetAddresses().noneMatch(a->a instanceof Inet4Address&&a.isSiteLocalAddress()))continue;
                try{sock.joinGroup(dest,nic);interfaces.add(nic);}catch(IOException ignored){}
            }
            byte[] msg=ByteBuffer.allocate(62).put(hello).putShort((short)port).array();
            long next=0;
            while(!closed){
                if(System.nanoTime()>next){
                    for(var nic:interfaces){
                        try{sock.setNetworkInterface(nic);sock.send(new DatagramPacket(msg,msg.length,dest));}catch(IOException ignored){}
                    }
                    next=System.nanoTime()+4_000_000_000L;
                }
                var packet=new DatagramPacket(new byte[63],63);
                try{sock.receive(packet);}catch(SocketTimeoutException e){continue;}
                if(packet.getLength()==62&&packet.getAddress().isSiteLocalAddress())
                    incoming.offer(new Notice(Arrays.copyOf(packet.getData(),62),packet.getAddress()));
            }
        }catch(IOException ignored){}
    }
    void internet(){
        int delay=1;
        while(!closed){
            try{
                var host=Arrays.stream(InetAddress.getAllByName("stun.cloudflare.com")).filter(a->a instanceof Inet4Address).findFirst();
                if(host.isPresent())stun=new InetSocketAddress(host.get(),3478);
                session();
            }catch(Exception e){
                online=false;
                if(closed)return;
                try{Thread.sleep(1000L*delay+ThreadLocalRandom.current().nextInt(800));}
                catch(InterruptedException stop){return;}
                delay=Math.min(32,delay*2);
            }
        }
    }
    static void send(OutputStream out,int type,byte[] body)throws IOException{
        out.write(type);
        int n=body.length;
        if(n>=128){out.write(128|(n&127));n>>=7;}
        out.write(n);out.write(body);out.flush();
    }
    void session()throws Exception{
        String host="broker.emqx.io";
        try(Socket raw=new Socket()){
            socket=raw;if(closed)return;
            raw.connect(new InetSocketAddress(host,8883),7000);raw.setSoTimeout(7000);
            try(var ssl=(SSLSocket)((SSLSocketFactory)SSLSocketFactory.getDefault()).createSocket(raw,host,8883,true)){
                var params=ssl.getSSLParameters();params.setEndpointIdentificationAlgorithm("HTTPS");
                ssl.setSSLParameters(params);ssl.startHandshake();
                var in=new DataInputStream(new BufferedInputStream(ssl.getInputStream()));
                var out=new BufferedOutputStream(ssl.getOutputStream());
                var buf=new ByteArrayOutputStream();var data=new DataOutputStream(buf);
                data.writeUTF("MQTT");data.writeByte(4);data.writeByte(2);data.writeShort(40);
                data.writeUTF("et"+UUID.randomUUID().toString().substring(0,20));
                send(out,16,buf.toByteArray());
                if(in.readInt()!=0x20020000)throw new IOException();
                buf.reset();data.writeShort(1);data.writeUTF(topic);data.writeByte(0);send(out,130,buf.toByteArray());
                if(in.readInt()!=0x90030001||in.readUnsignedByte()!=0)throw new IOException();
                online=true;
                long next=0,ping=0,last=System.currentTimeMillis(),window=0;
                int count=0;
                while(!closed){
                    long now=System.currentTimeMillis();
                    if(now-last>50000)throw new IOException();
                    if(now-window>=1000){window=now;count=0;}
                    if(now>=ping){send(out,192,new byte[0]);ping=now+18000;}
                    byte[] msg=now>=next?hello:offers.poll();
                    if(msg!=null){
                        if(msg==hello)next=now+15000;
                        buf.reset();data.writeUTF(topic);data.write(msg);send(out,48,buf.toByteArray());
                    }
                    ssl.setSoTimeout(150);
                    int type;
                    try{type=in.readUnsignedByte();}catch(SocketTimeoutException e){continue;}
                    ssl.setSoTimeout(3000);last=now;
                    int len=in.readUnsignedByte();
                    if(len>=128)len=(len&127)+128*in.readUnsignedByte();
                    if(len>256||++count>512)throw new IOException();
                    byte[] body=new byte[len];in.readFully(body);
                    if(type!=48)continue;
                    var packet=new DataInputStream(new ByteArrayInputStream(body));
                    if(!packet.readUTF().equals(topic))continue;
                    int n=packet.available();
                    if(n==60||n==74)incoming.offer(new Notice(packet.readNBytes(n),null));
                }
            }
        }
    }
    public void close(){
        closed=true;lan.interrupt();if(cloud!=null)cloud.interrupt();
        if(group!=null)group.close();
        try{if(socket!=null)socket.close();}catch(IOException ignored){}
    }
}
