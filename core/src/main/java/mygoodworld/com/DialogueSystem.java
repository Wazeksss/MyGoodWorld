package mygoodworld.com;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;

import java.util.ArrayList;
import java.util.List;

/**
 * Система диалогов с NPC
 */
public class DialogueSystem {
    private List<DialogueLine> dialogueLines; // Список реплик диалога (с указанием автора)
    private int currentLineIndex = 0; // Текущая реплика
    private String displayedText = ""; // Текст, который отображается сейчас
    private String fullText = ""; // Полный текст текущей реплики
    private float textAnimationTimer = 0f; // Таймер для анимации текста
    private float textSpeed = 0.05f; // Скорость появления текста (секунды на символ)
    private boolean isTextComplete = false; // Завершена ли анимация текста
    private boolean isDialogueActive = false; // Активен ли диалог
    private NPC currentNPC = null; // Текущий NPC
    private TextureRegion npcPortrait = null; // Портрет NPC
    private TextureRegion playerPortrait = null; // Портрет игрока
    
    // UI параметры
    private float dialogueBoxHeight = 150f;
    private float dialogueBoxPadding = 20f;
    private float portraitSize = 120f;
    private float portraitPadding = 15f;
    
    public DialogueSystem() {
        dialogueLines = new ArrayList<>();
    }
    
    /**
     * Начинает диалог с NPC (старый метод для обратной совместимости)
     */
    public void startDialogue(NPC npc, List<String> lines) {
        // Конвертируем старый формат в новый
        List<DialogueLine> dialogueLines = new ArrayList<>();
        if (lines != null && !lines.isEmpty()) {
            for (String line : lines) {
                dialogueLines.add(new DialogueLine(line, DialogueLine.Speaker.NPC));
            }
        }
        startDialogueWithLines(npc, dialogueLines);
    }
    
    /**
     * Начинает диалог с NPC (новый метод с поддержкой реплик игрока)
     */
    public void startDialogueWithLines(NPC npc, List<DialogueLine> lines) {
        if (lines == null || lines.isEmpty()) {
            // Если диалога нет, создаем стандартный
            lines = createDefaultDialogue(npc);
        }
        
        this.dialogueLines = new ArrayList<>(lines);
        this.currentLineIndex = 0;
        this.currentNPC = npc;
        this.isDialogueActive = true;
        this.isTextComplete = false;
        this.textAnimationTimer = 0f;
        
        // Загружаем портреты
        loadNPCPortrait(npc);
        loadPlayerPortrait();
        
        // Начинаем с первой реплики
        startNextLine();
    }
    
    /**
     * Создает стандартный диалог для NPC
     */
    private List<DialogueLine> createDefaultDialogue(NPC npc) {
        List<DialogueLine> lines = new ArrayList<>();
        String npcName = npc.getName();
        
        lines.add(new DialogueLine("Hello! I am " + npcName + ".", DialogueLine.Speaker.NPC));
        lines.add(new DialogueLine("I have a quest for you.", DialogueLine.Speaker.NPC));
        lines.add(new DialogueLine("Kill 5 zombies and return to me.", DialogueLine.Speaker.NPC));
        
        return lines;
    }
    
    /**
     * Загружает портрет NPC (пока используем плейсхолдер)
     */
    private void loadNPCPortrait(NPC npc) {
        // TODO: Загрузить реальный портрет NPC из текстур
        // Пока используем плейсхолдер - можно использовать спрайт NPC или создать простой
        if (npc != null && npc.getSprite() != null) {
            npcPortrait = npc.getSprite();
        } else {
            npcPortrait = null; // Будет создан при рендеринге
        }
    }
    
    /**
     * Загружает портрет игрока
     */
    private void loadPlayerPortrait() {
        // TODO: Загрузить реальный портрет игрока из текстур
        // Пока используем плейсхолдер
        playerPortrait = null; // Будет создан при рендеринге
    }
    
