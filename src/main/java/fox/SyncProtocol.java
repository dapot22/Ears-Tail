package fox;

import java.util.*;
import java.net.*;
import java.security.MessageDigest;
import static java.nio.charset.StandardCharsets.UTF_8;

final class SyncProtocol {
    record State(UUID id,Look look,long tongueUntil){}
    static void check(boolean valid){if(!valid)throw new IllegalArgumentException("Invalid sync frame");}

    static String room(String address){
        String host=address.trim().toLowerCase(Locale.ROOT);
        int port=25565;
        int split=host.lastIndexOf(':');
        if(split>=0&&(host.indexOf(':')==split||host.startsWith("[")&&split>host.indexOf(']'))){
            port=Integer.parseInt(host.substring(split+1));
            host=host.substring(0,split);
        }
        if(host.startsWith("[")&&host.endsWith("]"))host=host.substring(1,host.length()-1);
        if(host.endsWith("."))host=host.substring(0,host.length()-1);
        check(!host.isEmpty()&&port>0&&port<=65535);
        host=host.contains(":")?InetAddress.ofLiteral(host).getHostAddress():IDN.toASCII(host).toLowerCase(Locale.ROOT);
        try{
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(("mc-v1|"+host+"|"+port).getBytes(UTF_8)));
        }catch(java.security.NoSuchAlgorithmException e){throw new AssertionError(e);}
    }
}
