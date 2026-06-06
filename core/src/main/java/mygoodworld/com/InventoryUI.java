package mygoodworld.com;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

public class InventoryUI {

	public static void render(
			OrthographicCamera hudCamera,
			SpriteBatch batch,
			ShapeRenderer shapeRenderer,
			BitmapFont font,
			Inventory inventory,
			Texture background,
			Texture slotTexture,
			Texture lockTexture,
			Texture itemPlaceholderTexture
	) {
		Gdx.gl.glEnable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
		Gdx.gl.glBlendFunc(com.badlogic.gdx.graphics.GL20.GL_SRC_ALPHA, com.badlogic.gdx.graphics.GL20.GL_ONE_MINUS_SRC_ALPHA);

		float screenWidth = Gdx.graphics.getWidth();
		float screenHeight = Gdx.graphics.getHeight();

		float invWidth = Math.min(screenWidth * 0.9f, 720f);
		float invHeight = Math.min(screenHeight * 0.85f, 480f);
		float invX = (screenWidth - invWidth) / 2;
		float invY = (screenHeight - invHeight) / 2;

		float PADDING = 20;
		float SLOT_PADDING = Math.max(6f, invWidth * 0.01f);
		float EQUIP_SLOT_SIZE = Math.max(56f, invWidth * 0.09f);
		float EQUIP_SECTION_WIDTH = EQUIP_SLOT_SIZE + PADDING;

		// Рисуем красивый фон с градиентом и тенью
		shapeRenderer.setProjectionMatrix(hudCamera.combined);
		shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
		
		// Тень
		shapeRenderer.setColor(0, 0, 0, 0.5f);
		shapeRenderer.rect(invX + 5, invY - 5, invWidth, invHeight);
		
		// Основной фон с градиентом (темно-коричневый)
		shapeRenderer.setColor(0.15f, 0.12f, 0.1f, 0.98f);
		shapeRenderer.rect(invX, invY, invWidth, invHeight);
		
		// Верхняя полоса (золотистая)
		shapeRenderer.setColor(0.4f, 0.3f, 0.15f, 1f);
		shapeRenderer.rect(invX, invY + invHeight - 50, invWidth, 50);
		
		// Нижняя полоса (темная)
		shapeRenderer.setColor(0.1f, 0.08f, 0.06f, 1f);
		shapeRenderer.rect(invX, invY, invWidth, 40);
		
		shapeRenderer.end();

		// Рамка (рисуем несколько линий для эффекта толстой рамки)
		shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
		shapeRenderer.setColor(0.6f, 0.5f, 0.3f, 1f);
		// Рисуем рамку несколько раз для эффекта толщины
		for (int i = 0; i < 3; i++) {
			float offset = i * 0.5f;
			shapeRenderer.rect(invX - offset, invY - offset, invWidth + offset * 2, invHeight + offset * 2);
		}
		shapeRenderer.end();

		batch.setProjectionMatrix(hudCamera.combined);
		batch.begin();
		
		// Заголовок с тенью - используем базовый размер как в диалоговом окне
		// Не меняем масштаб - используем базовый размер шрифта
		String title = "INVENTORY";
		// Тень текста
		font.setColor(0, 0, 0, 0.8f);
		font.draw(batch, title, invX + PADDING + 2, invY + invHeight - PADDING - 2);
		// Основной текст
		font.setColor(0.9f, 0.8f, 0.5f, 1f);
		font.draw(batch, title, invX + PADDING, invY + invHeight - PADDING);
		font.setColor(Color.WHITE);

		float equipX = invX + PADDING;
		float equipYStart = invY + invHeight - PADDING * 4 - EQUIP_SLOT_SIZE * 3;

		// Секция экипировки с подписями
		font.setColor(0.7f, 0.7f, 0.7f, 1f);
		font.draw(batch, "EQUIPMENT", equipX, equipYStart + EQUIP_SLOT_SIZE * 3 + 20);
		font.setColor(Color.WHITE);

		// Красивые слоты экипировки с градиентом
		for (int i = 0; i < 3; i++) {
			float slotY = equipYStart + (2 - i) * (EQUIP_SLOT_SIZE + SLOT_PADDING);
			
			// Фон слота с градиентом
			shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
			shapeRenderer.setColor(0.25f, 0.22f, 0.18f, 1f);
			shapeRenderer.rect(equipX - 2, slotY - 2, EQUIP_SLOT_SIZE + 4, EQUIP_SLOT_SIZE + 4);
			shapeRenderer.setColor(0.35f, 0.32f, 0.28f, 1f);
			shapeRenderer.rect(equipX, slotY, EQUIP_SLOT_SIZE, EQUIP_SLOT_SIZE);
			shapeRenderer.end();
			
			// Рамка слота (рисуем несколько линий для эффекта толщины)
			shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
			shapeRenderer.setColor(0.5f, 0.4f, 0.3f, 1f);
			// Рисуем рамку несколько раз для эффекта толщины
			for (int j = 0; j < 2; j++) {
				float offset = j * 0.3f;
				shapeRenderer.rect(equipX - offset, slotY - offset, EQUIP_SLOT_SIZE + offset * 2, EQUIP_SLOT_SIZE + offset * 2);
			}
			shapeRenderer.end();
			
			batch.draw(slotTexture, equipX, slotY, EQUIP_SLOT_SIZE, EQUIP_SLOT_SIZE);
		}

		float storageX = invX + EQUIP_SECTION_WIDTH + PADDING;
		float colsAvailableWidth = invWidth - (EQUIP_SECTION_WIDTH + PADDING * 3);
		int cols = Math.max(6, Math.min(12, (int)(colsAvailableWidth / (64f + SLOT_PADDING))));
		float gridWidth = cols * (64f + SLOT_PADDING) - SLOT_PADDING;
		float storageYStart = invY + invHeight - PADDING * 4 - 64f;
		float currentX;
		float currentY = storageYStart;

		// Подпись для хранилища
		font.setColor(0.7f, 0.7f, 0.7f, 1f);
		font.draw(batch, "STORAGE", storageX, storageYStart + 80);
		font.setColor(Color.WHITE);

		int unlockedSlots = inventory.getUnlockedSlots();
		int totalSlots = inventory.getMaxSlots();

		// Красивые слоты хранилища
		for (int i = 0; i < totalSlots; i++) {
			boolean isLocked = i >= unlockedSlots;
			int col = i % cols;
			int row = i / cols;
			currentX = storageX + (gridWidth - (cols * (64f + SLOT_PADDING) - SLOT_PADDING)) / 2 + col * (64f + SLOT_PADDING);
			currentY = storageYStart - row * (64f + SLOT_PADDING);
			
			// Фон слота
			shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
			if (isLocked) {
				shapeRenderer.setColor(0.15f, 0.1f, 0.1f, 1f);
			} else {
				shapeRenderer.setColor(0.25f, 0.22f, 0.18f, 1f);
			}
			shapeRenderer.rect(currentX - 2, currentY - 2, 68f, 68f);
			shapeRenderer.end();
			
			// Рамка слота (рисуем несколько линий для эффекта толщины)
			shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
			if (isLocked) {
				shapeRenderer.setColor(0.4f, 0.2f, 0.2f, 1f);
			} else {
				shapeRenderer.setColor(0.5f, 0.4f, 0.3f, 1f);
			}
			// Рисуем рамку несколько раз для эффекта толщины
			for (int j = 0; j < 2; j++) {
				float offset = j * 0.3f;
				shapeRenderer.rect(currentX - offset, currentY - offset, 64f + offset * 2, 64f + offset * 2);
			}
			shapeRenderer.end();
			
			batch.draw(slotTexture, currentX, currentY, 64f, 64f);
			Item item = inventory.getStorage().get(i);
			if (item != null) {
				// Подсветка предмета
				shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
				shapeRenderer.setColor(0.3f, 0.5f, 0.8f, 0.3f);
				shapeRenderer.rect(currentX, currentY, 64f, 64f);
				shapeRenderer.end();
				batch.draw(itemPlaceholderTexture, currentX, currentY, 64f, 64f);
			}
			if (isLocked) {
				batch.draw(lockTexture, currentX, currentY, 64f, 64f);
			}
		}

		// Информация о рюкзаке в красивом стиле
		String backpackText = String.format("Backpack Level: %d / 3", inventory.getBackpackLevel());
		font.setColor(0.8f, 0.7f, 0.4f, 1f);
		font.draw(batch, backpackText, invX + PADDING, invY + PADDING * 2 + 15);
		font.setColor(0.6f, 0.6f, 0.6f, 1f);
		font.draw(batch, "Press 'U' to upgrade", invX + PADDING, invY + PADDING * 2);
		font.setColor(Color.WHITE);

		batch.end();
		Gdx.gl.glDisable(com.badlogic.gdx.graphics.GL20.GL_BLEND);
	}
}


