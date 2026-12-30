package fox;

import java.io.*;
import java.net.*;
import java.nio.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.*;

/** MQTT 3.1.1 clean sessions, QoS 0, no retained messages. Public cosmetics only. */
final class PublicSync implements AutoCloseable {
    static final String HOST="test.mosquitto.org";
    record Update(Look look,long until,Set<UUID> nearby){}
    final UUID id;
    volatile Update update;
    volatile Socket socket;
    volatile boolean closed;
    volatile String status="Подключение…";
    final Map<UUID,Wire.State> seen=new ConcurrentHashMap<>();
    final Thread worker;
    PublicSync(UUID id,Update u){
        this.id=id;update=u;
        worker=Thread.ofPlatform().daemon().name("Fox cosmetics").start(this::run);
    }
    void run(){
        int delay=4;
        while(!closed){
            try{session();}
            catch(Exception e){
                if(closed)return;
                status="Нет связи • повтор";
                System.err.println("Fox network: "+e.getClass().getSimpleName()+" "+e.getMessage());
                seen.clear();
                try{Thread.sleep(1000L*delay);}catch(InterruptedException stop){return;}
                delay=Math.min(60,delay*2);
            }
        }
    }
    static String topic(UUID id,long day)throws Exception{
        var buf=ByteBuffer.allocate(24).putLong(day).putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits());
        return "foxcharacter/v4/"+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(buf.array()),0,16);
    }
    static void send(OutputStream out,int type,byte[] body)throws IOException{
        if(body.length>=128)throw new IOException();
        out.write(type);out.write(body.length);out.write(body);out.flush();
    }
    void session()throws Exception{
        try(Socket raw=new Socket()){
            socket=raw;if(closed)return;
            raw.connect(new InetSocketAddress(HOST,8886),7000);
            raw.setSoTimeout(7000);
            var factory=(SSLSocketFactory)SSLSocketFactory.getDefault();
            try(SSLSocket ssl=(SSLSocket)factory.createSocket(raw,HOST,8886,true)){
                var params=ssl.getSSLParameters();params.setEndpointIdentificationAlgorithm("HTTPS");
                ssl.setSSLParameters(params);ssl.startHandshake();
                var in=new DataInputStream(new BufferedInputStream(ssl.getInputStream()));
                var out=new BufferedOutputStream(ssl.getOutputStream());
                var bytes=new ByteArrayOutputStream();
                var data=new DataOutputStream(bytes);
                data.writeUTF("MQTT");data.writeByte(4);data.writeByte(2);data.writeShort(40);
                data.writeUTF("fx"+UUID.randomUUID().toString().replace("-","").substring(0,20));
                send(out,16,bytes.toByteArray());
                if(in.readInt()!=0x20020000)throw new IOException("CONNACK");
                status="В сети";
                int seq=1,count=0;
                long day=-1,last=0,event=-1,window=0,received=System.currentTimeMillis(),ping=0;
                Map<String,UUID> topics=new HashMap<>();
                Set<UUID> prev=null;
                String mine="";
                Look sent=null;
                while(!closed){
                    long now=System.currentTimeMillis();
                    var u=update;
                    if(now-window>=1000){
                        window=now;count=0;
                        seen.values().removeIf(s->now-s.stamp()>30000||!u.nearby.contains(s.id()));
                    }
                    if(now-received>60000)throw new IOException("No response");
                    if(now-ping>20000){send(out,192,new byte[0]);ping=now;}
                    if(day!=now/86400000L||!u.nearby.equals(prev)){
                        day=now/86400000L;
                        mine=topic(id,day);
                        Map<String,UUID> next=new HashMap<>();
                        for(var uuid:u.nearby)next.put(topic(uuid,day),uuid);
                        for(String key:topics.keySet())if(!next.containsKey(key)){
                            bytes.reset();data.writeShort(seq++);data.writeUTF(key);
                            send(out,162,bytes.toByteArray());
                        }
                        for(String key:next.keySet())if(!topics.containsKey(key)){
                            bytes.reset();data.writeShort(seq++);data.writeUTF(key);data.writeByte(0);
                            send(out,130,bytes.toByteArray());
                        }
                        if(seq>64000)throw new IOException();
                        topics=next;prev=u.nearby;
                    }
                    if(now-last>=350&&(!u.look.equals(sent)||u.until!=event||now-last>=10000)){
                        bytes.reset();data.writeUTF(mine);data.writeLong(now);data.writeShort((int)Math.clamp(u.until-now,0,1500));
                        for(int v:u.look.fields())data.writeInt(v);
                        send(out,48,bytes.toByteArray());sent=u.look;event=u.until;last=now;
                    }
                    ssl.setSoTimeout(120);
                    int type;
                    try{type=in.readUnsignedByte();}catch(SocketTimeoutException timeout){continue;}
                    ssl.setSoTimeout(3000);
                    received=now;
                    int len=in.readUnsignedByte();
                    if(len>=128||++count>160)throw new IOException("Packet limit");
                    byte[] payload=new byte[len];in.readFully(payload);
                    if(type!=48||len!=mine.length()+48)continue;
                    var packet=ByteBuffer.wrap(payload);
                    if(packet.getShort()!=mine.length())continue;
                    String key=new String(payload,2,mine.length(),java.nio.charset.StandardCharsets.US_ASCII);
                    UUID other=topics.get(key);
                    if(other==null)continue;
                    packet.position(2+mine.length());
                    long stamp=packet.getLong();int duration=packet.getShort();
                    var old=seen.get(other);
                    if(stamp<now-15000||stamp>now+5000||duration<0||duration>1500||old!=null&&stamp<=old.stamp())continue;
                    int[] f=new int[9];for(int i=0;i<9;i++)f[i]=packet.getInt();
                    try{seen.put(other,new Wire.State(other,stamp,duration==0?0:now+duration,Look.from(f)));}
                    catch(IllegalArgumentException ignored){}
                }
            }
        }
    }
    public void close(){
        closed=true;worker.interrupt();seen.clear();
        try{if(socket!=null)socket.close();}catch(IOException ignored){}
    }
}
