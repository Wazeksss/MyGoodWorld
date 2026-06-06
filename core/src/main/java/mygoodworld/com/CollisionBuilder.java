package mygoodworld.com;

import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.Body;
import com.badlogic.gdx.physics.box2d.BodyDef;
import com.badlogic.gdx.physics.box2d.FixtureDef;
import com.badlogic.gdx.physics.box2d.PolygonShape;
import com.badlogic.gdx.physics.box2d.World;

import static mygoodworld.com.Constants.PPM;
import static mygoodworld.com.Constants.PLAYER_CATEGORY;
import static mygoodworld.com.Constants.WALL_CATEGORY;
import static mygoodworld.com.Constants.WALL_MASK;
import static mygoodworld.com.Constants.WALL_S_CATEGORY;

public class CollisionBuilder {

	public static void build(World world, TiledMap map) {
		MapLayer layer = map.getLayers().get("collision");
		if (layer == null) return;
		for (MapObject object : layer.getObjects()) {
			if (object instanceof RectangleMapObject) {
				Rectangle rect = ((RectangleMapObject) object).getRectangle();
				String objName = object.getName();
				
				BodyDef bodyDef = new BodyDef();
				bodyDef.type = BodyDef.BodyType.StaticBody;
				bodyDef.position.set(new Vector2((rect.x + rect.width / 2) / PPM, (rect.y + rect.height / 2) / PPM));
				Body body = world.createBody(bodyDef);
				PolygonShape shape = new PolygonShape();
				shape.setAsBox(rect.width / 2 / PPM, rect.height / 2 / PPM);
				
				// Если объект называется "s", он должен коллизировать с игроком, но не с рыбой
				// Рыба имеет categoryBits 0x0004 и maskBits 0x0001 (игрок)
				// Стены "s" имеют categoryBits WALL_S_CATEGORY (0x0008) и maskBits 0x0001 (игрок)
				// Игрок имеет PLAYER_MASK, который включает WALL_S_CATEGORY, поэтому коллизия работает
				if (objName != null && objName.equals("s")) {
					FixtureDef fixtureDef = new FixtureDef();
					fixtureDef.shape = shape;
					fixtureDef.filter.categoryBits = WALL_S_CATEGORY; // Особая категория для стен "s"
					fixtureDef.filter.maskBits = PLAYER_CATEGORY; // Коллизия только с игроком (рыба не коллидирует, т.к. её maskBits не включает WALL_S_CATEGORY)
					body.createFixture(fixtureDef);
				} else {
					// Обычные стены коллизируют с игроком
					FixtureDef fixtureDef = new FixtureDef();
					fixtureDef.shape = shape;
					fixtureDef.filter.categoryBits = WALL_CATEGORY;
					fixtureDef.filter.maskBits = WALL_MASK;
					body.createFixture(fixtureDef);
				}
				
				shape.dispose();
			}
		}
	}
}


