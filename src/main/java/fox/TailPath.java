package fox;

/** Absolute joint headings in the body's local frame. Evaluated at 20 Hz. */
final class TailPath {
    static final int N=9;
    final float[] pitch=new float[N],yaw=new float[N],oldPitch=new float[N],oldYaw=new float[N];
    final float[] natural=new float[N],swing=new float[N];
    float clearance,side,turn,kick,phase,activity;
    boolean ready,grounded;
    int count;
    float stride;
    interface Solid {boolean hits(double x,double y,double z,double radius);}
    static float sin(float x){return (float)Math.sin(x);}
    static float mix(float a,float b,float t){return a+(b-a)*t;}
    void animate(Look look,float speed,float lift,float rotation,boolean ground,boolean quiet,float emotion,float offset){
        System.arraycopy(pitch,0,oldPitch,0,N);
        System.arraycopy(yaw,0,oldYaw,0,N);
        if(ready&&!grounded&&ground)kick=13;
        grounded=ground;
        kick*=.78f;
        turn=mix(turn,Math.clamp(-rotation*1.65f,-34,34),.35f);
        activity=mix(activity,speed,.27f);
        phase+=(quiet?.22f:1+activity*.82f)*look.speed()/100f;
        float t=phase+offset;
        count=Characters.SETS[look.kit()].widths().length;
        stride=2.65f*look.length()/1600;
        for(int i=0;i<count;i++){
            float u=(float)i/(count-1);
            float wave=t*.096f-u*2.35f;
            float twitch=(float)Math.pow(Math.max(0,sin(t*.041f)),12);
            natural[i]=(look.kit()==2?-39:look.kit()==3?-25:-30)+look.lift()+lift+u*((look.kit()==2?71:look.kit()==3?38:52)-activity*18)+emotion*14
                +(quiet?1:3+activity*5)*sin(t*.135f-u*2.8f)
                +u*(6*sin(wave*.69f)+twitch*9)-kick*(1-u*1.5f);
            swing[i]=(quiet?3:8+activity*14+emotion*16)*(0.35f+u)*sin(wave)
                +turn*(.35f+u*.85f)+u*(6*sin(t*.041f)+twitch*8*sin(t*.47f));
        }
    }
    // Try the resting curve first, then increasingly high arcs or sideways sweeps.
    // The brush is included in the probe, even beyond the last pivot.
    int free(Solid solid,float up,float across){
        double x=0,y=0,z=.14;
        for(int i=0;i<count+2;i++){
            int j=Math.min(i,count-1);
            double a=Math.toRadians(targetPitch(j,up)),b=Math.toRadians(targetYaw(j,across));
            double d=(i<count?stride:.15)*Math.cos(a);
            x+=d*Math.sin(b);y+=(i<count?stride:.15)*Math.sin(a);z+=d*Math.cos(b);
            if(solid.hits(x,y,z,i>=count?.1:.135-.05*j/count))return i;
        }
        return count+2;
    }
    float targetPitch(int i,float up){
        return Math.clamp(natural[i]+up*(1-.38f*i/(count-1)),-79,83);
    }
    float targetYaw(int i,float across){
        return Math.clamp(swing[i]*(1-Math.abs(across)/115)+across,-97,97);
    }
    static final int[][] routes={{0,0},{12,0},{24,0},{36,0},{14,32},{48,0},{30,52},{63,0},{35,72},{78,0},{48,87},{92,0},{95,88},{120,0}};
    void resolve(Solid solid){
        int best=-1;
        float up=0,across=0;
        if(solid!=null){
            int prefer=side<0?-1:1;
            search:for(int[] option:routes){
                for(int sign=1;sign>=-1;sign-=2){
                    int shift=option[1]*sign*prefer;
                    int clear=free(solid,option[0],shift);
                    if(clear>best){best=clear;up=option[0];across=shift;}
                    if(clear==count+2)break search;
                    if(shift==0)break;
                }
            }
        }
        clearance=mix(clearance,up,up>clearance?.72f:.17f);
        side=mix(side,across,Math.abs(across)>Math.abs(side)?.65f:.18f);
        for(int i=0;i<count;i++){
            float rate=!ready?1:up>0||across!=0?.84f:.46f-i*.022f;
            pitch[i]=mix(pitch[i],targetPitch(i,clearance),rate);
            yaw[i]=mix(yaw[i],targetYaw(i,side),rate);
            if(!ready){oldPitch[i]=pitch[i];oldYaw[i]=yaw[i];}
        }
        ready=true;
    }
}

