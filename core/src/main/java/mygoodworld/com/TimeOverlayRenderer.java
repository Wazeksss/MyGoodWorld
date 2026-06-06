package mygoodworld.com;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Interpolation;

/**
 * Renders the day/night time overlay based on dayProgress.
 */
public class TimeOverlayRenderer {

	public static void render(OrthographicCamera hudCamera, ShapeRenderer shapeRenderer, float dayProgress, float transitionThreshold) {
		shapeRenderer.setProjectionMatrix(hudCamera.combined);

		float darkness;
		if (dayProgress < transitionThreshold) {
			darkness = Interpolation.pow2In.apply(1.0f, 0.0f, dayProgress / transitionThreshold);
		} else {
			darkness = Interpolation.pow2Out.apply(0.0f, 1.0f, (dayProgress - transitionThreshold) / transitionThreshold);
		}

		float maxDarkness = 0.7f;
		float alpha = darkness * maxDarkness;
		if (alpha <= 0.001f) return;

		Gdx.gl.glEnable(GL20.GL_BLEND);
		Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

		if (shapeRenderer.isDrawing()) {
			shapeRenderer.end();
		}
		try {
			shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
			shapeRenderer.setColor(0, 0, 0, alpha);
			shapeRenderer.rect(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
		} finally {
			if (shapeRenderer.isDrawing()) {
				shapeRenderer.end();
			}
		}

		Gdx.gl.glDisable(GL20.GL_BLEND);
	}
}


