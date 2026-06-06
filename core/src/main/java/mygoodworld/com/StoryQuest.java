package mygoodworld.com;

/**
 * Сюжетные квесты игры
 */
public class StoryQuest extends Quest {
    
    public enum StoryQuestType {
        CEMETERY_INVESTIGATION,  // Расследование на кладбище
        CEMETERY_RIDDLE,         // Загадка на надгробии
        CEMETERY_WAVES,          // Волны зомби на кладбище
        CEMETERY_BOSS,           // Босс зомби
        DUNGEON_FIRST_5_FLOORS,  // Пройти первые 5 этажей данжа
        LAKE_MEETING,            // Встреча с полководцем у озера
        LAKE_FISH_BOSS,          // Бой с большой рыбой
        TOURNAMENT_REGISTRATION, // Запись на турнир
        TOURNAMENT_COLISEUM,     // Турнир в колизее
        KING_CHOICE,             // Выбор: напасть на короля или согласиться
        FINAL_CHOICE              // Финальный выбор: карета или освобождение
    }
    
    private StoryQuestType questType;
    private int currentWave = 0;
    private int maxWaves = 3;
    private boolean requiresNightTime = false;
    private String requiredItem = null;
    
    public StoryQuest(String id, String title, String description, StoryQuestType type) {
        super(id, title, description, 0);
        this.questType = type;
        
        // Настройка квеста в зависимости от типа
        switch (type) {
            case CEMETERY_INVESTIGATION:
                this.requiresNightTime = false;
                break;
            case CEMETERY_RIDDLE:
                this.requiresNightTime = true;
                this.requiredItem = "Mysterious Artifact";
                break;
            case CEMETERY_WAVES:
                this.setTargetKills(15); // 3 волны по 5 зомби
                this.maxWaves = 3;
                break;
            case CEMETERY_BOSS:
                this.setTargetKills(1); // 1 босс
                break;
            case DUNGEON_FIRST_5_FLOORS:
                this.setTargetKills(0); // Не убийства, а прохождение этажей
                break;
        }
    }
    
    public StoryQuestType getQuestType() {
        return questType;
    }
    
    public int getCurrentWave() {
        return currentWave;
    }
    
    public void setCurrentWave(int wave) {
        this.currentWave = wave;
    }
    
    public int getMaxWaves() {
        return maxWaves;
    }
    
    public boolean requiresNightTime() {
        return requiresNightTime;
    }
    
    public String getRequiredItem() {
        return requiredItem;
    }
    
    // Метод setTargetKills уже есть в базовом классе Quest
}

