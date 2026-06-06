package mygoodworld.com;

import static mygoodworld.com.Constants.ZOMBIE_ATTACK_RANGE;
import static mygoodworld.com.Constants.ZOMBIE_COLLISION_RADIUS;
import static mygoodworld.com.Constants.ZOMBIE_DAMAGE;
import static mygoodworld.com.Constants.ZOMBIE_SPEED;
import static mygoodworld.com.Constants.ZOMBIE_HP;
import static mygoodworld.com.Constants.ZOMBIE_CATEGORY;
import static mygoodworld.com.Constants.ZOMBIE_MASK;
import static mygoodworld.com.Constants.getAdaptiveEntityScale;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.physics.box2d.Body;
import com.badlogic.gdx.physics.box2d.BodyDef;
import com.badlogic.gdx.physics.box2d.CircleShape;
import com.badlogic.gdx.physics.box2d.FixtureDef;
import com.badlogic.gdx.physics.box2d.World;



public class Zombie {

    public enum State {
        EMERGE, // Появление из-под земли
        CHASE,  // Преследование игрока
        ATTACK, // Атака
        DEAD
    }

    private World world;
    private Body body;
    private State currentState = State.EMERGE;

    // Характеристики
    private float currentHealth = ZOMBIE_HP;
    private float maxHealth = ZOMBIE_HP;
    private float damage = ZOMBIE_DAMAGE;
    private float speed = ZOMBIE_SPEED;

    // Таймеры
    private float stateTimer = 0;
    private static final float EMERGE_DURATION = 1.5f; // Длительность анимации вылезания
    private static final float ATTACK_COOLDOWN = 0.8f; // Небольшой кулдаун между атаками
    private float attackCooldownTimer = 0;

    // Для отрисовки (пока зеленый квадрат) - используем адаптивный масштаб и визуальный множитель
    private float baseWidth = ZOMBIE_COLLISION_RADIUS * 2;
    private float baseHeight = ZOMBIE_COLLISION_RADIUS * 2;
    
    private float getWidth() {
        return baseWidth * getAdaptiveEntityScale() * Constants.ZOMBIE_VISUAL_SCALE;
    }
    
    private float getHeight() {
        return baseHeight * getAdaptiveEntityScale() * Constants.ZOMBIE_VISUAL_SCALE;
    }
    private int frameCounter = 0;
    private float hurtTimer = 0f;
    private static final float HURT_FLASH_DURATION = 0.25f;

    public Zombie(World world, Vector2 spawnPos) {
        this.world = world;
        // Создание Box2D тела
        BodyDef bdef = new BodyDef();
        bdef.position.set(spawnPos);
        bdef.type = BodyDef.BodyType.DynamicBody;
        bdef.fixedRotation = true; // Запрещаем вращение
        body = world.createBody(bdef);

        CircleShape shape = new CircleShape();
        shape.setRadius(ZOMBIE_COLLISION_RADIUS);

        FixtureDef fdef = new FixtureDef();
        fdef.shape = shape;
        fdef.friction = 0.0f;
        fdef.restitution = 0.0f;
        fdef.density = 1.0f;
        fdef.filter.categoryBits = ZOMBIE_CATEGORY;
        fdef.filter.maskBits = ZOMBIE_MASK;

        // Устанавливаем UserData для идентификации в коде GameScreen
        body.setUserData(this);
        body.createFixture(fdef).setUserData("zombie");
        shape.dispose();

        // На время вылезания зомби неподвижен
        body.setLinearVelocity(0, 0);
    }

    public void update(float delta, Vector2 playerPos) {
        frameCounter++;
        stateTimer += delta;
        attackCooldownTimer = Math.max(0, attackCooldownTimer - delta);
        if (hurtTimer > 0f) hurtTimer = Math.max(0f, hurtTimer - delta);

        if (currentState == State.DEAD) {
            // Мертвые зомби не двигаются
            body.setLinearVelocity(0, 0);
            return;
        }

        if (currentState == State.EMERGE) {
            // Анимация вылезания
            if (stateTimer >= EMERGE_DURATION) {
                currentState = State.CHASE;
                stateTimer = 0;
            }
            return;
        }

        // --- Логика CHASE и ATTACK ---
        Vector2 zombiePos = body.getPosition();
        float distanceToPlayer = zombiePos.dst(playerPos);

        if (distanceToPlayer <= ZOMBIE_ATTACK_RANGE && currentState != State.ATTACK) {
            // Входим в состояние атаки сразу при достижении дистанции
            currentState = State.ATTACK;
            stateTimer = 0;
            body.setLinearVelocity(0, 0);
        }

        if (currentState == State.ATTACK) {
            // Останавливаемся для атаки
            body.setLinearVelocity(0, 0);
            if (attackCooldownTimer == 0) {
                // Зомби готов атаковать: выходим из ATTACK в CHASE
                currentState = State.CHASE;
            } else {
                // Стоим и ждем, пока закончится кулдаун
                return;
            }
        }

        if (currentState == State.CHASE) {
            // Движение к игроку
            Vector2 direction = playerPos.cpy().sub(zombiePos).nor();
            body.setLinearVelocity(direction.scl(speed));
        }
    }

    /**
     * Проверяет, может ли зомби атаковать и наносит урон игроку.
     * @return true, если зомби атаковал.
     */
    public boolean checkAndApplyAttack(Vector2 playerPos) {
        if ((currentState == State.ATTACK || currentState == State.CHASE) && attackCooldownTimer == 0) {
            Vector2 zombiePos = body.getPosition();
            float distanceToPlayer = zombiePos.dst(playerPos);

            if (distanceToPlayer <= ZOMBIE_ATTACK_RANGE) {
                // Атака прошла успешно
                attackCooldownTimer = ATTACK_COOLDOWN;
                return true;
            }
        }
        return false;
    }

