package mygoodworld.com;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;

/**
 * Рендерит фонарь вокруг игрока ночью с плавным эффектом нарастания
 */
public class PlayerLightRenderer {
    
    private static float lightIntensity = 0f; // Текущая интенсивность света (0-1)
    private static float targetIntensity = 0f; // Целевая интенсивность
    private static final float LIGHT_FADE_SPEED = 2.0f; // Скорость плавного появления/исчезновения
    
    /**
     * Рендерит свет вокруг игрока ночью
     * @param camera Камера мира
     * @param shapeRenderer ShapeRenderer для отрисовки
     * @param playerPos Позиция игрока в мире
     * @param dayProgress Прогресс дня (0-1)
     * @param transitionThreshold Порог перехода день/ночь
     */
    public static void render(OrthographicCamera camera, ShapeRenderer shapeRenderer, 
                             Vector2 playerPos, float dayProgress, float transitionThreshold) {
        // Определяем, ночь ли сейчас
        boolean isNight = dayProgress < 0.25f || dayProgress > 0.75f;
        
        // Плавно изменяем целевую интенсивность
        if (isNight) {
            targetIntensity = 1.0f;
        } else {
            targetIntensity = 0.0f;
        }
        
        // Плавно интерполируем текущую интенсивность к целевой
        float delta = Gdx.graphics.getDeltaTime();
        if (lightIntensity < targetIntensity) {
            lightIntensity = Math.min(targetIntensity, 
                lightIntensity + delta * LIGHT_FADE_SPEED);
        } else if (lightIntensity > targetIntensity) {
            lightIntensity = Math.max(targetIntensity, 
                lightIntensity - delta * LIGHT_FADE_SPEED);
        }
        
        // Если интенсивность слишком мала, не рисуем
        if (lightIntensity < 0.01f) return;
        
        // Включаем блендинг для эффекта свечения
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        
        shapeRenderer.setProjectionMatrix(camera.combined);
        
        if (shapeRenderer.isDrawing()) {
            shapeRenderer.end();
        }
        
        try {
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
            
            // Фонарик должен быть под героем (у ног), а не на герое
            // Смещаем позицию света вниз от центра персонажа (под ноги)
            // Чуть выше, так как герой не по середине
            float lightOffsetY = -0.3f; // Смещение вниз (чуть выше, под ноги героя)
            Vector2 lightPos = new Vector2(playerPos.x, playerPos.y + lightOffsetY);
            
            // Маленький радиус фонарика (не такой сильный)
            float lightRadius = 0.8f; // Маленький радиус
            
            // Рисуем только внешние круги для освещения области вокруг героя
            // Внутренний круг убран, чтобы не закрывать героя
            // Внешний круг (самый прозрачный) - освещает область вокруг
            float outerAlpha = lightIntensity * 0.15f;
            shapeRenderer.setColor(1.0f, 0.95f, 0.7f, outerAlpha);
            shapeRenderer.circle(lightPos.x, lightPos.y, lightRadius * 1.5f, 20);
            
            // Средний круг - освещает область
            float middleAlpha = lightIntensity * 0.25f;
            shapeRenderer.setColor(1.0f, 0.98f, 0.8f, middleAlpha);
            shapeRenderer.circle(lightPos.x, lightPos.y, lightRadius * 1.2f, 20);
            
            // Внутренний круг - очень прозрачный, только для мягкого свечения
            float innerAlpha = lightIntensity * 0.2f; // Очень прозрачный, чтобы не закрывать героя
            shapeRenderer.setColor(1.0f, 1.0f, 0.9f, innerAlpha);
            shapeRenderer.circle(lightPos.x, lightPos.y, lightRadius * 0.8f, 20);
            
            // Центральная точка УБРАНА - не нужна
            
        } finally {
            if (shapeRenderer.isDrawing()) {
                shapeRenderer.end();
            }
        }
        
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }
}

