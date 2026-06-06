package mygoodworld.com;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.Body;
import com.badlogic.gdx.physics.box2d.World;
import com.badlogic.gdx.utils.Array;

import java.util.ArrayList;

import static mygoodworld.com.Constants.PPM;

/**
 * Encapsulates combat-related logic: trigger zone, zombie spawns/updates, and damage checks.
 */
public class CombatSystem {

	public static class DamageResult {
		public boolean hitZombie = false; // Флаг, указывающий что в этом кадре был нанесен удар по зомби
		public float hpDelta; // negative when taking damage, positive when heal
		public Vector2 knockback; // may be null
	}

	private final World world;
	private final String currentMapFileName;
	private final ArrayList<Zombie> zombies = new ArrayList<>();
	
	// Метод для проверки, все ли зомби убиты
	public boolean areAllZombiesKilled() {
		return zombies.isEmpty();
	}
	
	// Метод для получения количества зомби
	public int getZombieCount() {
		return zombies.size();
	}
	private Rectangle scriptTriggerZone; // in pixels, per original map
	private final ArrayList<Vector2> zombieSpawnPoints = new ArrayList<>(); // meters
	private Vector2 respawnPoint; // meters
	private boolean triggerEntered = false;
	private boolean combatStarted = false;
	private int frameCounter = 0;
	private Array<Vector2> killedZombiesThisFrame = new Array<>(); // Позиции убитых зомби в этом кадре

	public CombatSystem(World world, String currentMapFileName) {
		this.world = world;
		this.currentMapFileName = currentMapFileName;
	}

	public void loadFromMap(TiledMap map) {
		zombieSpawnPoints.clear();
		scriptTriggerZone = null;
		respawnPoint = null;
		if (!"leftchorch.tmx".equals(currentMapFileName)) {
			return;
		}
		MapLayer triggerLayer = map.getLayers().get("triggers");
		if (triggerLayer != null) {
			for (MapObject object : triggerLayer.getObjects()) {
				if (object instanceof RectangleMapObject && "start".equals(object.getName())) {
					Rectangle rect = ((RectangleMapObject) object).getRectangle();
					scriptTriggerZone = rect; // keep pixels to match original logic
					respawnPoint = new Vector2((rect.x + rect.width / 2) / PPM, (rect.y + rect.height / 2) / PPM);
					break;
				}
			}
		}
		MapLayer mobsLayer = map.getLayers().get("mobs");
		if (mobsLayer != null) {
			for (MapObject object : mobsLayer.getObjects()) {
				if (object instanceof RectangleMapObject) {
					String objectName = object.getName();
					// Загружаем все объекты, которые содержат "zombie_spawn" в имени
					if (objectName != null && objectName.toLowerCase().contains("zombie_spawn")) {
						Rectangle rect = ((RectangleMapObject) object).getRectangle();
						Vector2 pos = new Vector2((rect.x + rect.width / 2) / PPM, (rect.y + rect.height / 2) / PPM);
						zombieSpawnPoints.add(pos);
						Gdx.app.log("CombatSystem", "Loaded zombie spawn point: " + objectName + " at " + pos);
					}
				}
			}
			Gdx.app.log("CombatSystem", "Total zombie spawn points loaded: " + zombieSpawnPoints.size());
		} else {
			Gdx.app.log("CombatSystem", "Mobs layer not found!");
		}
	}

	public void updateFrameCounter(int frameCounter) {
		this.frameCounter = frameCounter;
	}

	public void updateTriggerState(Body playerBody) {
		if ("leftchorch.tmx".equals(currentMapFileName) && scriptTriggerZone != null && !combatStarted) {
			float pX = playerBody.getPosition().x * PPM;
			float pY = playerBody.getPosition().y * PPM;
			boolean was = triggerEntered;
			triggerEntered = scriptTriggerZone.contains(pX, pY);
			if (triggerEntered && !was) {
				Gdx.app.log("GameScreen", "Player entered trigger zone at: " + pX + ", " + pY);
			} else if (!triggerEntered && was) {
				Gdx.app.log("GameScreen", "Player left trigger zone at: " + pX + ", " + pY);
			}
			if (frameCounter % 60 == 0) {
				Gdx.app.log("GameScreen", "Player pos: " + pX + ", " + pY + ", in trigger: " + triggerEntered);
			}
		} else {
			triggerEntered = false;
		}
	}

