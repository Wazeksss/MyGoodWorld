package mygoodworld.com;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;

/**
 * Виртуальная кнопка для мобильного управления
 */
public class VirtualButton {
    private Vector2 center; // Центр кнопки
    private float radius; // Радиус кнопки
    private boolean isPressed; // Нажата ли кнопка
    private boolean wasJustPressed; // Только что нажата (для одноразовых действий)
    private int pointer; // ID указателя (пальца)
    private String label; // Текст на кнопке
    private TextureRegion icon; // Иконка для отображения на кнопке
    
    public VirtualButton(float centerX, float centerY, float radius, String label) {
        this.center = new Vector2(centerX, centerY);
        this.radius = radius;
        this.isPressed = false;
        this.wasJustPressed = false;
        this.pointer = -1;
        this.label = label;
        this.icon = null;
    }
    
    /**
     * Устанавливает иконку для кнопки
     */
    public void setIcon(TextureRegion icon) {
        this.icon = icon;
    }
    
    /**
     * Обновляет состояние кнопки на основе касаний
     * @param camera Камера для преобразования координат
     * @return true если кнопка нажата
     */
    public boolean update(OrthographicCamera camera) {
        boolean wasPressedLastFrame = isPressed;
        wasJustPressed = false;
        
        // Проверяем все касания
        isPressed = false;
        for (int i = 0; i < 10; i++) { // Поддержка до 10 касаний
            if (Gdx.input.isTouched(i)) {
                Vector3 touchPos = new Vector3(Gdx.input.getX(i), Gdx.input.getY(i), 0);
                camera.unproject(touchPos);
                
                // Проверяем, находится ли касание в области кнопки
                float dist = center.dst(touchPos.x, touchPos.y);
                if (dist <= radius) {
                    if (pointer == -1 || pointer == i) {
                        isPressed = true;
                        pointer = i;
                        
                        // Проверяем, только что ли нажата кнопка
                        if (!wasPressedLastFrame) {
                            wasJustPressed = true;
                        }
                        return true;
                    }
                }
            }
        }
        
        // Если активный указатель больше не касается экрана
        if (pointer >= 0 && !Gdx.input.isTouched(pointer)) {
            isPressed = false;
            pointer = -1;
        }
        
        return isPressed;
    }
    
    /**
     * Проверяет, нажата ли кнопка
     */
    public boolean isPressed() {
        return isPressed;
    }
    
    /**
     * Проверяет, была ли кнопка только что нажата (для одноразовых действий)
     */
    public boolean wasJustPressed() {
        return wasJustPressed;
    }
    
    /**
     * Рисует кнопку на экране
     * Предполагается, что ShapeRenderer уже начат (begin() вызван) с типом Filled
     */
    public void render(ShapeRenderer shapeRenderer) {
        // Рисуем фон кнопки
        if (isPressed) {
            shapeRenderer.setColor(0.4f, 0.6f, 0.9f, 0.8f); // Синий при нажатии
        } else {
            shapeRenderer.setColor(0.3f, 0.5f, 0.8f, 0.7f); // Синий в покое
        }
        shapeRenderer.circle(center.x, center.y, radius, 32);
    }
    
    /**
     * Рисует контур кнопки (вызывается отдельно с типом Line)
     */
    public void renderOutline(ShapeRenderer shapeRenderer) {
        shapeRenderer.setColor(0.7f, 0.7f, 0.9f, 1.0f);
        Gdx.gl.glLineWidth(2.0f);
        shapeRenderer.circle(center.x, center.y, radius, 32);
        Gdx.gl.glLineWidth(1.0f);
    }
    
    /**
     * Получает центр кнопки
     */
    public Vector2 getCenter() {
        return center.cpy();
    }
    
    /**
     * Получает радиус кнопки
     */
    public float getRadius() {
        return radius;
    }
    
    /**
     * Получает текст кнопки
     */
    public String getLabel() {
        return label;
    }
    
    /**
     * Рисует иконку на кнопке (в центре)
     */
    public void renderIcon(SpriteBatch batch) {
        if (icon != null) {
            float iconSize = radius * 1.2f; // Размер иконки немного больше кнопки
            batch.draw(icon, 
                center.x - iconSize / 2, 
                center.y - iconSize / 2, 
                iconSize, 
                iconSize
            );
        }
    }
    
    /**
     * Устанавливает позицию центра кнопки
     */
    public void setCenter(float x, float y) {
        center.set(x, y);
    }
}

