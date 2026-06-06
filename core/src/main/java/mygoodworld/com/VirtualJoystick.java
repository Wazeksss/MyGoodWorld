package mygoodworld.com;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;

/**
 * Виртуальный джойстик для мобильного управления
 */
public class VirtualJoystick {
    private Vector2 center; // Центр джойстика
    private Vector2 knob; // Позиция ручки джойстика
    private float radius; // Радиус области джойстика
    private float knobRadius; // Радиус ручки
    private boolean isActive; // Активен ли джойстик
    private boolean wasActiveLastFrame; // Был ли активен в предыдущем кадре
    private int pointer; // ID указателя (пальца)
    private float deadZone; // Мертвая зона (процент от радиуса)
    private boolean wasJustActivated; // Только что активирован (для одноразовых действий)
    private TextureRegion icon; // Иконка для отображения на джойстике
    private Vector2 realDirection; // Реальное направление к пальцу (даже если он за пределами джойстика)
    
    public VirtualJoystick(float centerX, float centerY, float radius, float knobRadius) {
        this.center = new Vector2(centerX, centerY);
        this.knob = new Vector2(centerX, centerY);
        this.radius = radius;
        this.knobRadius = knobRadius;
        this.isActive = false;
        this.pointer = -1;
        this.deadZone = 0.15f; // 15% мертвая зона
        this.icon = null;
        this.realDirection = new Vector2();
    }
    
    /**
     * Устанавливает иконку для джойстика
     */
    public void setIcon(TextureRegion icon) {
        this.icon = icon;
    }
    
    /**
     * Обновляет состояние джойстика на основе касаний
     * @param camera Камера для преобразования координат
     * @return true если джойстик активен
     */
    public boolean update(OrthographicCamera camera) {
        wasActiveLastFrame = isActive;
        wasJustActivated = false;
        
        // Сначала проверяем, активен ли текущий pointer и все еще касается экрана
        if (isActive && pointer >= 0) {
            if (!Gdx.input.isTouched(pointer)) {
                // Палец убран - сбрасываем джойстик
                reset();
                return false;
            } else {
                // Палец все еще касается - обновляем позицию джойстика
                // Продолжаем отслеживать палец даже если он вышел за пределы джойстика
                Vector3 touchPos = new Vector3(Gdx.input.getX(pointer), Gdx.input.getY(pointer), 0);
                camera.unproject(touchPos);
                
                // Вычисляем реальное направление от центра к позиции пальца
                realDirection.set(touchPos.x - center.x, touchPos.y - center.y);
                float distance = realDirection.len();
                
                // Ограничиваем визуальную позицию ручки радиусом для отображения,
                // но сохраняем реальное направление для движения
                Vector2 visualDirection = realDirection.cpy();
                if (distance > radius) {
                    visualDirection.nor().scl(radius);
                }
                
                knob.set(center.x + visualDirection.x, center.y + visualDirection.y);
                return true;
            }
        }
        
        // Если джойстик не активен, ищем новое касание
        for (int i = 0; i < 10; i++) { // Поддержка до 10 касаний
            if (Gdx.input.isTouched(i)) {
                Vector3 touchPos = new Vector3(Gdx.input.getX(i), Gdx.input.getY(i), 0);
                camera.unproject(touchPos);
                
                // Проверяем, находится ли касание в области джойстика
                float dist = center.dst(touchPos.x, touchPos.y);
                if (dist <= radius * 1.5f) { // Увеличиваем область захвата
                    // Проверяем, только что ли активирован джойстик (до установки isActive)
                    boolean justActivated = !isActive;
                    
                    isActive = true;
                    pointer = i;
                    
                    // Устанавливаем wasJustActivated только если джойстик только что активирован
                    if (justActivated) {
                        wasJustActivated = true;
                    }
                    
                    // Вычисляем реальное направление от центра к касанию
                    realDirection.set(touchPos.x - center.x, touchPos.y - center.y);
                    float distance = realDirection.len();
                    
                    // Ограничиваем визуальную позицию ручки радиусом
                    Vector2 visualDirection = realDirection.cpy();
                    if (distance > radius) {
                        visualDirection.nor().scl(radius);
                    }
                    
                    knob.set(center.x + visualDirection.x, center.y + visualDirection.y);
                    return true;
                }
            }
        }
        
        // Нет активных касаний - джойстик неактивен
        if (isActive) {
            reset();
        }
        
        return false;
    }
    
