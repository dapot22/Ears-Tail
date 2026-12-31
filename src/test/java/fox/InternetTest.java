package fox;
import java.util.*;

public class InternetTest {
    public static void main(String[] args)throws Exception{
        String room=SyncProtocol.room("probe-"+UUID.randomUUID()+".test");
        UUID a=UUID.randomUUID(),b=UUID.randomUUID();
        try(var x=new Mesh(room,new SyncProtocol.State(a,Look.DEFAULT,0),true,false);
            var y=new Mesh(room,new SyncProtocol.State(b,Look.HIDDEN,0),true,false)){
            x.allowed=Set.of(b);y.allowed=Set.of(a);
            MeshTest.await("Internet discovery",()->x.seen.containsKey(b)&&y.seen.containsKey(a)
                &&x.discovery.online&&y.discovery.online&&x.external!=null&&y.external!=null);
            y.update(Look.DEFAULT.nextKit(),0);
            MeshTest.await("UDP change",()->x.seen.containsKey(b)&&x.seen.get(b).look().equals(Look.DEFAULT.nextKit()));
        }
    }
}
