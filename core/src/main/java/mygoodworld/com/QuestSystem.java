package mygoodworld.com;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;

public class QuestSystem {
    // Статический экземпляр для сохранения квестов между картами
    private static QuestSystem instance = null;
    private Array<Quest> activeQuests = new Array<>();
    private Array<String> completedQuestIds = new Array<>(); // Список ID выполненных квестов
    private Array<NPC> npcs = new Array<>();
    private NPC currentInteractingNPC = null;
    private boolean showQuestUI = false;

    // Получить или создать экземпляр QuestSystem
    public static QuestSystem getInstance() {
        if (instance == null) {
            instance = new QuestSystem();
        }
        return instance;
    }

    // Сброс экземпляра (если нужно начать заново)
    public static void resetInstance() {
        instance = null;
    }

    private QuestSystem() {
        // Приватный конструктор для singleton
    }

    public void addNPC(NPC npc) {
        npcs.add(npc);
    }
    
    public Array<NPC> getNPCs() {
        return npcs;
    }

    // Очистить NPC при переходе на новую карту (квесты сохраняются)
    public void clearNPCs() {
        npcs.clear();
        currentInteractingNPC = null;
        showQuestUI = false;
    }

    public void addQuest(Quest quest) {
        if (!activeQuests.contains(quest, true)) {
            activeQuests.add(quest);
            Gdx.app.log("QuestSystem", "Quest added: " + quest.getTitle() + ", Status: " + quest.getStatus() + ", Target: " + quest.getTargetKills());
        } else {
            Gdx.app.log("QuestSystem", "Quest already in list: " + quest.getTitle());
        }
    }

    public void completeQuest(String questId) {
        Quest quest = findQuestById(questId);
        if (quest != null) {
            quest.turnIn();
            activeQuests.removeValue(quest, true);
            // Запоминаем выполненный квест
            if (!completedQuestIds.contains(questId, false)) {
                completedQuestIds.add(questId);
            }
            Gdx.app.log("QuestSystem", "Quest completed: " + quest.getTitle() + ", ID: " + questId);
        }
    }
    
    /**
     * Проверяет, был ли квест уже выполнен
     */
    public boolean isQuestCompleted(String questId) {
        return completedQuestIds.contains(questId, false);
    }
    
    /**
     * Проверяет, был ли квест с таким названием уже выполнен
     */
    public boolean isQuestTitleCompleted(String questTitle) {
        for (String questId : completedQuestIds) {
            // Ищем квест по ID (обычно quest_ + название)
            if (questId.contains(questTitle.toLowerCase().replace(" ", "_"))) {
                return true;
            }
        }
        return false;
    }

    public void onZombieKilled() {
        for (Quest quest : activeQuests) {
            if (quest.getStatus() == Quest.QuestStatus.IN_PROGRESS) {
                quest.addKill();
                Gdx.app.log("QuestSystem", "Quest updated: " + quest.getTitle() + " - " + quest.getProgressText());
            }
        }
    }

    public void update(Vector2 playerPosition) {
        currentInteractingNPC = null;
        for (NPC npc : npcs) {
            if (npc.isPlayerInRange(playerPosition)) {
                currentInteractingNPC = npc;
                break;
            }
        }
    }

    public void interact() {
        if (currentInteractingNPC != null) {
            currentInteractingNPC.interact(this);
            showQuestUI = true;
        }
    }

    public void closeQuestUI() {
        showQuestUI = false;
    }

    public void renderNPCs(OrthographicCamera camera, ShapeRenderer shapeRenderer, SpriteBatch batch) {
        shapeRenderer.setProjectionMatrix(camera.combined);
        if (batch != null) {
            batch.setProjectionMatrix(camera.combined);
        }
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        for (NPC npc : npcs) {
            npc.draw(shapeRenderer, batch);
        }
        shapeRenderer.end();
    }

