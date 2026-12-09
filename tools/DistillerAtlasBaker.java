import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;

/** Technical crop/registration/nearest-neighbor packing of generated sprites; never paints or recolors. */
class DistillerAtlasBaker {
    static final Path SOURCE=Path.of("tools/art-sources/e3-distiller"),OUT=Path.of("core/assets/visual");
    static final String[] DIRECTIONS={"down","up","left","up-left","down-left"};
    static final int TILE=64,PADDING=2,WIDTH=1024,HEIGHT=528;
    static final double ROOT_X=32,ROOT_Y=53;
    static final LinkedHashMap<String,BufferedImage> TILES=new LinkedHashMap<>();
    static final StringBuilder REGISTRATION=new StringBuilder("source,clip,direction,frame,column,row,source_x,source_y,source_width,source_height,scale,source_root_x,source_root_y,target_root_x,target_root_y,offset_x,offset_y,alpha_left,alpha_top,alpha_width,alpha_height,opaque_pixels\n");
    static final List<String> SOURCES=new ArrayList<>();
    record Pivot(double x,double y){}
    record Extract(Rectangle cell,Rectangle alpha,Pivot pivot){}
    static String decimal(double value){return String.format(Locale.ROOT,"%.8f",value);}
    static String hash(Path file)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)));}
    static int[] cuts(BufferedImage source,int count,boolean vertical){
        int length=vertical?source.getHeight():source.getWidth(),cross=vertical?source.getWidth():source.getHeight();
        int[] density=new int[length],result=new int[count+1];result[count]=length;
        for(int p=0;p<length;p++)for(int q=0;q<cross;q++)if((source.getRGB(vertical?q:p,vertical?p:q)>>>24)>=96)density[p]++;
        double nominal=length/(double)count;
        for(int index=1;index<count;index++){
            double expected=index*nominal;int best=(int)Math.round(expected),score=Integer.MAX_VALUE;
            for(int p=Math.max(result[index-1]+1,(int)(expected-nominal*.23));p<Math.min(length,(int)(expected+nominal*.23));p++){
                int candidate=density[p]*1000+(int)Math.round(Math.abs(p-expected));
                if(candidate<score){score=candidate;best=p;}
            }
            if(density[best]>0)throw new IllegalStateException("No transparent gutter at "+(vertical?"row ":"column ")+index+" count="+density[best]);
            result[index]=best;
        }
        return result;
    }
    static Rectangle alpha(BufferedImage source,Rectangle cell){
        int left=cell.width,top=cell.height,right=0,bottom=0;
        for(int y=0;y<cell.height;y++)for(int x=0;x<cell.width;x++)if((source.getRGB(cell.x+x,cell.y+y)>>>24)>=96){
            left=Math.min(left,x);top=Math.min(top,y);right=Math.max(right,x+1);bottom=Math.max(bottom,y+1);
        }
        if(right<=left||bottom<=top)throw new IllegalStateException("Empty source cell "+cell);
        return new Rectangle(left,top,right-left,bottom-top);
    }
    static Pivot root(BufferedImage source,Rectangle cell,Rectangle bounds){
        // The dense central torso identifies the body root independently of urn and throwing hands.
        double sum=0,count=0;
        int top=bounds.y+(int)(bounds.height*.30),bottom=bounds.y+(int)(bounds.height*.85);
        for(int y=top;y<bottom;y++)for(int x=(int)(cell.width*.36);x<cell.width*.64;x++)
            if((source.getRGB(cell.x+x,cell.y+y)>>>24)>=96){sum+=x+.5;count++;}
        if(count<20)throw new IllegalStateException("Missing central torso in "+cell);
        return new Pivot(sum/count,bounds.y+bounds.height);
    }
    static double limitedScale(List<Extract> frames,double desired){
        double scale=desired;
        for(Extract frame:frames){Rectangle a=frame.alpha;Pivot p=frame.pivot;
            if(p.x>a.x)scale=Math.min(scale,(ROOT_X-PADDING)/(p.x-a.x));
            if(a.x+a.width>p.x)scale=Math.min(scale,(TILE-PADDING-ROOT_X)/(a.x+a.width-p.x));
            if(p.y>a.y)scale=Math.min(scale,(ROOT_Y-PADDING)/(p.y-a.y));
            if(a.y+a.height>p.y)scale=Math.min(scale,(TILE-PADDING-ROOT_Y)/(a.y+a.height-p.y));
        }
        return scale;
    }
    static void extract(String file,BufferedImage source,String clip,int row,int frame,int column,Extract input,double scale){
        Rectangle cell=input.cell;Pivot pivot=input.pivot;
        int dx=(int)Math.round(ROOT_X-pivot.x*scale),dy=(int)Math.round(ROOT_Y-pivot.y*scale);
        BufferedImage tile=new BufferedImage(TILE,TILE,BufferedImage.TYPE_INT_ARGB);Graphics2D g=tile.createGraphics();
        g.setComposite(AlphaComposite.Src);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(source,dx,dy,dx+(int)Math.round(cell.width*scale),dy+(int)Math.round(cell.height*scale),cell.x,cell.y,cell.x+cell.width,cell.y+cell.height,null);g.dispose();
        Rectangle a=alpha(tile,new Rectangle(0,0,TILE,TILE));int opaque=0;
        for(int y=0;y<TILE;y++)for(int x=0;x<TILE;x++)if((tile.getRGB(x,y)>>>24)>=96)opaque++;
        if(a.x<1||a.y<1||a.x+a.width>TILE-1||a.y+a.height>TILE-1||opaque<50)throw new IllegalStateException("Clipped frame "+clip+" "+DIRECTIONS[row]+" "+frame+": "+a);
        TILES.put("distiller-"+clip+"-"+DIRECTIONS[row]+"-"+frame,tile);
        REGISTRATION.append(file+","+clip+","+DIRECTIONS[row]+","+frame+","+column+","+row+","+cell.x+","+cell.y+","+cell.width+","+cell.height+","+decimal(scale)+","+
            decimal(pivot.x)+","+decimal(pivot.y)+","+decimal(ROOT_X)+","+decimal(ROOT_Y)+","+dx+","+dy+","+a.x+","+a.y+","+a.width+","+a.height+","+opaque+"\n");
    }
    static void sheet(String name,int columns,int livingColumns,String[] actions,int[] starts,int[] counts)throws Exception{
        Path file=SOURCE.resolve(name);BufferedImage source=ImageIO.read(file.toFile());
        if(source==null||!source.getColorModel().hasAlpha()||(source.getRGB(0,0)>>>24)>16)throw new IllegalStateException("Source must retain transparent RGBA: "+name);
        int[] xs=cuts(source,columns,false),ys=cuts(source,5,true);
        Extract[][] inputs=new Extract[5][columns];List<Extract> all=new ArrayList<>();List<Integer> heights=new ArrayList<>();
        for(int row=0;row<5;row++){
            Rectangle firstCell=new Rectangle(xs[0],ys[row],xs[1]-xs[0],ys[row+1]-ys[row]);Pivot standing=root(source,firstCell,alpha(source,firstCell));
            for(int column=0;column<columns;column++){
                Rectangle cell=new Rectangle(xs[column],ys[row],xs[column+1]-xs[column],ys[row+1]-ys[row]);Rectangle a=alpha(source,cell);
                Pivot pivot=column<livingColumns?root(source,cell,a):new Pivot(standing.x/firstCell.width*cell.width,standing.y/firstCell.height*cell.height);
                inputs[row][column]=new Extract(cell,a,pivot);all.add(inputs[row][column]);if(column<livingColumns)heights.add(a.height);
            }
        }
        int[] sorted=heights.stream().mapToInt(Integer::intValue).sorted().toArray();double scale=limitedScale(all,48d/sorted[sorted.length/2]);
        for(int action=0;action<actions.length;action++)for(int row=0;row<5;row++)for(int frame=0;frame<counts[action];frame++){
            int column=starts[action]+frame;extract(name,source,actions[action],row,frame,column,inputs[row][column],scale);
        }
        SOURCES.add("{\"file\":\""+name+"\",\"sha256\":\""+hash(file)+"\",\"dimensions\":["+source.getWidth()+","+source.getHeight()+"],\"grid\":["+columns+",5],\"scale\":"+decimal(scale)+",\"xCuts\":"+Arrays.toString(xs)+",\"yCuts\":"+Arrays.toString(ys)+"}");
        System.out.println("DISTILLER_SOURCE_OK: "+name+" "+source.getWidth()+"x"+source.getHeight()+" grid="+columns+"x5 scale="+decimal(scale));
    }

    static void effects(String name,String effect,int columns,int rows,int count,int targetSide,boolean fixedRing)throws Exception{
        Path file=SOURCE.resolve(name);BufferedImage source=ImageIO.read(file.toFile());
        if(source==null||!source.getColorModel().hasAlpha()||(source.getRGB(0,0)>>>24)>16)throw new IllegalStateException("FX must retain transparent RGBA: "+name);
        int[] xs=cuts(source,columns,false),ys=cuts(source,rows,true);List<Rectangle> cells=new ArrayList<>(),bounds=new ArrayList<>();
        double maxSide=0;
        for(int index=0;index<count;index++){
            int row=index/columns,col=index%columns;Rectangle cell=new Rectangle(xs[col],ys[row],xs[col+1]-xs[col],ys[row+1]-ys[row]);
            Rectangle a=alpha(source,cell);cells.add(cell);bounds.add(a);maxSide=Math.max(maxSide,Math.max(a.width,a.height));
        }
        Rectangle reference=bounds.get(0);double ringSide=Math.max(reference.width,reference.height),scale=targetSide/(fixedRing?ringSide:maxSide);
        for(int index=0;index<count;index++){
            Rectangle cell=cells.get(index),a=bounds.get(index);
            double centerX=fixedRing?reference.getCenterX():a.getCenterX(),centerY=fixedRing?reference.getCenterY():a.getCenterY();
            int dx=(int)Math.round(32-centerX*scale),dy=(int)Math.round(32-centerY*scale);
            BufferedImage tile=new BufferedImage(TILE,TILE,BufferedImage.TYPE_INT_ARGB);Graphics2D g=tile.createGraphics();
            g.setComposite(AlphaComposite.Src);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(source,dx,dy,dx+(int)Math.round(cell.width*scale),dy+(int)Math.round(cell.height*scale),cell.x,cell.y,cell.x+cell.width,cell.y+cell.height,null);g.dispose();
            if(fixedRing&&(tile.getRGB(32,32)>>>24)>8)throw new IllegalStateException("Warning center is not transparent: "+index);
            Rectangle packedAlpha=alpha(tile,new Rectangle(0,0,TILE,TILE));
            TILES.put("distiller-"+effect+"-"+index,tile);
            REGISTRATION.append(name+","+effect+",none,"+index+","+index%columns+","+index/columns+","+cell.x+","+cell.y+","+cell.width+","+cell.height+","+decimal(scale)+","+decimal(centerX)+","+decimal(centerY)+",32,32,"+dx+","+dy+","+packedAlpha.x+","+packedAlpha.y+","+packedAlpha.width+","+packedAlpha.height+",0\n");
        }
        SOURCES.add("{\"file\":\""+name+"\",\"sha256\":\""+hash(file)+"\",\"dimensions\":["+source.getWidth()+","+source.getHeight()+"],\"grid\":["+columns+","+rows+"],\"scale\":"+decimal(scale)+",\"fixedRingReference\":"+fixedRing+"}");
        System.out.println("DISTILLER_FX_OK: "+effect+" count="+count+" scale="+decimal(scale)+" targetDiameter="+targetSide+" fixedRegistration="+fixedRing);
    }
    public static void main(String[] args)throws Exception{
        Files.createDirectories(OUT);
        sheet("walk-idle-original.png",8,8,new String[]{"walk","idle"},new int[]{0,4},new int[]{4,4});
        sheet("throw-original.png",6,6,new String[]{"throw"},new int[]{0},new int[]{6});
        sheet("reactions-original.png",7,3,new String[]{"hurt","death"},new int[]{0,3},new int[]{3,4});
        effects("warning-alpha-v2.png","warning",3,2,6,60,true);
        effects("pool-original.png","pool",2,2,4,60,false);
        effects("amphora-original.png","amphora",2,2,4,48,false);
        if(TILES.size()!=119)throw new IllegalStateException("Expected105body+14effectframes");
        BufferedImage page=new BufferedImage(WIDTH,HEIGHT,BufferedImage.TYPE_INT_ARGB);Graphics2D g=page.createGraphics();g.setComposite(AlphaComposite.Src);
        StringBuilder atlas=new StringBuilder("e3-distiller.png\nsize: 1024, 528\nformat: RGBA8888\nfilter: Nearest, Nearest\nrepeat: none\n");
        int index=0;for(var entry:TILES.entrySet()){
            int x=1+index%15*66,y=1+index/15*66;g.drawImage(entry.getValue(),x,y,null);
            atlas.append(entry.getKey()+"\n  rotate: false\n  xy: "+x+", "+y+"\n  size: 64, 64\n  orig: 64, 64\n  offset: 0, 0\n  index: -1\n");index++;
        }
        g.dispose();ImageIO.write(page,"png",OUT.resolve("e3-distiller.png").toFile());Files.writeString(OUT.resolve("e3-distiller.atlas"),atlas,StandardCharsets.UTF_8);
        Files.writeString(SOURCE.resolve("registration.csv"),REGISTRATION,StandardCharsets.UTF_8);
        String manifest="""
            {
              "date": "2026-12-06",
              "tool": "built-in image_gen",
              "mode": "integrated tool, no CLI/API script",
              "canonicalDirections": ["down","up","left","up-left","down-left"],
              "clips": {"walk":4,"idle":4,"throw":6,"hurt":3,"death":4},
              "effects": {"warning":6,"pool":4,"amphora":4},
              "sources": [%s],
              "prompts": ["walk-idle-prompt.txt","throw-prompt.txt","reactions-prompt.txt","warning-prompt.txt","warning-alpha-edit-prompt.txt","pool-prompt.txt","amphora-prompt.txt"],
              "unusedVariants": {"files":["effects-unused-v1.png","warning-opaque-v1.png"],"prompts":["effects-prompt.txt","warning-prompt.txt"],"reason":"Combined FX layout had unwanted backdrop pixels; first isolated warning had excessive diffuse alpha glow. Built-in background-extraction edit produced warning-alpha-v2.png; no manual alpha removal."},
              "registration": "registration.csv",
              "bodyRegistration": "Central opaque torso fixes X; standing feet fix Y. Per-sheet constant scale normalizes living body height. Fallen poses preserve first hurt-pose root.",
              "fieldRegistration": "Warning uses the same center and scale from its first ring in all six frames: 60px diameter, center32,32. Pool bounds centered with one constant scale; amphora frames centered at constant scale48px maximum.",
              "targetBodyRoot": [32,53],
              "fieldOuterRadiusPixels":30,
              "operations": ["transparent-gutter crop","root registration","nearest-neighbor reduction","atlas packing"],
              "preserveGeneratedAlpha":true,"paintOrRecolor":false,"manualBackgroundRemoval":false,
              "packed": {"atlas":"../../../core/assets/visual/e3-distiller.atlas","page":"../../../core/assets/visual/e3-distiller.png","regions":119,"authoredBodyFrames":105,"logicalBodyPosesWithMirrors":168,"frameDimensions":[64,64],"dimensions":[1024,528],"rgbaBytes":2162688,"sha256":"%s"},
              "tooling":"../../DistillerAtlasBaker.java"
            }
            """.formatted(String.join(",",SOURCES),hash(OUT.resolve("e3-distiller.png")));
        Files.writeString(SOURCE.resolve("manifest.json"),manifest,StandardCharsets.UTF_8);
        System.out.println("DISTILLER_ATLAS_OK:105bodyframes+14effects,168logicalbodyposes,one1024x528page;generatedalpha preserved,registeredroots");
    }
}
