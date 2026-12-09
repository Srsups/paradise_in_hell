package br.com.srsups.paradiseinhell;

public enum Upgrade {
    FORCA("Força de Hércules", "+20% do dano base da profissão.", 6, BoonRarity.COMMON),
    CADENCIA("Celeridade de Ártemis", "+12% da velocidade de ataque base.", 6, BoonRarity.COMMON),
    VIDA("Saúde do Minotauro", "+20% da vida base, máxima e atual.", 4, BoonRarity.COMMON),
    VELOCIDADE("Sandálias de Hermes", "+10% da velocidade base da profissão.", 4, BoonRarity.COMMON),
    RESISTENCIA("Resistência de Ares", "Reduz o dano recebido em 10%.", 5, BoonRarity.RARE),
    INTELIGENCIA("Sabedoria de Atena", "+150% de XP coletada (2,5x).\nUma vez por tentativa; XP futura.", 1, BoonRarity.EPIC),
    MAGNETISMO("Colheita de Deméter", "+32 de raio e +40 de atração dos cristais de XP.", 3, BoonRarity.RARE),
    CURA("Cura de Apolo", "Recupera 40 de vida.", Integer.MAX_VALUE, BoonRarity.COMMON),
    VAMPIRISMO("Favor de Hades", "+1 de vida a cada abate.", 3, BoonRarity.RARE),
    EGIDE("Égide", "Escudo periódico: 2s ativo, 10s recarga.", 1, BoonRarity.EPIC),
    POSEIDON("Correnteza de Poseidon", "Aura de dano; repetições a fortalecem.", 4, BoonRarity.EPIC),
    CHOQUE("Faísca de Zeus", "Raio em cadeia; recarga própria de 0,8s.", 3, BoonRarity.RARE),
    QUEIMADURA("Brasa de Héstia", "Ataques queimam por 3s; recarga própria de 0,8s.", 3, BoonRarity.RARE),
    IMPACTO("Martelo de Hefesto", "Ataques empurram; a aura reforça o impacto.", 3, BoonRarity.RARE),
    RESSURREICAO("Favor de Asclépio", "Uma segunda chance com 50% da vida.", 1, BoonRarity.MYTHOLOGICAL),
    AMPARO("Amparo de Héstia", "Após sofrer dano, recebe 30% menos por 2s. Recarga: 8s.", 1, BoonRarity.RARE),
    FUROR("Furor de Ares", "+25% do dano base por nível enquanto estiver com até 35% da vida.", 2, BoonRarity.RARE),
    FOLEGO("Fôlego de Íris", "Abates recuperam 6 de estamina por nível. Recarga: 2s.", 2, BoonRarity.RARE),
    RASTRO("Rastro de Deméter", "Dash atrai XP: +96 de raio e +120 de atração por 1,5s. Recarga: 3s.", 1, BoonRarity.RARE),
    EMBOSCADA("Emboscada de Ártemis", "Após dash, o próximo ataque ganha 45% do DPS por nível em um alvo. Janela/recarga: 2s.", 2, BoonRarity.RARE),
    CONVERGENCIA("Convergência de Hefesto", "Arma em alvo já queimando/amaldiçoado explode: 30% do DPS por nível. Raio 28; recarga 1,5s.", 2, BoonRarity.EPIC),
    ECO_DO_ESTIGE("Eco do Estige", "Dash deixa um eco: após 0,35s, causa 60% do DPS por nível em raio 44. Recarga: 3s.", 2, BoonRarity.EPIC),
    APARO("Aparo de Atena", "Defesa apara por 0,18s. Custo: 15; recarga: 1,8s. Sucesso devolve 8 de estamina.", 1, BoonRarity.EPIC),
    RASTRO_DE_BRASA("Rastro de Héstia", "Dash deixa fogo por 2s: 35% do DPS por segundo em raio 26. Recarga: 3s.", 1, BoonRarity.RARE),
    FOCO_DE_APOLO("Foco de Apolo", "Parado por 0,75s, o próximo impacto da arma explode: 45% do DPS em raio 28. Mover desfaz a carga. Recarga: 3s.", 1, BoonRarity.RARE);

    public static final float ATHENA_XP_BONUS = 1.5f;

    public final String title;
    public final String description;
    public final int maxRank;
    public final BoonRarity rarity;
    Upgrade(String title, String description, int maxRank, BoonRarity rarity) {
        this.title = title;
        this.description = description;
        this.maxRank = maxRank; this.rarity = rarity;
    }
    public String description(PlayerState player) {
        if(this==APARO)return description+"\n"+(player.getWeapon()==WeaponType.WAND?"Forma um escudo mágico.":"Apara com "+player.getWeapon().label.toLowerCase(java.util.Locale.ROOT)+".");
        return this == CADENCIA ? description + "\n" + CombatNumbers.formatRate(player.attacksPerSecond())
            + " para " + CombatNumbers.formatRate(player.attacksPerSecondAfterCadence()) + " ataques/s." : description;
    }
    public String originLabel(){return this==ECO_DO_ESTIGE?"Exclusiva do Submundo":"Dádiva geral";}
    public boolean availableIn(RunSession session){
        if(this==APARO&&!parryEligible(session.player().getWeapon()))return false;
        if(this==ECO_DO_ESTIGE&&(session.isDemo()||!RegionDefinition.PROTOTYPE_ID.equals(session.region().id())))return false;
        return this!=CONVERGENCIA||session.player().burnRank()>0||session.player().getWeapon()==WeaponType.CURSE;
    }
    public static boolean parryEligible(WeaponType weapon){return weapon!=null&&(weapon.isMelee()||weapon==WeaponType.WAND);}
    public void apply(PlayerState player) {
        switch (this) {
            case FORCA -> player.aumentarDano(0.20f);
            case CADENCIA -> player.aumentarCadencia();
            case VIDA -> player.aumentarVidaMaxima(0.20f);
            case VELOCIDADE -> player.aumentarVelocidadeMovimento(0.1f);
            case RESISTENCIA -> player.aumentarResistencia(0.1f);
            case INTELIGENCIA -> player.aumentarInteligencia(ATHENA_XP_BONUS);
            case MAGNETISMO -> player.aumentarAtracaoXp();
            case CURA -> player.curar(40);
            case VAMPIRISMO -> player.ativarCuraPorAbate(player.getCuraPorAbate() + 1);
            case EGIDE -> player.ativarHabilidadeEgide();
            case POSEIDON -> player.ativarAuraDePoseidon();
            case CHOQUE -> player.addShock();
            case QUEIMADURA -> player.addBurn();
            case IMPACTO -> player.addImpact();
            case RESSURREICAO -> player.ganharRessurreicao();
            case APARO -> {
                if(!parryEligible(player.getWeapon()))throw new IllegalArgumentException("Esta arma não permite aparar.");
                player.boons().learn(this);
            }
            case AMPARO,FUROR,FOLEGO,RASTRO,EMBOSCADA,CONVERGENCIA,ECO_DO_ESTIGE,RASTRO_DE_BRASA,FOCO_DE_APOLO -> player.boons().learn(this);
        }
    }
}
