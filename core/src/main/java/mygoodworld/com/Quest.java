package mygoodworld.com;

import com.badlogic.gdx.Gdx;

/**
 * Класс для представления квеста
 */
public class Quest {
    public enum QuestStatus {
        NOT_TAKEN,    // Квест не взят
        IN_PROGRESS,  // Квест в процессе
        COMPLETED,    // Квест выполнен
        TURNED_IN     // Квест сдан
    }
    
    private String id;
    private String title;
    private String description;
    private QuestStatus status;
    private int targetKills; // Количество убийств для выполнения
    private int currentKills; // Текущее количество убийств
    
    public Quest(String id, String title, String description, int targetKills) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.status = QuestStatus.NOT_TAKEN;
        this.targetKills = targetKills;
        this.currentKills = 0;
    }
    
    public void takeQuest() {
        if (status == QuestStatus.NOT_TAKEN) {
            status = QuestStatus.IN_PROGRESS;
            Gdx.app.log("Quest", "Quest taken: " + title + ", Status changed to IN_PROGRESS");
        } else {
            Gdx.app.log("Quest", "Cannot take quest: " + title + ", current status: " + status);
        }
    }
    
    public void addKill() {
        if (status == QuestStatus.IN_PROGRESS) {
            currentKills++;
            Gdx.app.log("Quest", "Kill added to quest: " + title + " - " + currentKills + "/" + targetKills);
            if (currentKills >= targetKills) {
                status = QuestStatus.COMPLETED;
                Gdx.app.log("Quest", "Quest completed: " + title);
            }
        } else {
            Gdx.app.log("Quest", "Cannot add kill - quest status is: " + status + " (need IN_PROGRESS)");
        }
    }
    
    public void turnIn() {
        if (status == QuestStatus.COMPLETED) {
            status = QuestStatus.TURNED_IN;
        }
    }
    
    // Геттеры
    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public QuestStatus getStatus() { return status; }
    public int getTargetKills() { return targetKills; }
    public int getCurrentKills() { return currentKills; }
    
    public String getProgressText() {
        return String.format("%d / %d", currentKills, targetKills);
    }
    
    public void setTargetKills(int kills) {
        this.targetKills = kills;
    }
}

