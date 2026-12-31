package fox;

import java.net.*;
import java.util.*;
import java.nio.*;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import javax.crypto.*;
import javax.crypto.spec.*;
import static fox.SyncProtocol.*;

/** One authenticated stream per ephemeral key pair. Identity is not attested by Minecraft. */
final class MeshLink {
    static final SecureRandom rng=new SecureRandom();
    static byte[] hash(byte[]... parts)throws Exception{
        var digest=MessageDigest.getInstance("SHA-256");
        for(byte[] part:parts)digest.update(part);
        return digest.digest();
    }
    static byte[] tag(String room,UUID id)throws Exception{
        check(id.variant()==2&&id.version()>=1&&id.version()<=8);
        return Arrays.copyOf(hash(new byte[]{6},HexFormat.of().parseHex(room),ByteBuffer.allocate(16)
            .putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits()).array()),16);
    }
    final UUID id;
    final byte[] pub,me,peer;
    final SecretKeySpec out,in;
    InetSocketAddress lan,wan,path;
    long sent,received,ack,version,last,lastSend,lastSignal,started,signalSeq,remoteSignal;
    long announced;
    int count;
    boolean reply;
    State state;
    MeshLink(UUID id,byte[] pub,byte[] me,byte[] peer,KeyPair local,long now)throws Exception{
        this.id=id;this.pub=pub;this.me=me;this.peer=peer;started=now;announced=now;
        var exchange=KeyAgreement.getInstance("X25519");
        exchange.init(local.getPrivate());
        exchange.doPhase(KeyFactory.getInstance("X25519").generatePublic(new X509EncodedKeySpec(pub)),true);
        byte[] secret=exchange.generateSecret();
        out=new SecretKeySpec(hash(secret,me,peer),"AES");
        in=new SecretKeySpec(hash(secret,peer,me),"AES");
    }
    byte[] seal(byte kind,byte[] data)throws Exception{
        byte[] nonce=new byte[12];rng.nextBytes(nonce);
        var cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE,out,new GCMParameterSpec(128,nonce));
        cipher.updateAAD(new byte[]{kind});
        return ByteBuffer.allocate(28+data.length).put(nonce).put(cipher.doFinal(data)).array();
    }
    ByteBuffer open(byte kind,byte[] data)throws Exception{
        var cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,in,new GCMParameterSpec(128,data,0,12));
        cipher.updateAAD(new byte[]{kind});
        return ByteBuffer.wrap(cipher.doFinal(data,12,data.length-12));
    }
    byte[] packet(State local,long revision,boolean bye)throws Exception{
        boolean full=!bye&&ack<revision;
        var body=ByteBuffer.allocate(full?63:25);
        body.putLong(++sent).putLong(revision).putLong(version).put((byte)(bye?2:full?1:0));
        if(full){
            for(int v:local.look().fields())body.putInt(v);
            body.putShort((short)Math.clamp(local.tongueUntil()-System.currentTimeMillis(),0,1500));
        }
        byte[] data=seal((byte)1,body.array());
        return ByteBuffer.allocate(16+data.length).put(me).put(data).array();
    }
    boolean accept(byte[] bytes,InetSocketAddress from,long revision,long now)throws Exception{
        check(bytes.length==69||bytes.length==107);
        var b=open((byte)1,Arrays.copyOfRange(bytes,16,bytes.length));
        long seq=b.getLong(),rev=b.getLong(),confirmed=b.getLong();
        int type=b.get();
        check(seq>received&&confirmed>=0&&confirmed<=revision&&rev>0&&type>=0&&type<=2);
        check(b.remaining()==(type==1?38:0));
        if(type==1){
            int[] values=new int[9];
            for(int i=0;i<9;i++)values[i]=b.getInt();
            int ms=b.getShort()&65535;check(ms<=1500);
            Look look=Look.from(values);
            if(rev>version){
                state=new State(id,look,ms==0?0:System.currentTimeMillis()+ms);
                version=rev;
            }
            reply=true;
        }
        received=seq;ack=confirmed;last=now;path=from;
        return type!=2;
    }
}
