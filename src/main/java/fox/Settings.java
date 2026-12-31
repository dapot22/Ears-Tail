package fox;
import com.google.gson.*;
import java.util.*;
import java.nio.file.*;
import java.io.IOException;

final class Settings {
    static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    static final Path FILE=Path.of("config","fox-character.json"), EXPORT=FILE.resolveSibling("fox-look.json");
    Look look=Look.DEFAULT;
    boolean enabled=true,otherEffects=true,particles=true,collision=true,hideEars=true,dark=false,network=true;
    int distance=48;

    Look sharedLook(){return enabled?look:Look.HIDDEN;}

    static Settings load(){
        if(!Files.exists(FILE)){
            Settings s=new Settings();
            s.save();return s;
        }
        try{
            var s=JSON.fromJson(Files.readString(FILE),Settings.class);

            Objects.requireNonNull(s.look);
            s.distance=Math.clamp(s.distance,16,96);return s;
        }catch(Exception e){System.err.println("Fox config: "+e);return new Settings();}
    }
    boolean save(){
        try{
            Files.createDirectories(FILE.getParent());
            Path tmp=Files.createTempFile(FILE.getParent(),"fox",".tmp");
            Files.writeString(tmp,JSON.toJson(this));
            Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING);return true;
        }catch(IOException e){System.err.println(e);return false;}
    }
    boolean transfer(boolean importing){
        try{
            if(importing)look=Objects.requireNonNull(JSON.fromJson(Files.readString(EXPORT),Look.class));
            else Files.writeString(EXPORT,JSON.toJson(look));
            return true;
        }catch(Exception e){return false;}
    }
}
