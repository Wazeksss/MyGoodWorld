package mygoodworld.com;

/**
 * Класс для хранения одной реплики диалога с указанием автора
 */
public class DialogueLine {
    public enum Speaker {
        NPC,    // Реплика от NPC
        PLAYER  // Реплика от игрока
    }
    
    private String text;      // Текст реплики
    private Speaker speaker;  // Кто говорит (NPC или игрок)
    
    public DialogueLine(String text, Speaker speaker) {
        this.text = text;
        this.speaker = speaker;
    }
    
    public String getText() {
        return text;
    }
    
    public Speaker getSpeaker() {
        return speaker;
    }
    
    public boolean isNPC() {
        return speaker == Speaker.NPC;
    }
    
    public boolean isPlayer() {
        return speaker == Speaker.PLAYER;
    }
}
