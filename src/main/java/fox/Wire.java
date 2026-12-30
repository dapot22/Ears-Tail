package fox;
import javax.crypto.Cipher;
import javax.crypto.spec.*;
import java.nio.ByteBuffer;
import java.security.*;
import java.util.UUID;

/** One authenticated datagram. The group key must be shared out of band. */
final class Wire {
    static final int SIZE=12+16+4+16+8+8+9*4;
    private static final SecureRandom RANDOM=new SecureRandom();
    private final SecretKeySpec key;
    record State(UUID id,long stamp,long tongueUntil,Look look){}
    Wire(String secret){
        byte[] raw=java.util.Base64.getDecoder().decode(secret);
        if(raw.length!=32)throw new IllegalArgumentException("Expected 32 byte room key");
        key=new SecretKeySpec(raw,"AES");
    }
    private Cipher cipher(int mode,byte[] bytes)throws GeneralSecurityException{
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(mode,key,new GCMParameterSpec(128,bytes,0,12));
        return c;
    }
    byte[] encode(State s)throws GeneralSecurityException{
        byte[] out=new byte[SIZE];
        RANDOM.nextBytes(out);
        ByteBuffer b=ByteBuffer.allocate(SIZE-28);
        b.putInt(0x464f5801).putLong(s.id.getMostSignificantBits()).putLong(s.id.getLeastSignificantBits())
            .putLong(s.stamp).putLong(s.tongueUntil);
        for(int v:s.look.fields())b.putInt(v);
        cipher(Cipher.ENCRYPT_MODE,out).doFinal(b.array(),0,b.capacity(),out,12);
        return out;
    }
    State decode(byte[] data,int len,long now)throws GeneralSecurityException{
        if(len!=SIZE)throw new IllegalArgumentException();
        var b=ByteBuffer.wrap(cipher(Cipher.DECRYPT_MODE,data).doFinal(data,12,SIZE-12));
        if(b.getInt()!=0x464f5801)throw new IllegalArgumentException();
        UUID id=new UUID(b.getLong(),b.getLong());
        long stamp=b.getLong(),until=b.getLong();
        if(stamp<now-10000||stamp>now+10000||until<0||until>stamp+2000)throw new IllegalArgumentException();
        int[] a=new int[9];
        for(int i=0;i<9;i++)a[i]=b.getInt();
        return new State(id,stamp,until,Look.from(a));
    }
}