    /**
     * Сбрасывает джойстик в центр
     */
    public void reset() {
        knob.set(center);
        realDirection.setZero();
        isActive = false;
        pointer = -1;
        wasJustActivated = false;
    }
    
    /**
     * Проверяет, был ли джойстик только что активирован (для одноразовых действий)
     */
    public boolean wasJustActivated() {
        return wasJustActivated;
    }
    
    /**
     * Возвращает нормализованное направление джойстика (от -1 до 1)
     * Использует реальное направление к пальцу, даже если он за пределами джойстика
     */
    public Vector2 getDirection() {
        if (!isActive || pointer < 0) {
            return new Vector2(0, 0);
        }
        
        // Используем сохраненное реальное направление к пальцу
        float distance = realDirection.len();
        
        // Применяем мертвую зону
        if (distance < radius * deadZone) {
            return new Vector2(0, 0);
        }
        
        // Нормализуем направление - оно указывает точно в сторону пальца
        Vector2 direction = realDirection.cpy().nor();
        
        // Вычисляем интенсивность: если палец за пределами радиуса, используем максимальную (1.0)
        float intensity;
        if (distance >= radius) {
            intensity = 1.0f; // Максимальная интенсивность, если палец за пределами
        } else {
            intensity = MathUtils.clamp((distance - radius * deadZone) / (radius * (1 - deadZone)), 0, 1);
        }
        
        direction.scl(intensity);
        
        return direction;
    }
    
    /**
     * Возвращает угол направления в градусах
     */
    public float getAngle() {
        Vector2 dir = getDirection();
        if (dir.len2() < 0.01f) {
            return 0;
        }
        return dir.angleDeg();
    }
    
    /**
     * Проверяет, активен ли джойстик
     */
    public boolean isActive() {
        return isActive;
    }
    
    /**
     * Рисует джойстик на экране
     * Предполагается, что ShapeRenderer уже начат (begin() вызван) с типом Filled
     */
    public void render(ShapeRenderer shapeRenderer) {
        render(shapeRenderer, null);
    }
    
    /**
     * Рисует джойстик на экране с заданным цветом фона
     * Предполагается, что ShapeRenderer уже начат (begin() вызван) с типом Filled
     */
    public void render(ShapeRenderer shapeRenderer, Color backgroundColor) {
        // Рисуем фон джойстика (полупрозрачный круг)
        if (backgroundColor != null) {
            shapeRenderer.setColor(backgroundColor);
        } else {
            shapeRenderer.setColor(0.3f, 0.3f, 0.3f, 0.5f);
        }
        shapeRenderer.circle(center.x, center.y, radius, 32);
        
        // Рисуем ручку джойстика
        if (isActive) {
            shapeRenderer.setColor(0.8f, 0.8f, 0.8f, 0.9f);
        } else {
            shapeRenderer.setColor(0.6f, 0.6f, 0.6f, 0.7f);
        }
        shapeRenderer.circle(knob.x, knob.y, knobRadius, 16);
    }
    
    /**
     * Рисует иконку на ручке джойстика
     */
    public void renderIcon(SpriteBatch batch) {
        if (icon != null) {
            float iconSize = knobRadius * 1.4f; // Размер иконки немного больше ручки
            batch.draw(icon, 
                knob.x - iconSize / 2, 
                knob.y - iconSize / 2, 
                iconSize, 
                iconSize
            );
        }
    }
    
    /**
     * Рисует контур джойстика (вызывается отдельно с типом Line)
     */
    public void renderOutline(ShapeRenderer shapeRenderer) {
        // Контур фона
        shapeRenderer.setColor(0.5f, 0.5f, 0.5f, 0.8f);
        Gdx.gl.glLineWidth(2.0f);
        shapeRenderer.circle(center.x, center.y, radius, 32);
        
        // Контур ручки
        shapeRenderer.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        shapeRenderer.circle(knob.x, knob.y, knobRadius, 16);
        Gdx.gl.glLineWidth(1.0f);
    }
    
    /**
     * Устанавливает позицию центра джойстика
     */
    public void setCenter(float x, float y) {
        center.set(x, y);
        if (!isActive) {
            knob.set(x, y);
        }
    }
    
    /**
     * Получает центр джойстика
     */
    public Vector2 getCenter() {
        return center.cpy();
    }
}

