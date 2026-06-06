package mygoodworld.com;

/**
 * Ранг гильдии игрока
 */
public enum GuildRank {
    NONE(0, "Без ранга"),
    APPRENTICE(1, "Ученик"),
    MEMBER(2, "Член гильдии"),
    VETERAN(3, "Ветеран"),
    MASTER(4, "Мастер");
    
    private final int level;
    private final String name;
    
    GuildRank(int level, String name) {
        this.level = level;
        this.name = name;
    }
    
    public int getLevel() {
        return level;
    }
    
    public String getName() {
        return name;
    }
    
    public GuildRank getNext() {
        if (this == MASTER) return MASTER;
        return values()[this.ordinal() + 1];
    }
}