    // ПОЛНОСТЬЮ ОБНОВЛЕННЫЙ МЕТОД ОТРИСОВКИ UI
    public void renderQuestUI(OrthographicCamera hudCamera, SpriteBatch batch, ShapeRenderer shapeRenderer, BitmapFont font, GlyphLayout layout) {
        if (!showQuestUI && currentInteractingNPC == null) return;

        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();
        float padding = 20;

        // --- ЭТАП 1: РИСУЕМ ФОНЫ (ShapeRenderer) ---
        // Сначала рисуем все подложки, чтобы они были ПОД текстом
        shapeRenderer.setProjectionMatrix(hudCamera.combined);

        // 1.1 Фон для подсказки (убран - теперь используются визуальные индикаторы)

        // 1.2 Фон для Окна Квеста
        float uiWidth = Math.min(600, screenWidth * 0.9f); // Чуть шире
        float uiHeight = Math.min(400, screenHeight * 0.7f);
        float uiX = (screenWidth - uiWidth) / 2;
        float uiY = (screenHeight - uiHeight) / 2;

        if (showQuestUI && currentInteractingNPC != null) {
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

            // Основной фон
            shapeRenderer.setColor(0.15f, 0.12f, 0.1f, 0.95f);
            shapeRenderer.rect(uiX, uiY, uiWidth, uiHeight);

            // Заголовок (полоска сверху)
            shapeRenderer.setColor(0.4f, 0.3f, 0.15f, 1f);
            shapeRenderer.rect(uiX, uiY + uiHeight - 50, uiWidth, 50);
            shapeRenderer.end();

            // Рамка
            shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
            shapeRenderer.setColor(0.6f, 0.5f, 0.3f, 1f);
            for (int i = 0; i < 3; i++) {
                float offset = i;
                shapeRenderer.rect(uiX - offset, uiY - offset, uiWidth + offset * 2, uiHeight + offset * 2);
            }
            shapeRenderer.end();
        }

        // --- ЭТАП 2: РИСУЕМ ТЕКСТ (SpriteBatch) ---
        // Теперь рисуем текст ПОВЕРХ фонов
        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();

        // 2.1 Текст подсказки (убран - теперь используются визуальные индикаторы)

        // 2.2 Текст внутри окна квеста
        if (showQuestUI && currentInteractingNPC != null) {
            Quest quest = currentInteractingNPC.getQuest();
            if (quest != null) {
                // Увеличенный масштаб для лучшей читаемости
                font.getData().setScale(5.0f);

                // Заголовок
                font.setColor(0.9f, 0.8f, 0.5f, 1f);
                float titleY = uiY + uiHeight - 15; // Центрируем в верхней плашке
                font.draw(batch, quest.getTitle(), uiX + padding, titleY);

                // Описание
                font.setColor(Color.WHITE);
                float descY = uiY + uiHeight - 70;
                font.draw(batch, quest.getDescription(), uiX + padding, descY, uiWidth - padding * 2, -1, true);

                // Статус прогресса
                float statusY = uiY + 80; // Ближе к низу
                if (quest.getStatus() == Quest.QuestStatus.IN_PROGRESS) {
                    String progress = "Progress: " + quest.getProgressText();
                    font.setColor(0.5f, 0.8f, 1f, 1f);
                    font.draw(batch, progress, uiX + padding, statusY);
                } else if (quest.getStatus() == Quest.QuestStatus.COMPLETED) {
                    font.setColor(0.2f, 1f, 0.2f, 1f);
                    font.draw(batch, "Quest completed! Press E to turn in.", uiX + padding, statusY);
                }

                // Кнопка закрытия
                font.setColor(0.6f, 0.6f, 0.6f, 1f);
                font.draw(batch, "Press ESC to close", uiX + padding, uiY + padding + 20);

                // Сброс цвета
                font.setColor(Color.WHITE);
            }
        }

        batch.end();
    }

    public void renderActiveQuests(OrthographicCamera hudCamera, SpriteBatch batch, BitmapFont font, GlyphLayout layout) {
        if (activeQuests.size == 0) {
            Gdx.app.log("QuestSystem", "No active quests to render (size: 0)");
            return;
        }

        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();

        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();
        float startY = screenHeight - 50; // Больше отступ сверху

        // Увеличиваем размер шрифта для квестов
        font.getData().setScale(1.5f); // Увеличен размер
        font.setColor(0.8f, 0.7f, 0.4f, 1f);

        String headerText = "Active Quests:";
        layout.setText(font, headerText);
        float headerX = (screenWidth - layout.width) / 2;
        font.draw(batch, headerText, headerX, startY);

        font.setColor(Color.WHITE);
        float y = startY - 40; // Больше интервал между квестами

        int renderedCount = 0;
        for (Quest quest : activeQuests) {
            if (quest.getStatus() == Quest.QuestStatus.IN_PROGRESS) {
                String questText = quest.getTitle() + ": " + quest.getProgressText();
                layout.setText(font, questText);
                float questX = (screenWidth - layout.width) / 2;
                font.draw(batch, questText, questX, y);
                y -= 40; // Увеличен интервал между квестами
                renderedCount++;
            }
        }
        
        Gdx.app.log("QuestSystem", "Rendered " + renderedCount + " quests out of " + activeQuests.size + " total");
        
        font.getData().setScale(1.0f); // Возвращаем базовый масштаб шрифта

        batch.end();
    }

    private Quest findQuestById(String questId) {
        for (Quest quest : activeQuests) {
            if (quest.getId().equals(questId)) {
                return quest;
            }
        }
        return null;
    }

    public Array<Quest> getActiveQuests() {
        return activeQuests;
    }

    // Метод для отладки - получить информацию о всех активных квестах
    public String getActiveQuestsDebugInfo() {
        StringBuilder sb = new StringBuilder();
        sb.append("Active quests count: ").append(activeQuests.size).append("\n");
        for (Quest quest : activeQuests) {
            sb.append("  - ").append(quest.getTitle())
              .append(" [").append(quest.getStatus())
              .append("] Progress: ").append(quest.getProgressText())
              .append("\n");
        }
        return sb.toString();
    }

    public NPC getCurrentInteractingNPC() {
        return currentInteractingNPC;
    }

    public boolean isShowQuestUI() {
        return showQuestUI;
    }
}
