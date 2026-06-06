package mygoodworld.com;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;

import java.util.HashMap;

import static mygoodworld.com.Constants.*;

public class AnimationLoader {

	public static HashMap<String, Animation<TextureRegion>> load(java.util.function.BiFunction<String, Color, Texture> textureLoader, float ppm, float playerScale, float[] outSize) {
		HashMap<String, Animation<TextureRegion>> animations = new HashMap<>();
		Texture idleSheetDown1 = textureLoader.apply(TEXTURE_IDLE_DOWN_1, Color.RED);
		Texture idleSheetDown2 = textureLoader.apply(TEXTURE_IDLE_DOWN_2, Color.RED);
		Texture idleSheetUp1 = textureLoader.apply(TEXTURE_IDLE_UP_1, Color.BLUE);
		Texture idleSheetUp2 = textureLoader.apply(TEXTURE_IDLE_UP_2, Color.BLUE);
		Texture idleSheetLeft1 = textureLoader.apply(TEXTURE_IDLE_LEFT_1, Color.GREEN);
		Texture idleSheetLeft2 = textureLoader.apply(TEXTURE_IDLE_LEFT_2, Color.GREEN);
		Texture idleSheetRight1 = textureLoader.apply(TEXTURE_IDLE_RIGHT_1, Color.YELLOW);
		Texture idleSheetRight2 = textureLoader.apply(TEXTURE_IDLE_RIGHT_2, Color.YELLOW);

		Array<TextureRegion> idleDownFrames = new Array<>();
		idleDownFrames.add(new TextureRegion(idleSheetDown1));
		idleDownFrames.add(new TextureRegion(idleSheetDown2));
		Animation<TextureRegion> idleDown = new Animation<>(IDLE_FRAME_DURATION, idleDownFrames, Animation.PlayMode.LOOP);

		Array<TextureRegion> idleUpFrames = new Array<>();
		idleUpFrames.add(new TextureRegion(idleSheetUp1));
		idleUpFrames.add(new TextureRegion(idleSheetUp2));
		Animation<TextureRegion> idleUp = new Animation<>(IDLE_FRAME_DURATION, idleUpFrames, Animation.PlayMode.LOOP);

		Array<TextureRegion> idleRightFrames = new Array<>();
		idleRightFrames.add(new TextureRegion(idleSheetRight1));
		idleRightFrames.add(new TextureRegion(idleSheetRight2));
		Animation<TextureRegion> idleRight = new Animation<>(IDLE_FRAME_DURATION, idleRightFrames, Animation.PlayMode.LOOP);

		Array<TextureRegion> idleLeftFrames = new Array<>();
		idleLeftFrames.add(new TextureRegion(idleSheetLeft1));
		idleLeftFrames.add(new TextureRegion(idleSheetLeft2));
		Animation<TextureRegion> idleLeft = new Animation<>(IDLE_FRAME_DURATION, idleLeftFrames, Animation.PlayMode.LOOP);

		if (outSize != null && outSize.length >= 2 && outSize[0] == 0 && outSize[1] == 0) {
			outSize[0] = (idleDownFrames.get(0).getRegionWidth() / ppm) * playerScale;
			outSize[1] = (idleDownFrames.get(0).getRegionHeight() / ppm) * playerScale;
		}

		putAll(animations, "IDLE", idleDown, idleUp, idleRight, idleLeft);
		putAll(animations, "WALK", idleDown, idleUp, idleRight, idleLeft);
		putAll(animations, "ATTACK", idleDown, idleUp, idleRight, idleLeft);
		putAll(animations, "DASH", idleDown, idleUp, idleRight, idleLeft);
		return animations;
	}

	private static void putAll(HashMap<String, Animation<TextureRegion>> map, String action,
			Animation<TextureRegion> down, Animation<TextureRegion> up, Animation<TextureRegion> right, Animation<TextureRegion> left) {
		map.put(action + GameScreen.Direction.DOWN.name(), down);
		map.put(action + GameScreen.Direction.UP.name(), up);
		map.put(action + GameScreen.Direction.RIGHT.name(), right);
		map.put(action + GameScreen.Direction.LEFT.name(), left);
	}
}


