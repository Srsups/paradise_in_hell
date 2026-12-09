package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.util.HashSet;
import java.util.Set;
import java.util.Objects;

/** Account-wide combat presentation. These preferences never change character progress or video mode. */
public record HudSettings(int percent,boolean hitStop,Shake shake,DamageNumbers damageNumbers) {
    public enum Shake {
        OFF("Desligado",0),REDUCED("Reduzido",.45f),NORMAL("Normal",1);
        private final String label;
        private final float amount;
        Shake(String label,float amount){this.label=label;this.amount=amount;}
        public String label(){return label;}
        public float amount(){return amount;}
    }
    public enum DamageNumbers {
        NORMAL("Normais"),REDUCED("Reduzidos"),HIDDEN("Ocultos");
        private final String label;
        DamageNumbers(String label){this.label=label;}
        public String label(){return label;}
    }
    public static final int MIN_PERCENT=80,MAX_PERCENT=125;
    public static final HudSettings DEFAULT=new HudSettings(100,true,Shake.REDUCED,DamageNumbers.NORMAL);
    public HudSettings(int percent){this(percent,true,Shake.REDUCED,DamageNumbers.NORMAL);}
    public static final class UnsupportedVersion extends IllegalArgumentException {
        public UnsupportedVersion(){super("Versão de HUD e efeitos não suportada.");}
    }
    public HudSettings {
        if(percent<MIN_PERCENT||percent>MAX_PERCENT)
            throw new IllegalArgumentException("Escolha um tamanho de HUD entre "+MIN_PERCENT+"% e "+MAX_PERCENT+"%.");
        Objects.requireNonNull(shake,"Shake preference");
        Objects.requireNonNull(damageNumbers,"Damage number preference");
    }
    public float scale(){return percent/100f;}
    public HudSettings withPercent(int value){return new HudSettings(value,hitStop,shake,damageNumbers);}
    public HudSettings withHitStop(boolean value){return new HudSettings(percent,value,shake,damageNumbers);}
    public HudSettings withShake(Shake value){return new HudSettings(percent,hitStop,value,damageNumbers);}
    public HudSettings withDamageNumbers(DamageNumbers value){return new HudSettings(percent,hitStop,shake,value);}
    public String toJson() {
        JsonValue root=new JsonValue(JsonValue.ValueType.object);
        root.addChild("version",new JsonValue(2L));
        root.addChild("percent",new JsonValue((long)percent));
        root.addChild("hitStop",new JsonValue(hitStop));
        root.addChild("shake",new JsonValue(shake.name()));
        root.addChild("damageNumbers",new JsonValue(damageNumbers.name()));
        return root.prettyPrint(JsonWriter.OutputType.json,100);
    }
    public static HudSettings fromJson(String json) {
        JsonValue root=new JsonReader().parse(json);
        if(root==null||!root.isObject())throw new IllegalArgumentException("Objeto de HUD e efeitos inválido.");
        JsonValue version=root.require("version");
        if(!version.isLong())throw new IllegalArgumentException("Versão de tamanho do HUD inválida.");
        // Inspect the version first: future files can use an entirely different schema.
        long schema=version.asLong();
        if(schema!=1&&schema!=2)throw new UnsupportedVersion();
        Set<String> expected=schema==1?Set.of("version","percent"):
            Set.of("version","percent","hitStop","shake","damageNumbers");
        Set<String> found=new HashSet<>();
        for(JsonValue child:root) {
            if(!expected.contains(child.name)||!found.add(child.name))
                throw new IllegalArgumentException("Campo de HUD e efeitos desconhecido ou duplicado.");
        }
        if(!found.equals(expected))throw new IllegalArgumentException("Campo de HUD e efeitos ausente.");
        JsonValue percent=root.require("percent");
        if(!percent.isLong()||percent.asLong()<MIN_PERCENT||percent.asLong()>MAX_PERCENT)
            throw new IllegalArgumentException("Tamanho do HUD inválido.");
        if(schema==1)return new HudSettings(percent.asInt());
        JsonValue hitStop=root.require("hitStop"),shake=root.require("shake"),numbers=root.require("damageNumbers");
        if(!hitStop.isBoolean()||!shake.isString()||!numbers.isString())
            throw new IllegalArgumentException("Preferência de efeito inválida.");
        return new HudSettings(percent.asInt(),hitStop.asBoolean(),Shake.valueOf(shake.asString()),DamageNumbers.valueOf(numbers.asString()));
    }
}
