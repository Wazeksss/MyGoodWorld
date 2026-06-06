package mygoodworld.com;

import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapLayers;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.utils.Array;

import static mygoodworld.com.Constants.PPM;

/**
 * Loads and manages teleport zones from a tiled map and helps resolve
 * which target map should be triggered when a player enters a zone.
 */
public class TeleportSystem {

	public static class TeleportZone {
		public final Rectangle bounds; // in world meters
		public final String targetMap;
		public TeleportZone(Rectangle bounds, String targetMap) {
			this.bounds = bounds;
			this.targetMap = targetMap;
		}
	}

	private final Array<TeleportZone> zones = new Array<>();

	public TeleportSystem() {}

	public void loadFromMap(TiledMap map) {
		zones.clear();
		String[] tpLayers = {"tpleft", "tpright", "tpdownone", "tpdowntwo", "tple", "tplesea", "tpback", "tprg"};
		MapLayers layers = map.getLayers();
		for (String layerName : tpLayers) {
			MapLayer layer = layers.get(layerName);
			if (layer == null) continue;

			String targetMap;
			if (layerName.equals("tple") || layerName.equals("tplesea") || layerName.equals("tpback") || layerName.equals("tprg")) {
				targetMap = "mapmidl2.tmx";
			} else if (layerName.equals("tpleft")) {
				targetMap = "liftsea.tmx";
			} else if (layerName.equals("tpright")) {
				targetMap = "leftchorch.tmx";
			} else if (layerName.equals("tpdownone") || layerName.equals("tpdowntwo")) {
				targetMap = "shipsroof.tmx";
			} else {
				continue;
			}

			for (MapObject object : layer.getObjects()) {
				if (object instanceof RectangleMapObject) {
					Rectangle rect = ((RectangleMapObject) object).getRectangle();
					Rectangle worldRect = new Rectangle(rect.x / PPM, rect.y / PPM, rect.width / PPM, rect.height / PPM);
					zones.add(new TeleportZone(worldRect, targetMap));
				}
			}
		}
	}

	/** Returns the target map if the position is inside any zone, otherwise null. */
	public String getTargetIfInside(Vector2 playerCenter) {
		for (TeleportZone z : zones) {
			if (z.bounds.contains(playerCenter)) {
				return z.targetMap;
			}
		}
		return null;
	}

	public Array<TeleportZone> getZones() {
		return zones;
	}
}


