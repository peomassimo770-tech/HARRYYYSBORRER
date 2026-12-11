package it.bacchetta.spell;

import net.minecraft.util.Formatting;

public enum Spell {
    EXPELLIARMUS("Expelliarmus", "Disarma e respinge il bersaglio", Kind.PROJECTILE, 12, 0xFF2B2B, 0xFFC0C0, Style.DEFAULT, Formatting.RED),
    STUPEFY("Stupeficium", "Stordisce, acceca e rallenta", Kind.PROJECTILE, 16, 0xFF3355, 0xFFAA33, Style.DEFAULT, Formatting.RED),
    WINGARDIUM_LEVIOSA("Wingardium Leviosa", "Fa levitare il bersaglio", Kind.PROJECTILE, 20, 0xFFFFFF, 0xAEE6FF, Style.LIGHT, Formatting.WHITE),
    LEVICORPUS("Levicorpus", "Solleva di colpo il bersaglio in aria", Kind.PROJECTILE, 30, 0x66CCFF, 0xFFFFFF, Style.LIGHT, Formatting.AQUA),
    PETRIFICUS_TOTALUS("Petrificus Totalus", "Pietrifica: il bersaglio non si muove", Kind.PROJECTILE, 40, 0x9AA5B5, 0xE8EEF7, Style.ICE, Formatting.GRAY),
    IMPEDIMENTA("Impedimenta", "Rallenta molto il bersaglio", Kind.PROJECTILE, 20, 0x3FA7FF, 0x1B4FFF, Style.WATER, Formatting.BLUE),
    INCARCEROUS("Incarceramus", "Lega il bersaglio con delle corde", Kind.PROJECTILE, 40, 0xC9A66B, 0x7A5A2B, Style.DEFAULT, Formatting.GOLD),
    FLIPENDO("Flipendo", "Ribalta e sbalza via", Kind.PROJECTILE, 14, 0x55AAFF, 0xFFFFFF, Style.LIGHT, Formatting.AQUA),
    DEPULSO("Depulso", "Respinge con grande forza", Kind.PROJECTILE, 18, 0xFFE08A, 0xFFFFFF, Style.LIGHT, Formatting.YELLOW),
    RICTUSEMPRA("Rictusempra", "Il solletico: confonde e fa ridere", Kind.PROJECTILE, 20, 0xFFF04A, 0xFF9AF0, Style.DEFAULT, Formatting.YELLOW),
    SILENCIO("Silencio", "Rende muta una creatura", Kind.PROJECTILE, 24, 0xB0B0C8, 0x606078, Style.SOUL, Formatting.GRAY),
    OBLIVIATE("Obliviate", "Cancella la memoria: dimentica chi attaccava", Kind.PROJECTILE, 40, 0xC48AFF, 0xFFFFFF, Style.DEFAULT, Formatting.LIGHT_PURPLE),
    INCENDIO("Incendio", "Appicca il fuoco", Kind.PROJECTILE, 16, 0xFF8A1E, 0xFFE14A, Style.FIRE, Formatting.GOLD),
    AGUAMENTI("Aguamenti", "Crea acqua e spegne il fuoco", Kind.PROJECTILE, 16, 0x2D8CFF, 0xA8E4FF, Style.WATER, Formatting.BLUE),
    GLACIUS("Glacius", "Congela creature, acqua e lava", Kind.PROJECTILE, 24, 0xB8F0FF, 0xFFFFFF, Style.ICE, Formatting.AQUA),
    CONFRINGO("Confringo", "Esplosione infuocata", Kind.PROJECTILE, 40, 0xFF5A1E, 0xFFD34A, Style.FIRE, Formatting.GOLD),
    BOMBARDA("Bombarda", "Esplosione che frantuma", Kind.PROJECTILE, 40, 0xFFE9A8, 0xFF9A33, Style.DEFAULT, Formatting.YELLOW),
    BOMBARDA_MAXIMA("Bombarda Maxima", "Esplosione devastante", Kind.PROJECTILE, 100, 0xFFFFFF, 0xFF6A00, Style.FIRE, Formatting.GOLD),
    REDUCTO("Reducto", "Riduce in polvere i blocchi", Kind.PROJECTILE, 30, 0xFF7ADF, 0xFFFFFF, Style.DEFAULT, Formatting.LIGHT_PURPLE),
    DIFFINDO("Diffindo", "Taglia come una lama invisibile", Kind.PROJECTILE, 16, 0xFFFFFF, 0xFF5555, Style.BLOOD, Formatting.WHITE),
    ALOHOMORA("Alohomora", "Apre porte, botole e cancelli", Kind.PROJECTILE, 10, 0xFFD84A, 0xFFFFFF, Style.LIGHT, Formatting.YELLOW),
    COLLOPORTUS("Colloportus", "Chiude porte, botole e cancelli", Kind.PROJECTILE, 10, 0x6A6AFF, 0xCCCCFF, Style.LIGHT, Formatting.BLUE),
    SECTUMSEMPRA("Sectumsempra", "Ferite profonde che sanguinano", Kind.PROJECTILE, 50, 0xFF1111, 0xFFFFFF, Style.BLOOD, Formatting.DARK_RED),
    CRUCIO("Crucio", "Dolore atroce (Anatema)", Kind.PROJECTILE, 60, 0xFF2020, 0x550000, Style.BLOOD, Formatting.DARK_RED),
    AVADA_KEDAVRA("Avada Kedavra", "La Maledizione che Uccide", Kind.PROJECTILE, 120, 0x22FF44, 0xCCFFCC, Style.GREEN, Formatting.GREEN),
    TABULA_MORTEM("Tabula Mortem", "Una tavola della morte: chi ci sta sopra marcisce", Kind.PROJECTILE, 160, 0x111111, 0x7A7A7A, Style.SOUL, Formatting.DARK_GRAY),
    JUSIS_JUREM("Jusis Jurem", "Giuramento vincolante: il bersaglio non può attaccare", Kind.PROJECTILE, 70, 0xFFD700, 0xFFFFFF, Style.LIGHT, Formatting.GOLD),
    NOX_NOLEM("Nox Nolem", "Attacco oscuro con scia nera", Kind.PROJECTILE, 50, 0x050505, 0x3A0A55, Style.BLACK, Formatting.DARK_GRAY),
    APPARIZIONE("Apparizione", "Diventi fumo nero e ti sposti in un lampo", Kind.SELF, 80, 0x040404, 0x2A0A3A, Style.BLACK, Formatting.BLACK),
    DRAGONIX("Dragonix", "Soffio di drago: palla di fuoco e nube ardente", Kind.PROJECTILE, 120, 0xAA33FF, 0xFF6A00, Style.DRAGON, Formatting.DARK_PURPLE),
    ARDEMONIO("Ardemonio", "Fuoco Maledetto: un inferno che divora tutto", Kind.PROJECTILE, 200, 0xFF3A00, 0xFFD000, Style.FIRE, Formatting.RED),
    LUMOS("Lumos", "Illumina e dona la vista nel buio", Kind.SELF, 20, 0xFFF6B0, 0xFFFFFF, Style.LIGHT, Formatting.YELLOW),
    LUMOS_MAXIMA("Lumos Maxima", "Luce accecante: rivela e brucia i non morti", Kind.SELF, 100, 0xFFFFFF, 0xFFE680, Style.LIGHT, Formatting.WHITE),
    NOX("Nox", "Spegne la luce", Kind.SELF, 20, 0x222233, 0x000000, Style.SOUL, Formatting.DARK_GRAY),
    PROTEGO("Protego", "Scudo che respinge proiettili e nemici", Kind.SELF, 100, 0x66CCFF, 0xFFFFFF, Style.LIGHT, Formatting.AQUA),
    EPISKEY("Episkey", "Cura le ferite", Kind.SELF, 80, 0xFF8AB0, 0xFFFFFF, Style.LIGHT, Formatting.LIGHT_PURPLE),
    ACCIO("Accio", "Richiama a te oggetti ed esperienza", Kind.SELF, 30, 0xB06BFF, 0xFFFFFF, Style.DEFAULT, Formatting.DARK_PURPLE),
    ASCENDIO("Ascendio", "Ti lancia in alto", Kind.SELF, 40, 0xFFFFFF, 0x99DDFF, Style.LIGHT, Formatting.WHITE),
    REPARO("Reparo", "Ripara gli oggetti danneggiati", Kind.SELF, 60, 0x66FFB0, 0xFFFFFF, Style.LIGHT, Formatting.GREEN),
    FINITE_INCANTATEM("Finite Incantatem", "Annulla gli incantesimi sul bersaglio", Kind.PROJECTILE, 30, 0xFFFFFF, 0xAAAAAA, Style.LIGHT, Formatting.WHITE),
    EXPECTO_PATRONUM("Expecto Patronum", "Evoca la luce argentea contro i nemici", Kind.PROJECTILE, 140, 0xDDF6FF, 0x8FD8FF, Style.LIGHT, Formatting.AQUA);

    public enum Kind { PROJECTILE, SELF }

    public enum Style { DEFAULT, BLACK, FIRE, DRAGON, ICE, BLOOD, LIGHT, GREEN, WATER, SOUL }

    public final String displayName;
    public final String description;
    public final Kind kind;
    public final int cooldown;
    public final int c1;
    public final int c2;
    public final Style style;
    public final Formatting color;

    Spell(String displayName, String description, Kind kind, int cooldown, int c1, int c2, Style style, Formatting color) {
        this.displayName = displayName;
        this.description = description;
        this.kind = kind;
        this.cooldown = cooldown;
        this.c1 = c1;
        this.c2 = c2;
        this.style = style;
        this.color = color;
    }

    public double speed() {
        return switch (this) {
            case NOX_NOLEM -> 2.4;
            case EXPECTO_PATRONUM -> 1.3;
            case DRAGONIX, ARDEMONIO -> 1.5;
            default -> 1.9;
        };
    }

    public static Spell byIndex(int i) {
        Spell[] v = values();
        return v[Math.floorMod(i, v.length)];
    }
}
