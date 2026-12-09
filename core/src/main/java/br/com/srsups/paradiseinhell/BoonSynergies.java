package br.com.srsups.paradiseinhell;

import java.util.List;

/** Read-only explanations of automatic combinations; acquiring the second component needs no extra roll. */
public final class BoonSynergies {
    public record Entry(String id,String title,String requirements,String description,boolean active) {}
    private BoonSynergies() {}
    public static boolean stygianTide(PlayerState player){return player.possuiAura()&&player.boons().rank(Upgrade.ECO_DO_ESTIGE)>0;}
    public static boolean ashStorm(PlayerState player){return player.burnRank()>0&&player.shockRank()>0;}
    public static List<Entry> entries(RunSession run){return entries(run.player());}
    public static List<String> completes(PlayerState player,Upgrade choice){
        var completed=new java.util.ArrayList<String>(2);
        if(!stygianTide(player)&&(choice==Upgrade.POSEIDON&&player.boons().rank(Upgrade.ECO_DO_ESTIGE)>0
            ||choice==Upgrade.ECO_DO_ESTIGE&&player.possuiAura()))completed.add("Maré do Estige");
        if(!ashStorm(player)&&(choice==Upgrade.CHOQUE&&player.burnRank()>0
            ||choice==Upgrade.QUEIMADURA&&player.shockRank()>0))completed.add("Tempestade de Cinzas");
        return List.copyOf(completed);
    }
    public static List<Entry> entries(PlayerState player) {
        return List.of(
            new Entry("stygian-tide","Maré do Estige","Correnteza de Poseidon + Eco do Estige",
                "Dash com Eco disponível produz pulso imediato junto ao personagem: 35% do DPS por nível do Eco, raio 56. Mantém o eco atrasado; compartilha sua recarga de 3s.",stygianTide(player)),
            new Entry("ash-storm","Tempestade de Cinzas","Faísca de Zeus + Brasa de Héstia",
                "Arma em alvo já queimando consome sua queimadura e explode: 45% do DPS em raio 32, recarga de 2s. A Brasa pode reacender o alvo se a recarga dela permitir.",ashStorm(player)));
    }
}
