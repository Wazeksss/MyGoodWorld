package mygoodworld.com;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

public class HudRenderer {

	public static void render(
			OrthographicCamera hudCamera,
			SpriteBatch batch,
			ShapeRenderer shapeRenderer,
			BitmapFont font,
			GlyphLayout layout,
			TextureRegion playerIcon,
			float stateTime,
			float currentHealth,
			float maxHealth,
			float currentExp,
			float nextLevelExp,
			int playerLevel,
			float dashCooldownTimer,
			float dayProgress
	) {
		batch.setProjectionMatrix(hudCamera.combined);
		float screenWidth = Gdx.graphics.getWidth();
		float screenHeight = Gdx.graphics.getHeight();

		final float PADDING = 30; // Увеличен с 20 до 30
		final float ICON_SIZE = 120; // Увеличен с 80 до 120
		final float BAR_WIDTH = 400; // Увеличен с 250 до 400
		final float BAR_HEIGHT = 45; // Увеличен с 28 до 45
		final float ELEMENT_SPACING = 15; // Интервал между элементами HUD
		final float BAR_Y_HP = screenHeight - PADDING - BAR_HEIGHT - 4;
		final float BAR_Y_EXP = screenHeight - PADDING - BAR_HEIGHT * 2 - 8 - ELEMENT_SPACING;
		final float BAR_X_START = PADDING + ICON_SIZE + 10;

		batch.begin();
		batch.draw(playerIcon, PADDING, screenHeight - PADDING - ICON_SIZE, ICON_SIZE, ICON_SIZE);
		String levelText = String.format("Lvl %d", playerLevel);
		layout.setText(font, levelText);
		final float ICON_CENTER_X = PADDING + ICON_SIZE / 2;
		final float LEVEL_TEXT_X = ICON_CENTER_X - layout.width / 2;
		final float LEVEL_TEXT_Y = screenHeight - PADDING - ICON_SIZE - 5;
		font.setColor(Color.WHITE);
		font.draw(batch, levelText, LEVEL_TEXT_X, LEVEL_TEXT_Y);
		batch.end();

		shapeRenderer.setProjectionMatrix(hudCamera.combined);
		shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
		shapeRenderer.setColor(0.2f, 0.2f, 0.2f, 0.8f);
		shapeRenderer.rect(BAR_X_START, BAR_Y_HP, BAR_WIDTH, BAR_HEIGHT);
		float hpWidth = (currentHealth / maxHealth) * BAR_WIDTH;
		shapeRenderer.setColor(0.8f, 0.1f, 0.1f, 1.0f);
		shapeRenderer.rect(BAR_X_START, BAR_Y_HP, hpWidth, BAR_HEIGHT);
		shapeRenderer.setColor(0.1f, 0.1f, 0.3f, 0.8f);
		shapeRenderer.rect(BAR_X_START, BAR_Y_EXP, BAR_WIDTH, BAR_HEIGHT);
		float expWidth = (currentExp / nextLevelExp) * BAR_WIDTH;
		shapeRenderer.setColor(0.9f, 0.7f, 0.1f, 1.0f);
		shapeRenderer.rect(BAR_X_START, BAR_Y_EXP, expWidth, BAR_HEIGHT);
		shapeRenderer.end();

		batch.begin();
		String hpText = String.format("HP: %.0f/%.0f", currentHealth, maxHealth);
		font.setColor(Color.WHITE);
		font.draw(batch, hpText, BAR_X_START + 5, BAR_Y_HP + BAR_HEIGHT - 3);
		String expText = String.format("EXP: %.0f/%.0f", currentExp, nextLevelExp);
		font.draw(batch, expText, BAR_X_START + 5, BAR_Y_EXP + BAR_HEIGHT - 3);
		String timeText = (dayProgress >= 0.25f && dayProgress <= 0.75f) ? "Day" : "Night";
		layout.setText(font, timeText);
		font.draw(batch, timeText, screenWidth - PADDING - layout.width - 200f, screenHeight - PADDING); // Сдвинуто левее
		batch.end();
		
		// Красивая полоска восстановления Dash CD
		final float DASH_CD_BAR_WIDTH = 350; // Увеличен с 200 до 350
		final float DASH_CD_BAR_HEIGHT = 40; // Увеличен с 24 до 40
		final float DASH_CD_BAR_X = screenWidth - PADDING - DASH_CD_BAR_WIDTH;
		final float DASH_CD_BAR_Y = screenHeight - PADDING - 80; // Увеличен отступ
		final float DASH_COOLDOWN_MAX = 0.6f; // Из Constants.DASH_COOLDOWN
		
		float dashCooldownProgress = Math.min(1.0f, Math.max(0, dashCooldownTimer / DASH_COOLDOWN_MAX));
		
		shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
		// Фон полоски
		shapeRenderer.setColor(0.15f, 0.15f, 0.15f, 0.9f);
		shapeRenderer.rect(DASH_CD_BAR_X, DASH_CD_BAR_Y, DASH_CD_BAR_WIDTH, DASH_CD_BAR_HEIGHT);
		
		// Полоска восстановления (градиент от красного к зеленому)
		if (dashCooldownProgress > 0) {
			float r = 0.8f - dashCooldownProgress * 0.6f; // От 0.8 до 0.2
			float g = 0.2f + dashCooldownProgress * 0.6f; // От 0.2 до 0.8
			shapeRenderer.setColor(r, g, 0.1f, 1.0f);
			shapeRenderer.rect(DASH_CD_BAR_X, DASH_CD_BAR_Y, DASH_CD_BAR_WIDTH * (1.0f - dashCooldownProgress), DASH_CD_BAR_HEIGHT);
		} else {
			// Dash готов - зеленая полоска
			shapeRenderer.setColor(0.2f, 0.8f, 0.2f, 1.0f);
			shapeRenderer.rect(DASH_CD_BAR_X, DASH_CD_BAR_Y, DASH_CD_BAR_WIDTH, DASH_CD_BAR_HEIGHT);
		}
		shapeRenderer.end();
		
		// Рамка полоски (рисуем несколько линий для эффекта толщины)
		shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
		shapeRenderer.setColor(0.5f, 0.5f, 0.5f, 1.0f);
		// Рисуем рамку несколько раз для эффекта толщины
		for (int i = 0; i < 2; i++) {
			float offset = i * 0.5f;
			shapeRenderer.rect(DASH_CD_BAR_X - 1 - offset, DASH_CD_BAR_Y - 1 - offset, 
				DASH_CD_BAR_WIDTH + 2 + offset * 2, DASH_CD_BAR_HEIGHT + 2 + offset * 2);
		}
		shapeRenderer.end();
		
		// Надпись "Dash" убрана по запросу пользователя
	}
}


