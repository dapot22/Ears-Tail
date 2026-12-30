package fox;
record Characters(int tip,int brush,int ivory,float[] widths){
    static final String[] NAMES={"Дапот","Иней","Рыжий лис","Амурский тигр","Белый кролик"};
    static final int[] COLORS={0xe58440,0x9ebddd,0xec7321,0xe6a24e,0xfff8fb};
    static final Characters[] SETS={
        new Characters(0x482729,0xab5148,0xfff5e9,new float[]{4.4f,4.2f,3.8f,3.4f,3,2.7f,2.4f,2.1f,1.9f}),
        new Characters(0x28354d,0x597599,0xdffaff,new float[]{3,3.6f,4.1f,4.5f,4.3f,3.7f,2.8f}),
        new Characters(0x75351e,0xfff7ea,0xfff7ea,new float[]{3,4,5,6,6.6f,6,5.5f,4,2.7f}),
        new Characters(0x281e24,0xffe6c6,0xffefd7,new float[]{3,2.8f,2.65f,2.6f,2.5f,2.45f,2.4f,2.55f,2.8f}),
        new Characters(0x975e77,0xfff7fc,0xffafbf,new float[]{3,4,4})
    };
}

