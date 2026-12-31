package fox;
import java.net.*;
import java.nio.*;
import java.util.Arrays;
import static fox.SyncProtocol.check;

final class Stun {
    static final int MAGIC=0x2112a442;
    final byte[] nonce=new byte[12];
    byte[] request(){
        MeshLink.rng.nextBytes(nonce);
        return ByteBuffer.allocate(20).putInt(0x00010000).putInt(MAGIC).put(nonce).array();
    }
    InetSocketAddress read(byte[] packet)throws Exception{
        var b=ByteBuffer.wrap(packet);
        check(b.getShort()==0x101&&(b.getShort()&65535)==packet.length-20&&b.getInt()==MAGIC);
        check(Arrays.equals(nonce,Arrays.copyOfRange(packet,8,20)));
        b.position(20);
        while(b.remaining()>=4){
            int type=b.getShort()&65535,len=b.getShort()&65535;
            if(type==32&&len==8&&b.getShort()==1){
                int port=(b.getShort()&65535)^(MAGIC>>>16);
                byte[] ip=ByteBuffer.allocate(4).putInt(b.getInt()^MAGIC).array();
                return new InetSocketAddress(InetAddress.getByAddress(ip),port);
            }
            b.position(b.position()+((len+3)&~3));
        }
        throw new IllegalArgumentException();
    }
}