    /**
     * Начинает следующую реплику
     */
    private void startNextLine() {
        if (currentLineIndex < dialogueLines.size()) {
            DialogueLine line = dialogueLines.get(currentLineIndex);
            fullText = line.getText();
            displayedText = "";
            textAnimationTimer = 0f;
            isTextComplete = false;
        } else {
            // Диалог закончен - завершаем диалог
            endDialogue();
        }
    }
    
    /**
     * Получает текущую реплику диалога
     */
    private DialogueLine getCurrentLine() {
        if (currentLineIndex < dialogueLines.size()) {
            return dialogueLines.get(currentLineIndex);
        }
        return null;
    }
    
    /**
     * Обновляет анимацию текста
     */
    public void update(float delta, VirtualJoystick attackJoystick) {
        if (!isDialogueActive) return;
        
        if (!isTextComplete) {
            textAnimationTimer += delta;
            int charsToShow = (int)(textAnimationTimer / textSpeed);
            
            if (charsToShow >= fullText.length()) {
                displayedText = fullText;
                isTextComplete = true;
            } else {
                displayedText = fullText.substring(0, charsToShow);
            }
        }
        
        // Обработка нажатия для скипа/продолжения (только касание)
        if (Gdx.input.justTouched()) {
            if (isTextComplete) {
                // Переход к следующей реплике
                currentLineIndex++;
                startNextLine();
            } else {
                // Скип анимации текста
                displayedText = fullText;
                isTextComplete = true;
            }
        }
        
        // Обрабатываем правый стик атаки для перехода к следующей реплике (если текст завершен)
        boolean attackStickPressed = attackJoystick != null && attackJoystick.wasJustActivated();
        if (attackStickPressed && isTextComplete) {
            currentLineIndex++;
            startNextLine();
        }
    }
    
    /**
     * Завершает диалог
     */
    public void endDialogue() {
        isDialogueActive = false;
        currentLineIndex = 0;
        dialogueLines.clear();
        displayedText = "";
        fullText = "";
        // НЕ очищаем currentNPC сразу - он нужен для выдачи квеста
        // currentNPC будет очищен после выдачи квеста
    }
    
    /**
     * Получает текущего NPC (для выдачи квеста после диалога)
     */
    public NPC getCurrentNPC() {
        return currentNPC;
    }
    
    /**
     * Очищает NPC после выдачи квеста
     */
    public void clearNPC() {
        currentNPC = null;
    }
    
    /**
     * Проверяет, есть ли еще реплики в диалоге
     */
    public boolean hasMoreLines() {
        return currentLineIndex < dialogueLines.size() - 1;
    }
    
    /**
     * Проверяет, завершен ли текст текущей реплики
     */
    public boolean isTextComplete() {
        return isTextComplete;
    }
    
    /**
     * Рисует UI диалога
     */
    public void render(OrthographicCamera hudCamera, SpriteBatch batch, ShapeRenderer shapeRenderer, 
                      BitmapFont font, GlyphLayout layout) {
        if (!isDialogueActive) return;
        
        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();
        
        // Прямоугольник диалога снизу
        float dialogueBoxY = 0f;
        float dialogueBoxWidth = screenWidth;
        
        shapeRenderer.setProjectionMatrix(hudCamera.combined);
        batch.setProjectionMatrix(hudCamera.combined);
        
        // Рисуем фон диалога
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.1f, 0.1f, 0.1f, 0.95f);
        shapeRenderer.rect(0, dialogueBoxY, dialogueBoxWidth, dialogueBoxHeight);
        shapeRenderer.end();
        
        // Рисуем контур
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        Gdx.gl.glLineWidth(3.0f);
        shapeRenderer.setColor(0.5f, 0.5f, 0.5f, 1.0f);
        shapeRenderer.rect(0, dialogueBoxY, dialogueBoxWidth, dialogueBoxHeight);
        Gdx.gl.glLineWidth(1.0f);
        shapeRenderer.end();
        
        // Определяем, кто говорит в текущей реплике
        DialogueLine currentDialogueLine = getCurrentLine();
        boolean isPlayerSpeaking = currentDialogueLine != null && currentDialogueLine.isPlayer();
        