	public void startCombat(Vector2 fallbackSpawnNearPlayer) {
		if (combatStarted) return;
		combatStarted = true;
		triggerEntered = false;
		Gdx.app.log("Combat", "Combat started! Available spawn points: " + zombieSpawnPoints.size());
		if (!zombieSpawnPoints.isEmpty()) {
			for (Vector2 sp : zombieSpawnPoints) {
				Gdx.app.log("Combat", "Spawning zombie at point: " + sp);
				zombies.add(new Zombie(world, sp.cpy()));
			}
			Gdx.app.log("Combat", "Total zombies spawned: " + zombies.size());
		} else {
			Vector2 spawnPos = fallbackSpawnNearPlayer != null ? fallbackSpawnNearPlayer : new Vector2(0, 0);
			Gdx.app.log("Combat", "No spawn points found! Spawning single zombie at position: " + spawnPos);
			zombies.add(new Zombie(world, spawnPos));
		}
	}

	public DamageResult update(float delta, Body playerBody, boolean playerIsAttacking, float attackTimer, float attackDuration, Vector2 attackDirection, float playerDamage, float playerKnockbackStrength) {
		return update(delta, playerBody, playerIsAttacking, attackTimer, attackDuration, attackDirection, playerDamage, playerKnockbackStrength, false);
	}
	
	public DamageResult update(float delta, Body playerBody, boolean playerIsAttacking, float attackTimer, float attackDuration, Vector2 attackDirection, float playerDamage, float playerKnockbackStrength, boolean playerIsDashing) {
		DamageResult res = new DamageResult();
		res.hpDelta = 0;
		res.knockback = null;
		if (!combatStarted) {
			// НЕ очищаем killedZombiesThisFrame здесь - он будет очищен после обработки в GameScreen
			// Но если бой не начат, то зомби не могут быть убиты
			return res;
		}

		Vector2 playerPos = playerBody.getPosition();
		Array<Body> bodiesToDestroy = new Array<>();
		// НЕ очищаем killedZombiesThisFrame здесь - он будет очищен после обработки в GameScreen

		for (Zombie zombie : zombies) {
			zombie.update(delta, playerPos);
			if (zombie.getCurrentState() == Zombie.State.DEAD) {
				// Сохраняем позицию убитого зомби перед удалением
				Vector2 zombiePos = zombie.getBody().getPosition().cpy();
				// Проверяем, что позиция еще не добавлена (избегаем дубликатов)
				boolean alreadyAdded = false;
				for (Vector2 existing : killedZombiesThisFrame) {
					if (existing.dst2(zombiePos) < 0.01f) { // Очень близкие позиции считаются одинаковыми
						alreadyAdded = true;
						break;
					}
				}
				if (!alreadyAdded) {
					killedZombiesThisFrame.add(zombiePos);
					Gdx.app.log("CombatSystem", "Zombie killed at position: " + zombiePos + ", total killed this frame: " + killedZombiesThisFrame.size);
				}
				bodiesToDestroy.add(zombie.getBody());
			}
			if (frameCounter % 60 == 0) {
				Vector2 zp = zombie.getBody().getPosition();
				float distance = zp.dst(playerPos);
				Gdx.app.log("Combat", "Zombie at " + zp + ", distance to player: " + distance + ", state: " + zombie.getCurrentState());
			}
			boolean canAttack = zombie.checkAndApplyAttack(playerPos);
			boolean inRange = isPlayerInZombieAttackRange(zombie, playerPos);
			if (frameCounter % 60 == 0) {
				Gdx.app.log("Combat", "Zombie can attack: " + canAttack + ", in range: " + inRange);
			}
			// Не наносим урон во время деша (иммунитет)
			if (canAttack && inRange && !playerIsDashing) {
				res.hpDelta -= zombie.getDamage();
				Vector2 knockDir = playerPos.cpy().sub(zombie.getBody().getPosition()).nor();
				res.knockback = knockDir.scl(playerKnockbackStrength);
			}
		}

		if (playerIsAttacking) {
			float attackAngleRad = attackDirection.angleRad();
			float attackRange = 1.15f; // Чуть увеличена дальность атаки
			for (Zombie zombie : zombies) {
				if (isZombieInAttackRange(zombie, playerPos, attackAngleRad, attackRange)) {
					if (attackTimer > attackDuration * 0.5f && attackTimer < attackDuration * 0.7f) {
						Gdx.app.log("CombatSystem", "Player hit zombie! Damage: " + playerDamage + ", Timer: " + attackTimer);
						zombie.takeDamage(playerDamage);
						zombie.applyKnockback(playerPos, Constants.ZOMBIE_KNOCKBACK_STRENGTH);
						res.hitZombie = true; // Отмечаем, что был нанесен удар
					}
				}
			}
		}

		// Удаляем тела зомби сразу после смерти, чтобы они не блокировали проход
		for (Body b : bodiesToDestroy) {
			// Убеждаемся, что тело удаляется полностью
			if (b != null && b.getWorld() != null) {
				world.destroyBody(b);
			}
		}
		zombies.removeIf(z -> z.getCurrentState() == Zombie.State.DEAD);
		
		if (killedZombiesThisFrame.size > 0) {
			Gdx.app.log("CombatSystem", "Total killed zombies this frame: " + killedZombiesThisFrame.size);
		}
		
		return res;
	}