    /**
     * Рисует конус атаки зомби (треугольник)
     */
    public void drawAttackArc(ShapeRenderer sr, Vector2 playerPos) {
        if (currentState != State.CHASE || attackCooldownTimer > 0.3f) return;
        
        Vector2 zombiePos = body.getPosition();
        Vector2 direction = playerPos.cpy().sub(zombiePos).nor();
        
        // Угол направления к игроку
        float angle = direction.angleDeg();
        float range = ZOMBIE_ATTACK_RANGE;
        
        // Ширина конуса атаки (60 градусов)
        float coneHalfAngle = 30f;
        
        sr.setColor(1, 0, 0, 0.3f); // Красный полупрозрачный
        
        // Рисуем треугольник атаки
        Vector2 tip = zombiePos.cpy().add(direction.scl(range));
        Vector2 left = zombiePos.cpy().add(
            new Vector2(1, 0).rotateDeg(angle - coneHalfAngle).scl(range)
        );
        Vector2 right = zombiePos.cpy().add(
            new Vector2(1, 0).rotateDeg(angle + coneHalfAngle).scl(range)
        );
        
        sr.triangle(tip.x, tip.y, left.x, left.y, right.x, right.y);
    }

    public void draw(ShapeRenderer sr) {
        Vector2 pos = body.getPosition();
        
        float width = getWidth();
        float height = getHeight();
        
        // Логируем позицию зомби для отладки
        if (frameCounter % 60 == 0) { // Каждую секунду
            Gdx.app.log("Zombie", "Drawing zombie at: " + pos + ", state: " + currentState + ", size: " + width + "x" + height);
        }
        
        // Цвет: красный только когда ранен, иначе зависит от состояния
        if (hurtTimer > 0f) {
            sr.setColor(Color.RED);
        } else if (currentState == State.EMERGE) {
            sr.setColor(Color.BROWN); // Зомби "под землей"
        } else {
            sr.setColor(0, 1, 0, 1); // Ярко-зеленый
        }

        // Если вылезает, уменьшаем его высоту для эффекта
        float drawHeight = height;
        if (currentState == State.EMERGE) {
            float emergeRatio = stateTimer / EMERGE_DURATION; // От 0 до 1
            drawHeight = height * emergeRatio;
        }

        // Отрисовка тела (прямоугольник вместо круга для лучшей видимости)
        sr.rect(pos.x - width / 2, pos.y - drawHeight / 2, width, drawHeight);

        // Отрисовка полоски здоровья над зомби
        if (currentHealth < maxHealth && currentState != State.DEAD) {
            float barWidth = width * 1.5f;
            float barHeight = 0.1f * getAdaptiveEntityScale();
            float healthRatio = currentHealth / maxHealth;

            // Фон (красный)
            sr.setColor(0.3f, 0, 0, 1);
            sr.rect(pos.x - barWidth / 2, pos.y + height / 2 + 0.2f, barWidth, barHeight);

            // Здоровье (зеленый)
            sr.setColor(0, 0.8f, 0, 1);
            sr.rect(pos.x - barWidth / 2, pos.y + height / 2 + 0.2f, barWidth * healthRatio, barHeight);
        }

        // Отображаем конус атаки зомби (треугольник)
        if (currentState == State.CHASE && attackCooldownTimer <= 0.3f) {
            // Нужно получить позицию игрока, но у нас нет доступа к ней здесь
            // Поэтому будем рисовать конус в направлении движения
            Vector2 velocity = body.getLinearVelocity();
            if (velocity.len2() > 0.1f) {
                Vector2 direction = velocity.nor();
                Vector2 zombiePos = body.getPosition();
                float angle = direction.angleDeg();
                float range = ZOMBIE_ATTACK_RANGE;
                float coneHalfAngle = 30f;
                
                sr.setColor(1, 0, 0, 0.3f); // Красный полупрозрачный
                
                Vector2 tip = zombiePos.cpy().add(direction.scl(range));
                Vector2 left = zombiePos.cpy().add(
                    new Vector2(1, 0).rotateDeg(angle - coneHalfAngle).scl(range)
                );
                Vector2 right = zombiePos.cpy().add(
                    new Vector2(1, 0).rotateDeg(angle + coneHalfAngle).scl(range)
                );
                
                sr.triangle(tip.x, tip.y, left.x, left.y, right.x, right.y);
            }
        }
    }

    public void takeDamage(float damage) {
        if (currentState == State.DEAD) {
            Gdx.app.log("Zombie", "Zombie already dead, cannot take damage");
            return;
        }
        currentHealth -= damage;
        hurtTimer = HURT_FLASH_DURATION;
        Gdx.app.log("Zombie", "Zombie took " + damage + " damage. Health: " + currentHealth + "/" + maxHealth);
        if (currentHealth <= 0) {
            currentHealth = 0;
            currentState = State.DEAD;
            Gdx.app.log("Zombie", "Zombie died! Position: " + body.getPosition());
            // Делаем тело сенсором, чтобы оно не блокировало проход
            if (body.getFixtureList().size > 0) {
                body.getFixtureList().get(0).setSensor(true);
            }
            // Останавливаем движение
            body.setLinearVelocity(0, 0);
        }
    }

    public void applyKnockback(Vector2 fromPosition, float strength) {
        Vector2 dir = body.getPosition().cpy().sub(fromPosition).nor();
        body.setLinearVelocity(dir.scl(strength));
    }

    // Геттеры
    public Body getBody() { return body; }
    public State getCurrentState() { return currentState; }
    public float getDamage() { return damage; }
    public float getCurrentHealth() { return currentHealth; }
    public Vector2 getPosition() { return body.getPosition(); }
}
