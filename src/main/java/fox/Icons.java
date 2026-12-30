package fox;
import java.awt.*;
import java.awt.geom.*;

/** Paths use a common 24-unit view box. */
enum Icons {
    FOX("M3 4 L9 8 Q12 7 15 8 L21 4 L20 15 L12 21 L4 15 Z M7 12 L9 13 M17 12 L15 13 M11 17 L13 17"),
    TAIL("M3 19 C15 18 5 5 21 3 C18 6 24 11 17 17 Q11 23 3 19 Z M10 10 L15 11 L15 8 L20 10"),
    EARS("M3 18 Q2 9 5 3 Q11 8 11 14 M21 18 Q22 9 19 3 Q13 8 13 14 M6 20 Q12 15 18 20 M6 10 L7 13 M18 10 L17 13"),
    FIRE("M12 2 C13 9 4 9 5 15 C6 24 21 23 19 13 L17 8 L15 12 Q16 6 12 2 Z M10 20 Q8 16 13 13 Q16 17 14 20"),
    FACE("M8 10 L8 11 M16 10 L16 11 M8 15 Q12 19 16 15"),
    MOVE("M3 8 L9 8 L12 4 L17 9 L21 9 M5 19 L10 16 L13 9 M11 13 L16 15 L18 21 M2 12 L6 12"),
    NET("M2 9 Q12 0 22 9 M5 13 Q12 6 19 13 M9 16 Q12 13 15 16 M12 20 L12 20"),
    LINK("M9 10 L6 13 C0 19 6 24 11 19 L14 16 M10 8 L13 5 C19 -1 24 6 19 11 L16 14 M8 16 L16 8"),
    GEAR("M3 6 L8 6 M13 6 L21 6 M3 12 L13 12 M18 12 L21 12 M3 18 L6 18 M11 18 L21 18"),
    EYE("M2 12 Q12 -2 22 12 Q12 26 2 12 Z"),
    SPIKE("M2 19 L6 7 L10 15 L14 4 L17 14 L22 9 L21 19 Z"),
    STAR("M10 3 Q10 12 2 12 Q10 12 10 21 Q10 12 18 12 Q10 12 10 3 Z M19 2 L19 8 M16 5 L22 5"),
    POWER("M12 2 L12 12 M7 5 C-3 13 9 27 18 18 Q24 11 17 5"),
    LEFT("M15 5 L8 12 L15 19"),RIGHT("M9 5 L16 12 L9 19"),CHECK("M4 13 L9 18 L20 6"),
    UP("M12 17 L12 3 M6 9 L12 3 L18 9 M4 15 L4 21 L20 21 L20 15"),
    DOWN("M12 3 L12 16 M6 10 L12 16 L18 10 M4 16 L4 21 L20 21 L20 16"),
    RESET("M4 5 L4 11 L10 11 M4 11 C6 -1 22 2 20 14 Q17 25 6 18"),
    RANGE("M3 12 L21 12 M8 7 L3 12 L8 17 M16 7 L21 12 L16 17"),
    PLUS("M5 12 L19 12 M12 5 L12 19"), MINUS("M5 12 L19 12"),
    GRID("M4 4 L20 4 L20 20 L4 20 Z M12 4 L12 20 M4 12 L20 12"),
    PEOPLE("M2 20 Q3 10 15 15 L17 20 M17 14 Q22 15 22 20 M16 4 Q23 8 16 11"),
    BLOCK("M3 7 L12 2 L21 7 L21 17 L12 22 L3 17 Z M3 7 L12 12 L21 7 M12 12 L12 22");
    final Path2D.Float shape=new Path2D.Float();
    Icons(String source){
        String[] parts=source.replaceAll("([MLQC])", "$1 ").split(" ");
        for(int i=0;i<parts.length;){
            String op=parts[i++];
            if(op.equals("Z")){shape.closePath();continue;}
            int a=Integer.parseInt(parts[i++]),b=Integer.parseInt(parts[i++]);
            switch(op){
                case "M"->shape.moveTo(a,b);
                case "L"->shape.lineTo(a,b);
                case "Q"->shape.quadTo(a,b,Integer.parseInt(parts[i++]),Integer.parseInt(parts[i++]));
                case "C"->shape.curveTo(a,b,Integer.parseInt(parts[i++]),Integer.parseInt(parts[i++]),Integer.parseInt(parts[i++]),Integer.parseInt(parts[i++]));
            }
        }
    }
    void paint(Graphics2D g,double x,double y,double size,int color){
        var old=g.getTransform();
        g.translate(x-size/2,y-size/2);g.scale(size/24,size/24);
        g.setColor(new Color(color));g.setStroke(new BasicStroke(1.95f,1,1));
        g.draw(shape);
        switch(this){
            case FACE->g.drawOval(2,2,20,20);
            case EYE->g.drawOval(9,9,6,6);
            case PEOPLE->g.drawOval(6,3,7,7);
            case MOVE->g.fillOval(15,0,5,5);
            case NET->g.fillOval(10,18,4,4);
            case GEAR->{g.drawOval(8,4,4,4);g.drawOval(13,10,4,4);g.drawOval(6,16,4,4);}
            default->{}
        }
        g.setTransform(old);
    }
}

