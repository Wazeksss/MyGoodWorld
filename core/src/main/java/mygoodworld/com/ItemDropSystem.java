package mygoodworld.com;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;

import java.util.Iterator;

import static mygoodworld.com.Constants.getAdaptiveEntityScale;

/**
 * Система управления выпавшими предметами на карте
 */
public class ItemDropSystem {
    
    public static class DroppedItem {
        public Item item;
        public Vector2 position;
        public float lifetime;
        public float floatOffset;
        public boolean collected;
        public float pulseTimer; // Для эффекта пульсации
        
        public DroppedItem(Item item, Vector2 pos) {
            this.item = item;
            this.position = pos.cpy();
            this.lifetime = 0f;
            this.floatOffset = 0f;
            this.collected = false;
            this.pulseTimer = 0f;
        }
    }
    
    private Array<DroppedItem> droppedItems = new Array<>();
    private static final float ITEM_LIFETIME = 30f; // Время жизни предмета на земле
    private static final float ITEM_FLOAT_SPEED = 2f; // Скорость парения
    private static final float ITEM_COLLECT_RANGE = 1.5f; // Дистанция подбора
    private static final float ITEM_PULSE_SPEED = 3f; // Скорость пульсации
    
    /**
     * Добавляет выпавший предмет на карту
     */
    public void addItem(Item item, Vector2 position) {
        if (item == null) {
            Gdx.app.log("ItemDropSystem", "ERROR: Trying to add null item!");
            return;
        }
        
        // Добавляем небольшое случайное смещение
        float angle = MathUtils.random(MathUtils.PI2);
        float spread = 0.3f;
        Vector2 dropPos = position.cpy().add(
            MathUtils.cos(angle) * spread,
            MathUtils.sin(angle) * spread
        );
        
        DroppedItem droppedItem = new DroppedItem(item, dropPos);
        droppedItems.add(droppedItem);
        Gdx.app.log("ItemDropSystem", "Item dropped: " + item.getName() + " at " + dropPos + ", total items: " + droppedItems.size);
    }
    
    /**
     * Обновляет состояние всех выпавших предметов
     */
    public void update(float delta, Vector2 playerPosition) {
        Iterator<DroppedItem> iter = droppedItems.iterator();
        while (iter.hasNext()) {
            DroppedItem droppedItem = iter.next();
            if (droppedItem.collected) {
                iter.remove();
                continue;
            }
            
            droppedItem.lifetime += delta;
            droppedItem.floatOffset += delta * ITEM_FLOAT_SPEED;
            droppedItem.pulseTimer += delta * ITEM_PULSE_SPEED;
            
            // Проверка подбора предмета
            float distance = droppedItem.position.dst(playerPosition);
            if (distance < ITEM_COLLECT_RANGE) {
                // Предмет можно подобрать - показываем подсказку
                // Подбор происходит при нажатии E (обрабатывается в GameScreen)
            }
            
            // Удаление старых предметов
            if (droppedItem.lifetime > ITEM_LIFETIME) {
                iter.remove();
            }
        }
    }
    
    /**
     * Пытается подобрать предмет рядом с игроком
     * @return поднятый предмет или null
     */
    public Item tryCollectItem(Vector2 playerPosition) {
        for (DroppedItem droppedItem : droppedItems) {
            if (droppedItem.collected) continue;
            
            float distance = droppedItem.position.dst(playerPosition);
            if (distance < ITEM_COLLECT_RANGE) {
                droppedItem.collected = true;
                Gdx.app.log("ItemDropSystem", "Item collected: " + droppedItem.item.getName());
                return droppedItem.item;
            }
        }
        return null;
    }
    
    /**
     * Проверяет, есть ли предметы рядом с игроком для подбора
     */
    public boolean hasItemsNearby(Vector2 playerPosition) {
        for (DroppedItem droppedItem : droppedItems) {
            if (droppedItem.collected) continue;
            float distance = droppedItem.position.dst(playerPosition);
            if (distance < ITEM_COLLECT_RANGE) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * Рендерит все выпавшие предметы на карте
     */
    public void render(OrthographicCamera camera, ShapeRenderer shapeRenderer, SpriteBatch batch) {
        if (droppedItems.size == 0) return;
        
        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        
        int renderedCount = 0;
        for (DroppedItem droppedItem : droppedItems) {
            if (droppedItem.collected) continue;
            
            Vector2 pos = droppedItem.position;
            float adaptiveScale = getAdaptiveEntityScale();
            float floatY = MathUtils.sin(droppedItem.floatOffset) * 0.2f * adaptiveScale;
            
            // Эффект пульсации
            float pulseScale = 1.0f + MathUtils.sin(droppedItem.pulseTimer) * 0.1f;
            
            // Рисуем предмет (синий квадрат с пульсацией) - увеличенный размер
            shapeRenderer.setColor(0.2f, 0.4f, 0.8f, 1f);
            float size = 0.6f * pulseScale * adaptiveScale; // Увеличен размер для лучшей видимости
            shapeRenderer.rect(pos.x - size / 2, pos.y + floatY - size / 2, size, size);
            
            // Внутренний квадрат
            shapeRenderer.setColor(0.3f, 0.5f, 0.9f, 1f);
            float innerSize = size * 0.6f;
            shapeRenderer.rect(pos.x - innerSize / 2, pos.y + floatY - innerSize / 2, innerSize, innerSize);
            
            // Внешняя рамка для лучшей видимости
            shapeRenderer.setColor(0.1f, 0.2f, 0.6f, 1f);
            float borderOffset = 0.05f * adaptiveScale;
            shapeRenderer.rect(pos.x - size / 2 - borderOffset, pos.y + floatY - size / 2 - borderOffset, 
                              size + borderOffset * 2, size + borderOffset * 2);
            
            renderedCount++;
        }
        
        shapeRenderer.end();
        
        // Логируем каждые 60 кадров для отладки
        if (Gdx.graphics.getFrameId() % 60 == 0 && renderedCount > 0) {
            Gdx.app.log("ItemDropSystem", "Rendering " + renderedCount + " items");
        }
    }
    
    /**
     * Рендерит подсказку о подборе предмета в HUD
     */
    public void renderPickupHint(OrthographicCamera hudCamera, SpriteBatch batch, BitmapFont font, GlyphLayout layout) {
        // Подсказка рендерится в GameScreen через InteractionUIRenderer
    }
    
    public Array<DroppedItem> getDroppedItems() {
        return droppedItems;
    }
}

