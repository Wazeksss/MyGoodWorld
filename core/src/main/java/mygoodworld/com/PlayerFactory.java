package mygoodworld.com;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.Body;
import com.badlogic.gdx.physics.box2d.BodyDef;
import com.badlogic.gdx.physics.box2d.FixtureDef;
import com.badlogic.gdx.physics.box2d.PolygonShape;
import com.badlogic.gdx.physics.box2d.World;

import static mygoodworld.com.Constants.PLAYER_COLLISION_HEIGHT;
import static mygoodworld.com.Constants.PLAYER_COLLISION_WIDTH;
import static mygoodworld.com.Constants.PLAYER_COLLISION_Y_OFFSET;
import static mygoodworld.com.Constants.PLAYER_CATEGORY;
import static mygoodworld.com.Constants.PLAYER_MASK;

public class PlayerFactory {

	public static Body create(World world, Vector2 spawnPos) {
		BodyDef bodyDef = new BodyDef();
		bodyDef.type = BodyDef.BodyType.DynamicBody;
		bodyDef.position.set(spawnPos);
		bodyDef.fixedRotation = true;

		Body body = world.createBody(bodyDef);

		PolygonShape shape = new PolygonShape();
		shape.setAsBox(
			PLAYER_COLLISION_WIDTH / 2f,
			PLAYER_COLLISION_HEIGHT / 2f,
			new Vector2(0, PLAYER_COLLISION_Y_OFFSET),
			0
		);
		FixtureDef fixtureDef = new FixtureDef();
		fixtureDef.shape = shape;
		fixtureDef.density = 1.0f;
		fixtureDef.friction = 0.0f;
		fixtureDef.restitution = 0.0f;
		fixtureDef.filter.categoryBits = PLAYER_CATEGORY;
		fixtureDef.filter.maskBits = PLAYER_MASK;

		body.createFixture(fixtureDef);
		shape.dispose();
		return body;
	}
}


