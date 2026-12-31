package fox;

/** Compact, immutable appearance shared by the renderer and network. */
record Look(int flags,int color,int lift,int left,int right,int length,int power,int speed,int kit) {
    static final int EARS=1,TAIL=2,CREST=4,EYES=8,FIRE=16,SPARKS=32,FLAT=64;
    static final Look DEFAULT=new Look(EARS|TAIL|SPARKS,0xe58440,0,0,0,100,2,100,0);
    static final Look HIDDEN=DEFAULT.with(0,0);
    Look {
        if(flags<0||flags>127||color<0||color>0xffffff||lift< -20||lift>30||
           left< -20||left>30||right< -20||right>30||length<60||length>120||
           power<1||power>3||speed<50||speed>150||kit<0||kit>=Characters.SETS.length)throw new IllegalArgumentException();
    }
    Look nextKit(){
        int k=(kit+1)%Characters.SETS.length;
        return with(8,k).with(1,Characters.COLORS[k]).with(0,flags&~(CREST|FLAT) | (k==0?CREST:0));
    }
    boolean has(int bit){return (flags&bit)!=0;}
    int[] fields(){return new int[]{flags,color,lift,left,right,length,power,speed,kit};}
    static Look from(int[] a){return new Look(a[0],a[1],a[2],a[3],a[4],a[5],a[6],a[7],a[8]);}
    Look with(int index,int value){var a=fields();a[index]=value;return from(a);}
    Look flip(int bit){return with(0,flags^bit);}
}
