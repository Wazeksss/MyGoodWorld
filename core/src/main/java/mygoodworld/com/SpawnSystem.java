package mygoodworld.com;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.maps.tiled.TiledMap;

import static mygoodworld.com.Constants.PPM;

/**
 * Resolves player spawn positions based on current/previous maps and a map's spawn layer.
 */
public class SpawnSystem {

	public Vector2 resolveSpawn(TiledMap map, String currentMapName, String previousMapName) {
		Gdx.app.log("SpawnDebug", "Loading map: " + currentMapName + ", Previous map: " + previousMapName);
		float mapWidth = map.getProperties().get("width", Integer.class) * map.getProperties().get("tilewidth", Integer.class) / PPM;
		float mapHeight = map.getProperties().get("height", Integer.class) * map.getProperties().get("tileheight", Integer.class) / PPM;
		Vector2 defaultPos = new Vector2(mapWidth / 2f, mapHeight / 2f);
		String spawnObjectName = null;

		// Нормализуем имя карты (убираем расширение для сравнения)
		String currentMapBase = currentMapName.toLowerCase();
		if (currentMapBase.endsWith(".tmx")) {
			currentMapBase = currentMapBase.substring(0, currentMapBase.length() - 4);
		}

		// Первый запуск - спавн на hostels в зоне starton
		boolean isFirstLaunch = (previousMapName == null || previousMapName.equals("START"));
		boolean isHostelsMap = currentMapBase.equals("hostels") || currentMapName.toLowerCase().contains("hostel");
		
		if (isHostelsMap && isFirstLaunch) {
			// Объект называется starton (как видно на карте)
			spawnObjectName = "starton";
			Gdx.app.log("SpawnDebug", "First launch detected on hostels map, looking for spawn: starton");
		}
		// Телепорт с hostels на mapmidl2
		else if ((currentMapBase.equals("mapmidl2") || currentMapName.toLowerCase().contains("mapmidl2")) 
				&& previousMapName != null && previousMapName.toLowerCase().contains("hostel")) {
			// Объект называется stawnhost (с буквой 'w') как видно на карте
			spawnObjectName = "stawnhost";
			Gdx.app.log("SpawnDebug", "Teleport from hostels to mapmidl2, looking for spawn: stawnhost");
		}
		// Телепорт с mapmidl2 на hostels
		else if (isHostelsMap && previousMapName != null && previousMapName.toLowerCase().contains("mapmidl")) {
			spawnObjectName = "starttp"; // На карте объект называется starttp
		}
		// Телепорт с gildia на mapmidl2
		else if ((currentMapBase.equals("mapmidl2") || currentMapName.toLowerCase().contains("mapmidl2")) 
				&& previousMapName != null && previousMapName.toLowerCase().contains("gildia")) {
			spawnObjectName = "spawn"; // На карте объект называется просто "spawn" (строка 362 в mapmidl2.tmx)
			Gdx.app.log("SpawnDebug", "Teleport from gildia to mapmidl2, looking for spawn: spawn");
		}
		// Телепорт с market на mapmidl2
		else if ((currentMapBase.equals("mapmidl2") || currentMapName.toLowerCase().contains("mapmidl2")) 
				&& previousMapName != null && previousMapName.toLowerCase().contains("market")) {
			spawnObjectName = "spawnmarket"; // Нужно проверить точное имя на карте
			Gdx.app.log("SpawnDebug", "Teleport from market to mapmidl2, looking for spawn: spawnmarket");
		}
		// Телепорт с liftsea на mapmidl2 (через левую часть - tplesea) - ПРИОРИТЕТНАЯ ПРОВЕРКА
		// Проверяем и точное совпадение, и частичное (на случай разных форматов)
		else if ((currentMapBase.equals("mapmidl2") || currentMapName.toLowerCase().contains("mapmidl2")) 
				&& previousMapName != null 
				&& (previousMapName.toLowerCase().contains("liftsea") || previousMapName.equals("liftsea.tmx") || previousMapName.equals("liftsea"))) {
			// Когда возвращаемся с liftsea на mapmidl2 (через spawnleft), используем spawnright
			spawnObjectName = "spawnright";
			Gdx.app.log("SpawnDebug", "Teleport from liftsea to mapmidl2, looking for spawn: spawnright (previousMapName: " + previousMapName + ")");
		}
		// Телепорт с mapmidl2 на liftsea (через зону spawnright -> spawnleft) - ПРИОРИТЕТНАЯ ПРОВЕРКА
		else if ((currentMapBase.equals("liftsea") || currentMapName.toLowerCase().contains("liftsea")) 
				&& previousMapName != null 
				&& (previousMapName.toLowerCase().contains("mapmidl2") || previousMapName.equals("mapmidl2.tmx") || previousMapName.equals("mapmidl2"))) {
			// Когда идём с mapmidl2 на liftsea (с зоны spawnright), используем spawnleft на liftsea
			spawnObjectName = "spawnleft";
			Gdx.app.log("SpawnDebug", "Teleport from mapmidl2 to liftsea (spawnright -> spawnleft), looking for spawn: spawnleft (previousMapName: " + previousMapName + ")");
		}
		// Телепорт с полковником на liftsea (с других карт, не mapmidl2)
		else if ((currentMapBase.equals("liftsea") || currentMapName.toLowerCase().contains("liftsea")) 
				&& previousMapName != null && (previousMapName.toLowerCase().contains("hostel") || 
				   previousMapName.toLowerCase().contains("gildia"))) {
			spawnObjectName = "sphero"; // Игрок спавнится в клетке sphero
			Gdx.app.log("SpawnDebug", "Teleport to liftsea with colonel, looking for spawn: sphero");
		}
		// Старая логика для mapmidl2
		else if (currentMapName.equals("mapmidl2.tmx")) {
			if (previousMapName != null && previousMapName.equals("leftchorch.tmx")) {
				spawnObjectName = "spawnleft";
			} else if (previousMapName != null && previousMapName.equals("shipsroof.tmx")) {
				spawnObjectName = "spawndown";
			}
		} else if (previousMapName != null && previousMapName.equals("mapmidl2.tmx")) {
			if (currentMapName.equals("leftchorch.tmx")) {
				spawnObjectName = "spawnright";
			} else if (currentMapName.equals("liftsea.tmx")) {
				spawnObjectName = "spawnleft";
			} else if (currentMapName.equals("shipsroof.tmx")) {
				spawnObjectName = "spawnup";
			}
		}

		// Пробуем найти слой spawn или start (на карте hostels слой называется start)
		MapLayer spawnLayer = map.getLayers().get("spawn");
		if (spawnLayer == null) {
			spawnLayer = map.getLayers().get("start");
		}
		if (spawnLayer == null) {
			Gdx.app.log("SpawnDebug", "Neither 'spawn' nor 'start' layer found! Using default position.");
			return defaultPos;
		}

		// Логируем все объекты в слое для отладки
		String layerName = spawnLayer.getName();
		Gdx.app.log("SpawnDebug", "Found layer: " + layerName + ". Looking for object: " + spawnObjectName);
		for (MapObject object : spawnLayer.getObjects()) {
			String objName = object.getName();
			Gdx.app.log("SpawnDebug", "Found object in " + layerName + " layer: " + objName);
		}
		
		// Также проверяем группы объектов (если spawnhost находится внутри группы spawn)
		com.badlogic.gdx.maps.MapLayers allLayers = map.getLayers();
		for (int i = 0; i < allLayers.getCount(); i++) {
			MapLayer layer = allLayers.get(i);
			if (layer.getName() != null && layer.getName().toLowerCase().contains("spawn")) {
				Gdx.app.log("SpawnDebug", "Checking layer: " + layer.getName());
				for (MapObject object : layer.getObjects()) {
					String objName = object.getName();
					if (objName != null) {
						Gdx.app.log("SpawnDebug", "Found object in layer " + layer.getName() + ": " + objName);
					}
				}
			}
		}

		if (spawnObjectName == null) {
			Gdx.app.log("SpawnDebug", "No spawn object name determined, using default position.");
			return defaultPos;
		}

		// Ищем объект с нужным именем во всех слоях, содержащих "spawn"
		for (int i = 0; i < allLayers.getCount(); i++) {
			MapLayer layer = allLayers.get(i);
			if (layer.getName() != null && (layer.getName().toLowerCase().equals("spawn") || 
					layer.getName().toLowerCase().equals("start") || 
					layer.getName().toLowerCase().contains("spawn"))) {
				for (MapObject object : layer.getObjects()) {
					if (object instanceof RectangleMapObject) {
						String objName = object.getName();
						if (objName != null && objName.equals(spawnObjectName)) {
							Rectangle rect = ((RectangleMapObject) object).getRectangle();
							Vector2 spawnPos = new Vector2((rect.x + rect.width / 2) / PPM, (rect.y + rect.height / 2) / PPM);
							Gdx.app.log("SpawnDebug", "Found spawn object '" + spawnObjectName + "' in layer '" + layer.getName() + "' at: " + spawnPos);
							return spawnPos;
						}
					}
				}
			}
		}

		// Fallback для mapmidl2: пробуем варианты имени stawnhost
		if ((currentMapBase.equals("mapmidl2") || currentMapName.toLowerCase().contains("mapmidl2")) 
				&& spawnObjectName != null && spawnObjectName.equals("stawnhost")) {
			Gdx.app.log("SpawnDebug", "stawnhost not found exactly, trying variations and all spawn layers");
			String[] variations = {"stawnhost", "stawn_host", "stawnHost", "spawnhost", "spawn_host", "spawnHost", "spawnhostel", "spawn_hostel"};
			for (String varName : variations) {
				for (int i = 0; i < allLayers.getCount(); i++) {
					MapLayer layer = allLayers.get(i);
					if (layer.getName() != null && (layer.getName().toLowerCase().equals("spawn") || 
							layer.getName().toLowerCase().contains("spawn"))) {
						for (MapObject object : layer.getObjects()) {
							if (object instanceof RectangleMapObject) {
								String objName = object.getName();
								if (objName != null && objName.toLowerCase().equals(varName.toLowerCase())) {
									Rectangle rect = ((RectangleMapObject) object).getRectangle();
									Vector2 spawnPos = new Vector2((rect.x + rect.width / 2) / PPM, (rect.y + rect.height / 2) / PPM);
									Gdx.app.log("SpawnDebug", "Found spawn object variation '" + objName + "' in layer '" + layer.getName() + "' at: " + spawnPos);
									return spawnPos;
								}
							}
						}
					}
				}
			}
		}
		
		// Fallback для mapmidl2: пробуем варианты имени spawngildia
		if ((currentMapBase.equals("mapmidl2") || currentMapName.toLowerCase().contains("mapmidl2")) 
				&& spawnObjectName != null && spawnObjectName.equals("spawngildia")) {
			Gdx.app.log("SpawnDebug", "spawngildia not found exactly, trying variations");
			String[] variations = {"spawngildia", "spawn_gildia", "spawnGildia", "spawngild", "spawn_gild"};
			for (String varName : variations) {
				for (int i = 0; i < allLayers.getCount(); i++) {
					MapLayer layer = allLayers.get(i);
					if (layer.getName() != null && (layer.getName().toLowerCase().equals("spawn") || 
							layer.getName().toLowerCase().contains("spawn"))) {
						for (MapObject object : layer.getObjects()) {
							if (object instanceof RectangleMapObject) {
								String objName = object.getName();
								if (objName != null && objName.toLowerCase().equals(varName.toLowerCase())) {
									Rectangle rect = ((RectangleMapObject) object).getRectangle();
									Vector2 spawnPos = new Vector2((rect.x + rect.width / 2) / PPM, (rect.y + rect.height / 2) / PPM);
									Gdx.app.log("SpawnDebug", "Found spawn object variation '" + objName + "' in layer '" + layer.getName() + "' at: " + spawnPos);
									return spawnPos;
								}
							}
						}
					}
				}
			}
		}
		
		// Fallback для mapmidl2: пробуем варианты имени spawnmarket
		if ((currentMapBase.equals("mapmidl2") || currentMapName.toLowerCase().contains("mapmidl2")) 
				&& spawnObjectName != null && spawnObjectName.equals("spawnmarket")) {
			Gdx.app.log("SpawnDebug", "spawnmarket not found exactly, trying variations");
			String[] variations = {"spawnmarket", "spawn_market", "spawnMarket", "spawnmark", "spawn_mark"};
			for (String varName : variations) {
				for (int i = 0; i < allLayers.getCount(); i++) {
					MapLayer layer = allLayers.get(i);
					if (layer.getName() != null && (layer.getName().toLowerCase().equals("spawn") || 
							layer.getName().toLowerCase().contains("spawn"))) {
						for (MapObject object : layer.getObjects()) {
							if (object instanceof RectangleMapObject) {
								String objName = object.getName();
								if (objName != null && objName.toLowerCase().equals(varName.toLowerCase())) {
									Rectangle rect = ((RectangleMapObject) object).getRectangle();
									Vector2 spawnPos = new Vector2((rect.x + rect.width / 2) / PPM, (rect.y + rect.height / 2) / PPM);
									Gdx.app.log("SpawnDebug", "Found spawn object variation '" + objName + "' in layer '" + layer.getName() + "' at: " + spawnPos);
									return spawnPos;
								}
							}
						}
					}
				}
			}
		}

		// Fallback: если на карте hostels при первом запуске не найден starton, 
		// пробуем найти объект с похожим именем или любой объект в слое start
		if (isHostelsMap && isFirstLaunch && spawnObjectName != null) {
			Gdx.app.log("SpawnDebug", "starton not found exactly, trying variations");
			String[] variations = {"starton", "start_on", "startOn", "start", "spawnstart", "spawn_start"};
			for (String varName : variations) {
				for (MapObject object : spawnLayer.getObjects()) {
					if (object instanceof RectangleMapObject) {
						String objName = object.getName();
						if (objName != null && objName.toLowerCase().equals(varName.toLowerCase())) {
							Rectangle rect = ((RectangleMapObject) object).getRectangle();
							Vector2 spawnPos = new Vector2((rect.x + rect.width / 2) / PPM, (rect.y + rect.height / 2) / PPM);
							Gdx.app.log("SpawnDebug", "Found spawn object variation '" + objName + "' at: " + spawnPos);
							return spawnPos;
						}
					}
				}
			}
			
			// Последний fallback: берем первый объект в слое start
			Gdx.app.log("SpawnDebug", "No matching spawn object found, using first object in start layer");
			for (MapObject object : spawnLayer.getObjects()) {
				if (object instanceof RectangleMapObject) {
					Rectangle rect = ((RectangleMapObject) object).getRectangle();
					Vector2 spawnPos = new Vector2((rect.x + rect.width / 2) / PPM, (rect.y + rect.height / 2) / PPM);
					Gdx.app.log("SpawnDebug", "Using fallback spawn object '" + object.getName() + "' at: " + spawnPos);
					return spawnPos;
				}
			}
		}

		Gdx.app.log("SpawnDebug", "Spawn object '" + spawnObjectName + "' not found, using default position: " + defaultPos);
		return defaultPos;
	}
}


