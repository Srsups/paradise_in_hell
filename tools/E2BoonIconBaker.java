import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Technical alpha crop, nearest-neighbor resize and atlas packing only; no generated visual content. */
public final class E2BoonIconBaker {
    private static final String[] NAMES={"aparo","rastro_de_brasa","foco_de_apolo"};
    public static void main(String[] args)throws Exception {
        Path root=(args.length==0?Path.of(""):Path.of(args[0])).toAbsolutePath().normalize();
        Path sources=root.resolve("tools/art-sources/e2-boons");
        Path output=root.resolve("core/assets/visual");
        BufferedImage atlas=new BufferedImage(256,64,BufferedImage.TYPE_INT_ARGB);
        Graphics2D painter=atlas.createGraphics();
        painter.setComposite(AlphaComposite.Src);
        painter.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        StringBuilder metadata=new StringBuilder("e2-boons.png\nsize: 256, 64\nformat: RGBA8888\nfilter: Nearest, Nearest\nrepeat: none\n");
        for(int index=0;index<NAMES.length;index++) {
            BufferedImage source=ImageIO.read(sources.resolve(NAMES[index]+"-original.png").toFile());
            if(source==null||!source.getColorModel().hasAlpha())throw new IllegalStateException("Missing RGBA source: "+NAMES[index]);
            int left=source.getWidth(),right=-1,top=source.getHeight(),bottom=-1,transparent=0;
            for(int y=0;y<source.getHeight();y++)for(int x=0;x<source.getWidth();x++) {
                int alpha=source.getRGB(x,y)>>>24;
                if(alpha==0)transparent++;
                if(alpha>0){left=Math.min(left,x);right=Math.max(right,x);top=Math.min(top,y);bottom=Math.max(bottom,y);}
            }
            if(right<left||transparent==0)throw new IllegalStateException("Source must have transparent outer margin: "+NAMES[index]);
            int at=index*64+1;
            painter.drawImage(source,at,1,at+62,63,left,top,right+1,bottom+1,null);
            metadata.append("boon-").append(NAMES[index]).append("\n  rotate: false\n  xy: ").append(at).append(", 1\n  size: 62, 62\n  orig: 62, 62\n  offset: 0, 0\n  index: -1\n");
            System.out.println(NAMES[index]+": "+source.getWidth()+"x"+source.getHeight()+", alpha bounds "+left+","+top+".."+right+","+bottom+", transparent pixels="+transparent);
        }
        painter.dispose();Files.createDirectories(output);
        ImageIO.write(atlas,"png",output.resolve("e2-boons.png").toFile());
        Files.writeString(output.resolve("e2-boons.atlas"),metadata.toString(),StandardCharsets.UTF_8);
        System.out.println("E2_BOON_ICONS_OK: three original icons packed at 62x62 with transparent gutters");
    }
}
