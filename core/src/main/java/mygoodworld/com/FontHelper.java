package mygoodworld.com;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;

/**
 * Вспомогательный класс для создания четких шрифтов
 */
public class FontHelper {
    
    /**
     * Создает четкий шрифт с правильными настройками
     * Использует стандартный BitmapFont с оптимальными настройками для читаемости
     */
    public static BitmapFont createFont() {
        BitmapFont font = new BitmapFont();
        
        // Настройка фильтрации для четкости
        if (font.getRegion() != null && font.getRegion().getTexture() != null) {
            // Используем MipMapLinearLinear для лучшего качества при масштабировании
            font.getRegion().getTexture().setFilter(
                Texture.TextureFilter.MipMapLinearLinear, 
                Texture.TextureFilter.Linear
            );
        }
        
        // Используем небольшой масштаб для читаемости без размытия
        font.getData().setScale(1.5f);
        
        // Целочисленное позиционирование для четкости
        font.setUseIntegerPositions(true);
        
        return font;
    }
}

