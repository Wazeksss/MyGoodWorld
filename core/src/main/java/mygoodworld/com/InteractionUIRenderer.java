package mygoodworld.com;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

public class InteractionUIRenderer {
	public static void renderPressE(OrthographicCamera hudCamera, ShapeRenderer shapeRenderer, SpriteBatch batch, BitmapFont font, GlyphLayout layout) {
		renderText(hudCamera, shapeRenderer, batch, font, layout, "Press E", Color.YELLOW);
	}
	
	public static void renderText(OrthographicCamera hudCamera, ShapeRenderer shapeRenderer, SpriteBatch batch, BitmapFont font, GlyphLayout layout, String text, Color color) {
		hudCamera.update();
		
		// Не меняем масштаб - используем базовый размер шрифта
		layout.setText(font, text);
		
		float padding = 15f;
		float x = (Gdx.graphics.getWidth() - layout.width) / 2;
		float y = Gdx.graphics.getHeight() * 0.8f;
		
		// Ограничиваем позицию, чтобы текст не выходил за границы
		x = Math.max(padding, Math.min(x, Gdx.graphics.getWidth() - layout.width - padding));

		shapeRenderer.setProjectionMatrix(hudCamera.combined);
		Gdx.gl.glEnable(GL20.GL_BLEND);
		Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
		try {
			shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
			shapeRenderer.setColor(0, 0, 0, 0.8f);
			shapeRenderer.rect(x - padding, y - layout.height - padding, layout.width + padding * 2, layout.height + padding * 2);
		} finally {
			if (shapeRenderer.isDrawing()) shapeRenderer.end();
		}
		Gdx.gl.glDisable(GL20.GL_BLEND);

		batch.setProjectionMatrix(hudCamera.combined);
		batch.begin();
		font.setColor(color);
		font.draw(batch, text, x, y);
		font.setColor(Color.WHITE);
		batch.end();
	}
}


