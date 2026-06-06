package mygoodworld.com;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Interpolation;

public class TransitionOverlayRenderer {
	public static void render(OrthographicCamera hudCamera, ShapeRenderer shapeRenderer, float transitionTimer, float transitionDuration, boolean fadeOut) {
		shapeRenderer.setProjectionMatrix(hudCamera.combined);
		Gdx.gl.glEnable(GL20.GL_BLEND);
		Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

		float alpha;
		if (fadeOut) {
			alpha = Interpolation.linear.apply(0f, 1f, 1f - transitionTimer / transitionDuration);
		} else {
			alpha = Interpolation.linear.apply(0f, 1f, transitionTimer / transitionDuration);
		}

		if (!fadeOut && alpha <= 0.001f) {
			Gdx.gl.glDisable(GL20.GL_BLEND);
			return;
		}

		try {
			shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
			shapeRenderer.setColor(0, 0, 0, alpha);
			shapeRenderer.rect(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
		} finally {
			if (shapeRenderer.isDrawing()) shapeRenderer.end();
		}
		Gdx.gl.glDisable(GL20.GL_BLEND);
	}
}