	private boolean isZombieInAttackRange(Zombie zombie, Vector2 playerPos, float attackAngleRad, float range) {
		Vector2 zombiePos = zombie.getBody().getPosition();
		Vector2 toZombie = zombiePos.cpy().sub(playerPos);
		float distance = toZombie.len();
		if (distance > range) return false;
		float angleToZombie = toZombie.angleRad();
		float diff = Math.abs(angleToZombie - attackAngleRad);
		if (diff > MathUtils.PI) diff = 2 * MathUtils.PI - diff;
		float attackArcHalf = MathUtils.degreesToRadians * 30;
		return diff <= attackArcHalf;
	}

	private boolean isPlayerInZombieAttackRange(Zombie zombie, Vector2 playerPos) {
		Vector2 zombiePos = zombie.getBody().getPosition();
		Vector2 toPlayer = playerPos.cpy().sub(zombiePos);
		float distance = toPlayer.len();
		if (distance > Constants.ZOMBIE_ATTACK_RANGE) return false;
		float zombieAngle = zombie.getBody().getLinearVelocity().angleRad();
		float angleToPlayer = toPlayer.angleRad();
		float diff = Math.abs(angleToPlayer - zombieAngle);
		if (diff > MathUtils.PI) diff = 2 * MathUtils.PI - diff;
		float attackArcHalf = MathUtils.degreesToRadians * 30;
		return diff <= attackArcHalf;
	}

	public void renderZombies(ShapeRenderer shapeRenderer, SpriteBatch batch, Texture overlayTexture) {
		shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
		for (Zombie z : zombies) {
			z.draw(shapeRenderer);
		}
		shapeRenderer.end();
		if (overlayTexture != null) {
			batch.begin();
			for (Zombie z : zombies) {
				Vector2 zp = z.getBody().getPosition();
				float size = Constants.ZOMBIE_COLLISION_RADIUS * 2f;
				batch.draw(overlayTexture, zp.x - size / 2f, zp.y - size / 2f, size, size);
			}
			batch.end();
		}
	}

	public void respawnPlayer(Body playerBody) {
		if (respawnPoint == null) return;
		playerBody.setTransform(respawnPoint, playerBody.getAngle());
		playerBody.setLinearVelocity(0, 0);
		combatStarted = false;
		zombies.forEach(z -> world.destroyBody(z.getBody()));
		zombies.clear();
	}

	public boolean isTriggerEntered() { return triggerEntered; }
	public boolean isCombatStarted() { return combatStarted; }
	public Vector2 getRespawnPoint() { return respawnPoint; }
	public Array<Vector2> getKilledZombiesThisFrame() { return killedZombiesThisFrame; }
	public void clearKilledZombies() { killedZombiesThisFrame.clear(); }
	
	/**
	 * Получает позицию центра триггера в метрах
	 */
	public Vector2 getTriggerCenter() {
		if (scriptTriggerZone == null) return null;
		return new Vector2((scriptTriggerZone.x + scriptTriggerZone.width / 2) / PPM, 
		                   (scriptTriggerZone.y + scriptTriggerZone.height / 2) / PPM);
	}
	
	/**
	 * Получает радиус триггера в метрах (средний размер)
	 */
	public float getTriggerRadius() {
		if (scriptTriggerZone == null) return 0;
		return Math.max(scriptTriggerZone.width, scriptTriggerZone.height) / (2 * PPM);
	}
	
	/**
	 * Проверяет, есть ли триггер зона
	 */
	public boolean hasTriggerZone() {
		return scriptTriggerZone != null;
	}
	
	/**
	 * Завершает бой, позволяя игроку покинуть кладбище
	 */
	public void endCombat() {
		combatStarted = false;
		Gdx.app.log("CombatSystem", "Combat ended - player can now leave cemetery");
	}
}


