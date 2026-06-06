package mygoodworld.com;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.physics.box2d.Body;

/**
 * Handles player input: inventory toggle, movement, dash and attack.
 * Mutates the provided State and returns desired velocity output.
 */
public class InputController {

	public static class State {
		public boolean transitionActive;
		public boolean isInventoryOpen;
		public Boolean isDialogueActive; // null означает что не проверяется, true/false - активен/неактивен диалог
		public float dashTimer;
		public float dashCooldownTimer;
		public float attackTimer;
		public float attackIndicatorTimer;
		public Vector2 lastDirection;
		public Vector2 attackDirection;
		public GameScreen.Action currentAction;
		public GameScreen.Action previousAction;
		public GameScreen.Direction direction;
		public float attackAngle;
	}

	public static class Output {
		public float velX;
		public float velY;
		public boolean earlyReturn; // e.g., inventory toggled this frame
	}

	public static Output process(
			OrthographicCamera camera,
			Body playerBody,
			State s,
			float playerSpeed,
			float dashDuration,
			float dashCooldown,
			float dashSpeedMultiplier,
			VirtualJoystick movementJoystick,
			VirtualJoystick attackJoystick,
			VirtualButton dashButton
	) {
		Output out = new Output();
		out.velX = 0f;
		out.velY = 0f;
		out.earlyReturn = false;

		// Останавливаем движение только при переходе между картами, но НЕ при атаке
		if (s.transitionActive) {
			playerBody.setLinearVelocity(0, 0);
			return out;
		}

		// Inventory toggle
		if (Gdx.input.isKeyJustPressed(Input.Keys.I)) {
			s.isInventoryOpen = !s.isInventoryOpen;
			if (s.isInventoryOpen) {
				playerBody.setLinearVelocity(0, 0);
			}
			out.earlyReturn = true;
			return out;
		}

		// Block when inventory is open
		if (s.isInventoryOpen) {
			playerBody.setLinearVelocity(0, 0);
			return out;
		}

		// Attack - можно атаковать во время движения
		boolean attackTriggered = false;
		Vector2 attackDir = null;
		
		// Проверяем джойстик атаки (срабатывает постоянно, пока зажат)
		if (attackJoystick != null && s.attackTimer <= 0) {
			Vector2 joystickDir = attackJoystick.getDirection();
			if (joystickDir.len2() > 0.1f && attackJoystick.isActive()) { // Если джойстик сдвинут достаточно и активен
				attackTriggered = true;
				attackDir = joystickDir;
			}
		}
		
		// Проверяем клавиатуру/мышь
		if (!attackTriggered && (Gdx.input.isKeyJustPressed(Input.Keys.E) || Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) && s.attackTimer <= 0) {
			attackTriggered = true;
			Vector3 mousePos = camera.unproject(new Vector3(Gdx.input.getX(), Gdx.input.getY(), 0));
			Vector2 playerPos = playerBody.getPosition();
			attackDir = new Vector2(mousePos.x - playerPos.x, mousePos.y - playerPos.y).nor();
		}
		
		if (attackTriggered && attackDir != null) {
			s.attackTimer = GameScreen.ATTACK_DURATION_FIXED;
			s.attackIndicatorTimer = GameScreen.ATTACK_INDICATOR_DURATION_FIXED;
			s.currentAction = GameScreen.Action.ATTACK;
			// НЕ останавливаем движение - персонаж может двигаться и атаковать одновременно
			s.attackDirection.set(attackDir).nor();
			updatePlayerDirectionFromVector(s);
			s.attackAngle = s.attackDirection.angleDeg();
			// НЕ возвращаемся - продолжаем обрабатывать движение
		}

		// Dash/move - обрабатываем движение даже во время атаки
		if (s.dashTimer > 0) {
			s.currentAction = GameScreen.Action.DASH;
			// velocity applied below
		} else {
			// Проверяем джойстик движения
			Vector2 moveDir = null;
			if (movementJoystick != null && movementJoystick.isActive()) {
				moveDir = movementJoystick.getDirection();
			}
			
			// Если джойстик не активен, используем клавиатуру
			if (moveDir == null || moveDir.len2() < 0.01f) {
				if (Gdx.input.isKeyPressed(Input.Keys.W)) {
					out.velY = playerSpeed;
					// Обновляем направление только если не атакуем (чтобы не менять направление атаки)
					if (s.attackTimer <= 0) {
						s.direction = GameScreen.Direction.UP;
					}
				} else if (Gdx.input.isKeyPressed(Input.Keys.S)) {
					out.velY = -playerSpeed;
					if (s.attackTimer <= 0) {
						s.direction = GameScreen.Direction.DOWN;
					}
				}

				if (Gdx.input.isKeyPressed(Input.Keys.D)) {
					out.velX = playerSpeed;
					if (s.attackTimer <= 0) {
						s.direction = GameScreen.Direction.RIGHT;
					}
				} else if (Gdx.input.isKeyPressed(Input.Keys.A)) {
					out.velX = -playerSpeed;
					if (s.attackTimer <= 0) {
						s.direction = GameScreen.Direction.LEFT;
					}
				}
			} else {
				// Используем джойстик для движения
				out.velX = moveDir.x * playerSpeed;
				out.velY = moveDir.y * playerSpeed;
				
				// Обновляем направление только если не атакуем
				if (s.attackTimer <= 0) {
					if (Math.abs(moveDir.x) > Math.abs(moveDir.y)) {
						if (moveDir.x > 0) s.direction = GameScreen.Direction.RIGHT;
						else s.direction = GameScreen.Direction.LEFT;
					} else {
						if (moveDir.y > 0) s.direction = GameScreen.Direction.UP;
						else s.direction = GameScreen.Direction.DOWN;
					}
				}
			}

			// Обновляем действие только если не атакуем
			if (s.attackTimer <= 0) {
				if (out.velX != 0 || out.velY != 0) {
					s.currentAction = GameScreen.Action.WALK;
					s.lastDirection.set(out.velX, out.velY).nor();
				} else {
					s.currentAction = GameScreen.Action.IDLE;
				}
			} else {
				// Во время атаки сохраняем направление движения для продолжения движения
				if (out.velX != 0 || out.velY != 0) {
					s.lastDirection.set(out.velX, out.velY).nor();
				}
			}

			// Проверяем кнопку деша (виртуальную или клавиатуру)
			boolean dashPressed = false;
			if (dashButton != null && dashButton.wasJustPressed()) {
				dashPressed = true;
			} else if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
				dashPressed = true;
			}
			
			if (dashPressed && s.dashCooldownTimer <= 0 && s.lastDirection.len2() > 0) {
				s.dashTimer = dashDuration;
				s.dashCooldownTimer = dashCooldown;
				s.currentAction = GameScreen.Action.DASH;
			}
		}

		if (s.dashTimer > 0) {
			out.velX = s.lastDirection.x * playerSpeed * dashSpeedMultiplier;
			out.velY = s.lastDirection.y * playerSpeed * dashSpeedMultiplier;
		}

		return out;
	}

	private static void updatePlayerDirectionFromVector(State s) {
		Vector2 v = s.attackDirection;
		if (Math.abs(v.x) > Math.abs(v.y)) {
			if (v.x > 0) s.direction = GameScreen.Direction.RIGHT; else s.direction = GameScreen.Direction.LEFT;
		} else {
			if (v.y > 0) s.direction = GameScreen.Direction.UP; else s.direction = GameScreen.Direction.DOWN;
		}
	}
}