        // Рисуем портрет (NPC слева, игрок справа, или наоборот)
        float portraitX = portraitPadding;
        float portraitY = dialogueBoxY + (dialogueBoxHeight - portraitSize) / 2;
        
        // Если говорит игрок - портрет справа, если NPC - слева
        boolean portraitOnLeft = !isPlayerSpeaking;
        
        if (!portraitOnLeft) {
            portraitX = screenWidth - portraitSize - portraitPadding;
        }
        
        // Выбираем портрет в зависимости от того, кто говорит
        TextureRegion currentPortrait = isPlayerSpeaking ? playerPortrait : npcPortrait;
        String speakerName = isPlayerSpeaking ? "You" : (currentNPC != null ? currentNPC.getName() : "NPC");
        
        // Рисуем квадрат для портрета
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.3f, 0.3f, 0.3f, 1.0f);
        shapeRenderer.rect(portraitX, portraitY, portraitSize, portraitSize);
        shapeRenderer.end();
        
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        Gdx.gl.glLineWidth(2.0f);
        shapeRenderer.setColor(0.7f, 0.7f, 0.7f, 1.0f);
        shapeRenderer.rect(portraitX, portraitY, portraitSize, portraitSize);
        Gdx.gl.glLineWidth(1.0f);
        shapeRenderer.end();
        
        // Если есть портрет, рисуем его
        if (currentPortrait != null) {
            batch.begin();
            batch.draw(currentPortrait, portraitX, portraitY, portraitSize, portraitSize);
            batch.end();
        } else {
            // Рисуем плейсхолдер - имя говорящего
            batch.begin();
            font.setColor(0.8f, 0.8f, 0.8f, 1.0f);
            layout.setText(font, speakerName);
            font.draw(batch, speakerName, 
                portraitX + (portraitSize - layout.width) / 2, 
                portraitY + portraitSize / 2 + layout.height / 2);
            batch.end();
        }
        
        // Рисуем текст диалога
        float textX = portraitOnLeft ? 
            portraitX + portraitSize + portraitPadding * 2 : 
            portraitPadding;
        float textY = dialogueBoxY + dialogueBoxHeight - dialogueBoxPadding;
        float textWidth = screenWidth - textX - portraitPadding - (portraitOnLeft ? 0 : portraitSize + portraitPadding);
        
        batch.begin();
        font.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        
        // Используем встроенный перенос текста шрифта для правильного отображения
        // Устанавливаем масштаб шрифта для лучшей читаемости (увеличен с 2.0f до 3.5f)
        float originalScale = font.getScaleX();
        font.getData().setScale(3.5f);
        
        // Разбиваем текст на строки, если он не помещается
        String[] words = displayedText.split(" ");
        StringBuilder textLine = new StringBuilder();
        float lineHeight = layout.height * 1.3f;
        float currentY = textY;
        
        for (String word : words) {
            String testLine = textLine.length() > 0 ? textLine + " " + word : word;
            layout.setText(font, testLine);
            
            if (layout.width > textWidth && textLine.length() > 0) {
                // Текущая строка заполнена, рисуем её и начинаем новую
                font.draw(batch, textLine.toString(), textX, currentY);
                currentY -= lineHeight;
                textLine = new StringBuilder(word);
            } else {
                textLine = new StringBuilder(testLine);
            }
        }
        
        // Рисуем последнюю строку
        if (textLine.length() > 0) {
            font.draw(batch, textLine.toString(), textX, currentY);
        }
        
        // Восстанавливаем масштаб шрифта
        font.getData().setScale(originalScale);
        
        // Индикатор продолжения (если текст завершен)
        if (isTextComplete && currentLineIndex < dialogueLines.size() - 1) {
            font.setColor(0.7f, 0.7f, 0.7f, 1.0f);
            String continueText = "Нажмите для продолжения...";
            layout.setText(font, continueText);
            font.draw(batch, continueText, 
                screenWidth - layout.width - portraitPadding, 
                dialogueBoxY + dialogueBoxPadding);
        }
        
        batch.end();
    }
    
    /**
     * Проверяет, активен ли диалог
     */
    public boolean isDialogueActive() {
        return isDialogueActive;
    }
}

