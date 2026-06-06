package mygoodworld.com;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;

import java.util.Iterator;

import static mygoodworld.com.Constants.getAdaptiveEntityScale;

/**
 * Система управления монетами и их отображением
 */
public class CoinSystem {
    
    public static class Coin {
        public Vector2 position;
        public float lifetime;
        public float floatOffset;
        public boolean collected;
        
        public Coin(Vector2 pos) {
            this.position = pos.cpy();
            this.lifetime = 0f;
            this.floatOffset = 0f;
            this.collected = false;
        }
    }
    
    private int totalCoins = 0;
    private Array<Coin> coins = new Array<>();
    private static final float COIN_LIFETIME = 5f; // Время жизни монеты на земле
    private static final float COIN_FLOAT_SPEED = 2f; // Скорость парения
    private static final float COIN_COLLECT_RANGE = 1.5f; // Дистанция сбора
    
    public void addCoins(int amount, Vector2 position) {
        totalCoins += amount;
        // Создаем визуальные монеты
        for (int i = 0; i < amount; i++) {
            float angle = MathUtils.PI2 * i / amount;
            float spread = 0.5f;
            Vector2 coinPos = position.cpy().add(
                MathUtils.cos(angle) * spread,
                MathUtils.sin(angle) * spread
            );
            coins.add(new Coin(coinPos));
        }
    }
    
    public void update(float delta, Vector2 playerPosition) {
        Iterator<Coin> iter = coins.iterator();
        while (iter.hasNext()) {
            Coin coin = iter.next();
            if (coin.collected) {
                iter.remove();
                continue;
            }
            
            coin.lifetime += delta;
            coin.floatOffset += delta * COIN_FLOAT_SPEED;
            
            // Проверка сбора монеты
            float distance = coin.position.dst(playerPosition);
            if (distance < COIN_COLLECT_RANGE) {
                coin.collected = true;
                iter.remove();
                continue;
            }
            
            // Удаление старых монет
            if (coin.lifetime > COIN_LIFETIME) {
                iter.remove();
            }
        }
    }
    
    public void render(OrthographicCamera camera, ShapeRenderer shapeRenderer, SpriteBatch batch) {
        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        
        for (Coin coin : coins) {
            if (coin.collected) continue;
            
            Vector2 pos = coin.position;
            float floatY = MathUtils.sin(coin.floatOffset) * 0.2f * getAdaptiveEntityScale();
            float scale = getAdaptiveEntityScale();
            
            // Рисуем монету (желтый круг)
            shapeRenderer.setColor(0.9f, 0.8f, 0.1f, 1f);
            shapeRenderer.circle(pos.x, pos.y + floatY, 0.15f * scale, 16);
            
            // Внутренний круг
            shapeRenderer.setColor(1f, 0.9f, 0.2f, 1f);
            shapeRenderer.circle(pos.x, pos.y + floatY, 0.1f * scale, 16);
        }
        
        shapeRenderer.end();
    }
    
    public int getTotalCoins() {
        return totalCoins;
    }
    
    public void setTotalCoins(int coins) {
        this.totalCoins = coins;
    }
    
    public void renderHUD(OrthographicCamera hudCamera, SpriteBatch batch, BitmapFont font, GlyphLayout layout) {
        batch.setProjectionMatrix(hudCamera.combined);
        batch.begin();
        
        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();
        float padding = 10;
        
        // Рисуем иконку монеты и количество
        String coinText = String.format("Coins: %d", totalCoins);
        font.getData().setScale(1.2f); // Увеличенный размер для монет
        font.setColor(0.9f, 0.8f, 0.1f, 1f);
        
        layout.setText(font, coinText);
        float coinX = screenWidth - padding - layout.width;
        float coinY = screenHeight - padding - 200; // Опущено ниже для большего интервала
        
        font.draw(batch, coinText, coinX, coinY);
        
        font.getData().setScale(1.0f); // Возвращаем базовый масштаб
        batch.end();
    }
}

