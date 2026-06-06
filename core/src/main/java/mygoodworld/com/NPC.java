package mygoodworld.com;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.Body;
import com.badlogic.gdx.physics.box2d.BodyDef;
import com.badlogic.gdx.physics.box2d.CircleShape;
import com.badlogic.gdx.physics.box2d.FixtureDef;
import com.badlogic.gdx.physics.box2d.World;

import static mygoodworld.com.Constants.PPM;

/**
 * Класс для представления NPC (неигрового персонажа)
 */
public class NPC {
    private String id;
    private String name;
    private Body body;
    private Quest quest;
    private float interactionRange = 2.0f; // Дистанция взаимодействия
    private TextureRegion sprite; // Спрайт NPC
    private float spriteWidth = 1.0f; // Ширина спрайта в мире
    private float spriteHeight = 1.0f; // Высота спрайта в мире

    public NPC(World world, Vector2 position, String id, String name, Quest quest) {
        this(world, position, id, name, quest, null);
    }

    public NPC(World world, Vector2 position, String id, String name, Quest quest, TextureRegion sprite) {
        this.id = id;
        this.name = name;
        this.quest = quest;
        this.sprite = sprite;

        // Создание Box2D тела для NPC
        BodyDef bdef = new BodyDef();
        bdef.position.set(position);
        bdef.type = BodyDef.BodyType.StaticBody;
        bdef.fixedRotation = true;
        body = world.createBody(bdef);

        CircleShape shape = new CircleShape();
        shape.setRadius(0.5f);

        FixtureDef fdef = new FixtureDef();
        fdef.shape = shape;
        fdef.isSensor = true; // NPC не имеет физической коллизии

        body.createFixture(fdef).setUserData("npc");
        body.setUserData(this);
        shape.dispose();
    }

    public boolean isPlayerInRange(Vector2 playerPosition) {
        float distance = body.getPosition().dst(playerPosition);
        return distance <= interactionRange;
    }

    public void interact(QuestSystem questSystem) {
        if (quest == null) {
            com.badlogic.gdx.Gdx.app.log("NPC", "NPC " + name + " has no quest");
            return;
        }

        com.badlogic.gdx.Gdx.app.log("NPC", "NPC " + name + " interacted, quest status: " + quest.getStatus());

        if (quest.getStatus() == Quest.QuestStatus.NOT_TAKEN) {
            // Даем квест
            quest.takeQuest();
            questSystem.addQuest(quest);
            com.badlogic.gdx.Gdx.app.log("NPC", "Quest given: " + quest.getTitle());
        } else if (quest.getStatus() == Quest.QuestStatus.COMPLETED) {
            // Сдаем квест
            quest.turnIn();
            questSystem.completeQuest(quest.getId());
            com.badlogic.gdx.Gdx.app.log("NPC", "Quest turned in: " + quest.getTitle());
        }
    }

    public void draw(ShapeRenderer shapeRenderer, SpriteBatch batch) {
        Vector2 pos = body.getPosition();

        // Если есть спрайт, рисуем его
        if (sprite != null && batch != null) {
            batch.begin();
            batch.draw(sprite,
                pos.x - spriteWidth / 2,
                pos.y - spriteHeight / 2,
                spriteWidth,
                spriteHeight
            );
            batch.end();
        } else {
            // Иначе рисуем NPC (синий круг) как fallback
            shapeRenderer.setColor(0.2f, 0.4f, 0.8f, 1f);
            shapeRenderer.circle(pos.x, pos.y, 0.5f, 16);

            // Внутренний круг
            shapeRenderer.setColor(0.3f, 0.5f, 0.9f, 1f);
            shapeRenderer.circle(pos.x, pos.y, 0.35f, 16);
        }

        // Индикатор квеста (желтый треугольник над NPC)
        if (quest != null) {
            Quest.QuestStatus status = quest.getStatus();
            if (status == Quest.QuestStatus.NOT_TAKEN || status == Quest.QuestStatus.COMPLETED) {
                float indicatorY = pos.y + spriteHeight / 2 + 0.3f;
                shapeRenderer.setColor(1f, 0.9f, 0.1f, 1f);
                shapeRenderer.triangle(
                    pos.x, indicatorY + 0.2f,
                    pos.x - 0.15f, indicatorY,
                    pos.x + 0.15f, indicatorY
                );
            }
        }
    }

    // Старый метод для обратной совместимости
    public void draw(ShapeRenderer shapeRenderer) {
        draw(shapeRenderer, null);
    }

    // Геттеры и сеттеры
    public String getId() { return id; }
    public String getName() { return name; }
    public Body getBody() { return body; }
    public Quest getQuest() { return quest; }
    public void setQuest(Quest quest) { this.quest = quest; }
    public Vector2 getPosition() { return body.getPosition(); }
    public TextureRegion getSprite() { return sprite; }
    public void setSprite(TextureRegion sprite) { this.sprite = sprite; }
    public void setSpriteSize(float width, float height) {
        this.spriteWidth = width;
        this.spriteHeight = height;
    }
}

