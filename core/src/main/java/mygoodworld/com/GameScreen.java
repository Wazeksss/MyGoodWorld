package mygoodworld.com;

import static mygoodworld.com.Constants.DASH_COOLDOWN;
import static mygoodworld.com.Constants.DASH_DURATION;
import static mygoodworld.com.Constants.DASH_SPEED_MULTIPLIER;
import static mygoodworld.com.Constants.getAdaptiveCameraZoomFactor;
import static mygoodworld.com.Constants.getAdaptivePlayerScale;
import static mygoodworld.com.Constants.getAdaptiveEntityScale;
import static mygoodworld.com.Constants.PLAYER_SPEED;
import static mygoodworld.com.Constants.PPM;
import static mygoodworld.com.Constants.PLAYER_COLLISION_WIDTH;
import static mygoodworld.com.Constants.PLAYER_COLLISION_HEIGHT;
import static mygoodworld.com.Constants.PLAYER_COLLISION_Y_OFFSET;
import static mygoodworld.com.Constants.SPRITE_WIDTH_PIXELS;
import static mygoodworld.com.Constants.SPRITE_HEIGHT_PIXELS;
import static mygoodworld.com.Constants.IDLE_FRAME_DURATION;
import static mygoodworld.com.Constants.ATTACK_DURATION;
import static mygoodworld.com.Constants.ATTACK_INDICATOR_DURATION;
import static mygoodworld.com.Constants.DAY_PROGRESS_SPEED;
import static mygoodworld.com.Constants.NIGHT_PROGRESS_SPEED;
import static mygoodworld.com.Constants.TEXTURE_IDLE_DOWN_1;
import static mygoodworld.com.Constants.TEXTURE_IDLE_DOWN_2;
import static mygoodworld.com.Constants.TEXTURE_IDLE_UP_1;
import static mygoodworld.com.Constants.TEXTURE_IDLE_UP_2;
import static mygoodworld.com.Constants.TEXTURE_IDLE_LEFT_1;
import static mygoodworld.com.Constants.TEXTURE_IDLE_LEFT_2;
import static mygoodworld.com.Constants.TEXTURE_IDLE_RIGHT_1;
import static mygoodworld.com.Constants.TEXTURE_IDLE_RIGHT_2;
import static mygoodworld.com.Constants.UI_SLOT_TEXTURE;
import static mygoodworld.com.Constants.UI_LOCK_TEXTURE;
import static mygoodworld.com.Constants.UI_INVENTORY_BG;
import static mygoodworld.com.Constants.UI_ITEM_PLACEHOLDER;


import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapLayers;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTile;
import com.badlogic.gdx.maps.tiled.TiledMapTileSet;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.maps.tiled.tiles.StaticTiledMapTile;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.physics.box2d.Body;
import com.badlogic.gdx.physics.box2d.BodyDef;
import com.badlogic.gdx.physics.box2d.Box2DDebugRenderer;
import com.badlogic.gdx.physics.box2d.FixtureDef;
import com.badlogic.gdx.physics.box2d.PolygonShape;
import com.badlogic.gdx.physics.box2d.World;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import java.util.HashMap;
import java.util.ArrayList;

import mygoodworld.com.MyGame;
import mygoodworld.com.Item;
import mygoodworld.com.Item.ItemType;

public class GameScreen extends ScreenAdapter {

    // Внутренние перечисления для управления анимацией
    public enum Direction {
        UP, DOWN, LEFT, RIGHT
    }

    public enum Action {
        IDLE, WALK, DASH, ATTACK
    }

    // --- ЛОГИКА ПЕРЕХОДА ---
    public enum TransitionState {
        NONE, FADE_OUT, FADE_IN
    }

    // Внутренний класс для хранения зон телепортации
    private class TeleportZone {
        Rectangle bounds;
        String targetMap;
        boolean requiresConfirmation; // Требует ли подтверждения
        String zoneName; // Имя зоны для отображения в диалоге

        TeleportZone(Rectangle b, String t, boolean reqConf, String name){
            bounds=b;
            targetMap=t;
            requiresConfirmation=reqConf;
            zoneName=name;
        }
    }

    // Внутренний класс для зоны действия (deistvie)
    private class ActionZone {
        Rectangle bounds;
        String message; // Сообщение при входе без квеста

        ActionZone(Rectangle b, String msg) {
            bounds = b;
            message = msg;
        }
    }

    // Состояние диалога телепортации
    private TeleportZone pendingTeleportZone = null;

    // Зоны действия (deistvie) на кладбище
    private Array<ActionZone> actionZones = new Array<>();
    private Array<Body> actionZoneBodies = new Array<>(); // Физические тела для блокировки
    private String currentActionZoneMessage = null; // Текущее сообщение зоны действия
    private float actionZoneMessageTimer = 0f; // Таймер для отображения сообщения
    private static final float ACTION_ZONE_MESSAGE_DURATION = 3.0f; // Длительность показа сообщения

    // Эффект завершения квеста
    private float questCompleteFlashTimer = 0f; // Таймер белой вспышки
    private static final float QUEST_COMPLETE_FLASH_DURATION = 0.6f; // Длительность вспышки (сокращена)
    private boolean questFlashTriggered = false; // Флаг того, что вспышка уже была запущена

    private boolean pendingColonelTeleport = false; // Флаг телепортации с полковником
    private NPC colonelNPC = null; // Ссылка на полковника для телепортации
    private boolean pendingColonelDialogueResponse = false; // Флаг ожидания ответа игрока в диалоге с полковником
    private boolean secondDialogueCompleted = false; // Флаг завершения второго диалога (ответ игрока)
    private boolean wasSecondDialogueActive = false; // Флаг того, что второй диалог был активен
    private boolean wasColonelDialogueActive = false; // Флаг того, что диалог с полковником был активен

    // Зона для спавна рыбы (cfish)
    private Rectangle cfishZone = null; // Зона подтверждения спавна рыбы
    private boolean showCfishZone = false; // Показывать ли красный кружок в зоне cfish
    private boolean pendingFishSpawnConfirmation = false; // Ожидание подтверждения в зоне cfish
    private boolean fishCombatStarted = false; // Флаг начала боя с рыбой
    private Body fishBody = null; // Тело рыбы
    private float fishHealth = 150f; // ХП рыбы
    private float fishMaxHealth = 150f; // Максимальное ХП рыбы
    private Vector2 fishPosition = new Vector2(); // Позиция рыбы
    private Vector2 fishVelocity = new Vector2(); // Скорость рыбы
    private boolean fishAttackedColonel = false; // Флаг того, что рыба атаковала полковника

    private TransitionState transitionState = TransitionState.NONE;
    private float transitionTimer = 0;
    private static final float TRANSITION_DURATION = 0.5f;
    // Ускоренный переход
    private String targetMapName;
    private PlayerState playerState = PlayerState.getInstance(); // Используем singleton для сохранения состояния
    private float currentHealth; // Будет загружено из PlayerState
    private float maxHealth; // Будет загружено из PlayerState
    private float playerDamage = Constants.PLAYER_DAMAGE; // Урон игрока

    // Эффект урона
    private float damageEffectTimer = 0;
    private static final float DAMAGE_EFFECT_DURATION = 0.3f;
    private float playerKnockbackTimer = 0f;
    private static final float PLAYER_KNOCKBACK_DURATION = 0.2f;

    // --- ЛОГИКА БОЯ ---
    private boolean isPlayerDead = false;    // Игрок мертв
    private CombatSystem combatSystem;

    // НОВОЕ: Фактор сглаживания движения камеры (LERP)
    private static final float CAMERA_LERP_FACTOR = 7.0f;
    private String mapToPassAsPrevious;
    // Имя карты, с которой мы телепортируемся
    private Array<TeleportZone> teleportZones;
    private TeleportSystem teleportSystem;
    private SpawnSystem spawnSystem;
    private final String currentMapFileName;
    // Имя файла текущей карты

    // --- ДЕНЬ/НОЧЬ ---
    private float dayProgress;
    // Текущий прогресс дня (0.0 до 1.0)
    private static final float TRANSITION_DAY_NIGHT_THRESHOLD = 0.5f;
    // -----------------------
    
    // --- НОЧНАЯ МУЗЫКА ---
    private Music nightMusic;
    private boolean wasNight = false; // Флаг для отслеживания предыдущего состояния ночи
    // Карты, на которых должна играть ночная музыка
    private static final String[] NIGHT_MUSIC_MAPS = {"liftsea.tmx", "leftsea.tmx", "mapmidl2.tmx", "leftchorch.tmx"};
    // -----------------------
    
    // --- ЗВУКОВЫЕ ЭФФЕКТЫ ---
    private Sound damageSound;      // Звук получения урона
    private Sound swordSound;        // Звук удара мечом
    private Sound runSound;          // Звук быстрого движения
    private long runSoundId = -1;    // ID воспроизводимого звука бега (для остановки)
    private boolean wasRunning = false; // Флаг для отслеживания предыдущего состояния бега
    // -----------------------

    private final MyGame game;
    private final World world;
    private final Box2DDebugRenderer debugRenderer;
    private OrthographicCamera camera;
    private OrthographicCamera hudCamera; // Камера для интерфейса
    private Viewport hudViewport;
    // Viewport для интерфейса

    private TiledMap map;
    private OrthogonalTiledMapRenderer renderer;

    private Body playerBody;

    private float playerWidth;
    private float playerHeight;

    // Поля для логики рывка и атаки
    private float dashTimer = 0;
    private float dashCooldownTimer = 0;
    private float attackTimer = 0;
    public static final float ATTACK_DURATION_FIXED = ATTACK_DURATION; // Использование константы
    public static final float ATTACK_INDICATOR_DURATION_FIXED = ATTACK_INDICATOR_DURATION; // Использование константы

    private Vector2 lastDirection = new Vector2(0, -1).nor();
    private Vector2 attackDirection = new Vector2(0, -1).nor();
    private int frameCounter = 0;

    // Поля для Анимации
    private HashMap<String, Animation<TextureRegion>> animations;
    private float stateTime = 0;
    private Direction direction = Direction.DOWN;
    private Action currentAction = Action.IDLE;
    private Action previousAction = Action.IDLE;
    // Для отрисовки полукруга атаки и затемнения
    private ShapeRenderer shapeRenderer;
    private float attackAngle = 0;
    private BitmapFont font; // Шрифт для текста HUD
    private GlyphLayout layout;
    // Объект для измерения текста

    // --- МОК-ДАННЫЕ ДЛЯ HUD ---
    private int playerLevel; // Будет загружено из PlayerState
    private float currentExp; // Будет загружено из PlayerState
    private float nextLevelExp; // Будет загружено из PlayerState
    // --------------------------

    // --- НОВЫЕ ПОЛЯ ДЛЯ ПОСЛОЙНОГО РЕНДЕРИНГА ---
    private int[] backgroundLayers;
    // Слои под персонажем
    private int[] foregroundLayers;
    // Слои над персонажем
    // ------------------------------------------

    // --- ИНВЕНТАРЬ ---
    private Inventory inventory;
    private boolean isInventoryOpen = false;
    private Texture inventoryBackground;
    private Texture slotTexture;
    private Texture lockTexture;
    private Texture itemPlaceholderTexture;
    private Texture zombieOverlayTexture;
    private final float INVENTORY_WIDTH_PERCENT = 0.6f;
    private final float INVENTORY_HEIGHT_PERCENT = 0.8f;
    private final float SLOT_SIZE = 64f;

    // --- СИСТЕМА МОНЕТ ---
    private CoinSystem coinSystem;

    // --- СИСТЕМА ВЫПАВШИХ ПРЕДМЕТОВ ---
    private ItemDropSystem itemDropSystem;

    // --- СИСТЕМА КВЕСТОВ ---
    private QuestSystem questSystem;

    // --- СИСТЕМА ДИАЛОГОВ ---
    private DialogueSystem dialogueSystem;

    // --- ВИРТУАЛЬНЫЕ ДЖОЙСТИКИ ---
    private VirtualJoystick movementJoystick; // Джойстик для движения (слева)
    private VirtualJoystick attackJoystick; // Джойстик для атаки (справа)
    private VirtualButton dashButton; // Кнопка деша над джойстиком атаки
    private boolean useVirtualJoysticks = true; // Включить джойстики на мобильных устройствах

    // Иконки для джойстиков
    private TextureRegion movementIcon; // Иконка движения (стрелка)
    private TextureRegion attackIcon; // Иконка атаки (меч)

    // --- СИСТЕМА ПАУЗЫ ---
    private boolean isPaused = false;
    private int pauseMenuSelection = 0; // 0 = Settings, 1 = Save, 2 = Exit to Menu
    private static final int PAUSE_MENU_OPTIONS = 3;
    private TextureRegion dashIcon; // Иконка деша (молния/стрелка)
    private Texture pauseButtonTexture; // Текстура кнопки паузы (option.png)

    public GameScreen(MyGame game, String mapName, TransitionState initialState, String previousMapName) {
        // Вызываем новый конструктор с дефолтным прогрессом дня (полдень)
        this(game, mapName, initialState, previousMapName, TRANSITION_DAY_NIGHT_THRESHOLD);
    }

    /**
     * Основной конструктор для загрузки экрана (с прогрессом дня).
     */
    public GameScreen(MyGame game, String mapName, TransitionState initialState, String previousMapName, float initialDayProgress) {
        this.game = game;
        this.currentMapFileName = mapName;
        this.dayProgress = initialDayProgress; // Устанавливаем начальный прогресс дня

        world = new World(new Vector2(0, 0), true);
        debugRenderer = new Box2DDebugRenderer();

        // 1. Настройка камер
        camera = new OrthographicCamera();
        camera.setToOrtho(false,
            (Gdx.graphics.getWidth() / PPM) * getAdaptiveCameraZoomFactor(),
            (Gdx.graphics.getHeight() / PPM) * getAdaptiveCameraZoomFactor()
        );
        // Камера для HUD (не зависит от масштаба мира)
        hudCamera = new OrthographicCamera(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        hudCamera.setToOrtho(false); // (0,0) будет в левом нижнем углу
        hudViewport = new ScreenViewport(hudCamera);
        shapeRenderer = new ShapeRenderer();

        // Инициализация виртуальных джойстиков (еще больше увеличены размеры)
        float joystickRadius = 180f; // Радиус джойстика в пикселях (увеличен с 120f до 180f)
        float knobRadius = 70f; // Радиус ручки (увеличен с 45f до 70f)
        float leftJoystickX = joystickRadius + 40f; // Отступ слева
        float rightJoystickX = Gdx.graphics.getWidth() - joystickRadius - 40f; // Отступ справа
        float joystickY = joystickRadius + 40f; // Отступ снизу

        movementJoystick = new VirtualJoystick(leftJoystickX, joystickY, joystickRadius, knobRadius);
        attackJoystick = new VirtualJoystick(rightJoystickX, joystickY, joystickRadius, knobRadius);

        // Инициализация кнопки деша (над джойстиком атаки)
        float dashButtonRadius = 75f; // Увеличен с 50f до 75f
        float dashButtonY = joystickY + joystickRadius + dashButtonRadius + 20f; // Над джойстиком атаки
        dashButton = new VirtualButton(rightJoystickX, dashButtonY, dashButtonRadius, "DASH");

        // Используем стандартный шрифт с увеличенным масштабом
        font = new BitmapFont();
        font.getData().setScale(3.5f); // Увеличен размер шрифта с 2.0f до 3.5f
        layout = new GlyphLayout();
        // Инициализируем GlyphLayout

        // 2. Инициализация инвентаря и загрузка ассетов
        inventory = new Inventory();
        coinSystem = new CoinSystem();
        itemDropSystem = new ItemDropSystem();
        questSystem = QuestSystem.getInstance(); // Используем singleton для сохранения квестов между картами
        dialogueSystem = new DialogueSystem(); // Система диалогов

        // Загружаем состояние игрока из PlayerState
        currentHealth = playerState.getCurrentHealth();
        maxHealth = playerState.getMaxHealth();
        playerLevel = playerState.getPlayerLevel();
        currentExp = playerState.getCurrentExp();
        nextLevelExp = playerState.getNextLevelExp();
        coinSystem.setTotalCoins(playerState.getTotalCoins()); // Синхронизируем монеты

        loadAssets(); // Загрузка текстур, включая инвентарь

        // 3. Загрузка карты и анимаций
        // Настраиваем параметры загрузки для исправления полосок между тайлами
        com.badlogic.gdx.maps.tiled.TmxMapLoader.Parameters params = new com.badlogic.gdx.maps.tiled.TmxMapLoader.Parameters();
        params.textureMinFilter = TextureFilter.Nearest;
        params.textureMagFilter = TextureFilter.Nearest;
        map = new TmxMapLoader().load(mapName, params);
        // Дополнительно исправляем линии между тайлами: устанавливаем Nearest фильтрацию для всех текстур тайлов
        fixTileTextureFiltering(map);
        renderer = new OrthogonalTiledMapRenderer(map, 1 / PPM);
        loadAnimations();

        // Инициализация вспомогательных систем
        teleportSystem = new TeleportSystem();
        teleportSystem.loadFromMap(map);
        spawnSystem = new SpawnSystem();
        combatSystem = new CombatSystem(world, currentMapFileName);
        combatSystem.loadFromMap(map);
        
        // Останавливаем ночную музыку при загрузке новой карты (если она играла)
        // Это нужно на случай, если музыка играла на предыдущей карте
        if (nightMusic != null && nightMusic.isPlaying()) {
            nightMusic.stop();
        }

        // 4. Создание игрока
        Vector2 spawnPos = spawnSystem.resolveSpawn(map, mapName, previousMapName);
        playerBody = PlayerFactory.create(world, spawnPos);

        // 5. Коллизии и телепортация
        CollisionBuilder.build(world, map);
        loadTeleportZones();
        loadActionZones(); // Загрузка зон действия (deistvie)
        questSystem.clearNPCs(); // Очищаем NPC предыдущей карты, но сохраняем квесты
        loadNPCs(); // Загрузка NPC с карты

        // Сбрасываем флаг вспышки при загрузке новой карты
        questFlashTriggered = false;

        // Инициализация ночной музыки (проверяем сразу при загрузке карты)
        wasNight = false; // Сбрасываем флаг при загрузке новой карты
        
        // Загружаем специальные объекты для карты liftsea (полковник, рыба)
        if ("liftsea.tmx".equals(currentMapFileName)) {
            loadLiftseaSpecialObjects();
        } else {
            // Сбрасываем состояние боя с рыбой при переходе на другую карту
            fishCombatStarted = false;
            secondDialogueCompleted = false;
            pendingColonelDialogueResponse = false;
            wasSecondDialogueActive = false;
            wasColonelDialogueActive = false;
            showCfishZone = false;
            pendingFishSpawnConfirmation = false;
            if (fishBody != null) {
                world.destroyBody(fishBody);
                fishBody = null;
            }
        }
        int[][] layers = LayerSetup.computeBackgroundForeground(map.getLayers());
        backgroundLayers = layers[0];
        foregroundLayers = layers[1];
        // 6. Переход
        this.transitionState = initialState;
        if (initialState == TransitionState.FADE_IN) {
            this.transitionTimer = TRANSITION_DURATION;
        }
    }


    /**
     * Конструктор по умолчанию для первой загрузки игры.
     */
    public GameScreen(MyGame game) {
        // Начинаем с карты hostels в зоне startone
        this(game, "hostels.tmx", TransitionState.NONE, "START", TRANSITION_DAY_NIGHT_THRESHOLD);
    }

    /**
     * Загружает все необходимые ассеты (текстуры, анимации)
     * и создает плейсхолдеры для UI.
     */
    private void loadAssets() {
        // --- Загрузка/создание текстур для инвентаря (Используем UI_INVENTORY_BG) ---
        // Пытаемся загрузить реальные текстуры. Если нет, создаем плейсхолдеры.
        inventoryBackground = loadTexture(UI_INVENTORY_BG, new Color(0.15f, 0.15f, 0.15f, 0.95f));
        slotTexture = loadTexture(UI_SLOT_TEXTURE, new Color(0.3f, 0.3f, 0.3f, 1f));
        lockTexture = loadTexture(UI_LOCK_TEXTURE, new Color(1.0f, 0.1f, 0.1f, 0.8f));
        itemPlaceholderTexture = loadTexture(UI_ITEM_PLACEHOLDER, Color.WHITE);
        // Текстура для наложения на зомби (если есть). Используем menyskin.png как плейсхолдер
        zombieOverlayTexture = loadTexture("menyskin.png", Color.GREEN);
        
        // Загрузка текстуры кнопки паузы
        pauseButtonTexture = loadTexture("option.png", new Color(0.5f, 0.5f, 0.5f, 1f));

        // Установка размеров спрайта для отрисовки
        playerWidth = (SPRITE_WIDTH_PIXELS / PPM) * getAdaptivePlayerScale();
        playerHeight = (SPRITE_HEIGHT_PIXELS / PPM) * getAdaptivePlayerScale();

        // Загрузка иконок для джойстиков из items.png
        loadJoystickIcons();
        
        // Загрузка ночной музыки
        try {
            nightMusic = Gdx.audio.newMusic(Gdx.files.internal("nightmuz.mp3"));
            if (nightMusic != null) {
                nightMusic.setLooping(true); // Воспроизведение на повторе
                Gdx.app.log("GameScreen", "Night music loaded successfully");
            }
        } catch (Exception e) {
            Gdx.app.error("GameScreen", "Could not load night music: " + e.getMessage());
            nightMusic = null;
        }
        
        // Загрузка звуковых эффектов
        try {
            com.badlogic.gdx.files.FileHandle damageFile = Gdx.files.internal("damage.mp3");
            if (damageFile.exists()) {
                damageSound = Gdx.audio.newSound(damageFile);
                Gdx.app.log("GameScreen", "Damage sound loaded successfully from: " + damageFile.path());
            } else {
                Gdx.app.error("GameScreen", "Damage sound file not found: " + damageFile.path());
                damageSound = null;
            }
        } catch (Exception e) {
            Gdx.app.error("GameScreen", "Could not load damage sound: " + e.getMessage());
            e.printStackTrace();
            damageSound = null;
        }
        
        try {
            com.badlogic.gdx.files.FileHandle swordFile = Gdx.files.internal("sword.mp3");
            if (swordFile.exists()) {
                swordSound = Gdx.audio.newSound(swordFile);
                Gdx.app.log("GameScreen", "Sword sound loaded successfully from: " + swordFile.path());
            } else {
                Gdx.app.error("GameScreen", "Sword sound file not found: " + swordFile.path());
                swordSound = null;
            }
        } catch (Exception e) {
            Gdx.app.error("GameScreen", "Could not load sword sound: " + e.getMessage());
            e.printStackTrace();
            swordSound = null;
        }
        
        try {
            com.badlogic.gdx.files.FileHandle runFile = Gdx.files.internal("run.mp3");
            if (runFile.exists()) {
                runSound = Gdx.audio.newSound(runFile);
                Gdx.app.log("GameScreen", "Run sound loaded successfully from: " + runFile.path());
            } else {
                Gdx.app.error("GameScreen", "Run sound file not found: " + runFile.path());
                runSound = null;
            }
        } catch (Exception e) {
            Gdx.app.error("GameScreen", "Could not load run sound: " + e.getMessage());
            e.printStackTrace();
            runSound = null;
        }
    }

    /**
     * Загружает иконки для джойстиков из items.png
     */
    private void loadJoystickIcons() {
        Texture itemsTexture = loadTexture("items.png", Color.WHITE);

        // items.png: 11 колонок, 32x32 тайлы, всего 286 тайлов
        // Ищем подходящие иконки:
        // - Меч для атаки (правый джойстик)
        // - Стрелка/движение для движения (левый джойстик)
        // - Кувырок/акробатика для деша (кнопка)

        int tileSize = 32;
        int columns = 11;

        // Иконка атаки (меч) - тайл 0 (обычно меч в начале спрайт-листа)
        int attackTileX = 0 % columns;
        int attackTileY = 0 / columns;
        attackIcon = new TextureRegion(itemsTexture,
            attackTileX * tileSize,
            attackTileY * tileSize,
            tileSize,
            tileSize
        );

        // Иконка движения (стрелка/ноги) - тайл 1 или ищем стрелку дальше
        // Попробуем тайл 1, если не подходит - можно изменить
        int moveTileX = 1 % columns;
        int moveTileY = 1 / columns;
        movementIcon = new TextureRegion(itemsTexture,
            moveTileX * tileSize,
            moveTileY * tileSize,
            tileSize,
            tileSize
        );

        // Иконка деша (кувырок/акробатика) - ищем подходящий тайл
        // Пробуем разные тайлы, где могут быть акробатические предметы
        // Тайл 22 (примерно 2-я строка, колонка 0) - часто там бывают стрелки/акробатика
        // Или тайл 33, 44, 55 - можно попробовать разные варианты
        int dashTileIndex = 22; // Начинаем с тайла 22, можно изменить если не подходит
        int dashTileX = dashTileIndex % columns;
        int dashTileY = dashTileIndex / columns;
        dashIcon = new TextureRegion(itemsTexture,
            dashTileX * tileSize,
            dashTileY * tileSize,
            tileSize,
            tileSize
        );

        // Устанавливаем иконки на джойстики
        movementJoystick.setIcon(movementIcon); // Левый - движение
        attackJoystick.setIcon(attackIcon); // Правый - меч (атака)
        dashButton.setIcon(dashIcon); // Кнопка - кувырок
    }

    /**
     * Исправляет фильтрацию текстур тайлов для устранения линий между тайлами.
     * Устанавливает TextureFilter.Nearest для всех текстур тайлов.
     */
    private void fixTileTextureFiltering(TiledMap map) {
        // Используем Set для хранения уже обработанных текстур, чтобы не обрабатывать одну текстуру дважды
        java.util.Set<Texture> processedTextures = new java.util.HashSet<>();
        
        // Проходим по всем слоям карты и получаем текстуры из тайлов
        for (MapLayer layer : map.getLayers()) {
            if (layer instanceof com.badlogic.gdx.maps.tiled.TiledMapTileLayer) {
                com.badlogic.gdx.maps.tiled.TiledMapTileLayer tiledLayer = (com.badlogic.gdx.maps.tiled.TiledMapTileLayer) layer;
                for (int x = 0; x < tiledLayer.getWidth(); x++) {
                    for (int y = 0; y < tiledLayer.getHeight(); y++) {
                        com.badlogic.gdx.maps.tiled.TiledMapTileLayer.Cell cell = tiledLayer.getCell(x, y);
                        if (cell != null && cell.getTile() != null) {
                            TiledMapTile tile = cell.getTile();
                            if (tile.getTextureRegion() != null) {
                                Texture texture = tile.getTextureRegion().getTexture();
                                if (texture != null && !processedTextures.contains(texture)) {
                                    texture.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
                                    processedTextures.add(texture);
                                }
                            }
                        }
                    }
                }
            }
        }
        
        // Также проходим по всем тайлсетам и пытаемся получить текстуры напрямую
        // Пробуем получить тайлы через широкий диапазон ID (обычно тайлы начинаются с 1)
        for (int i = 1; i < 10000; i++) {
            TiledMapTile tile = map.getTileSets().getTile(i);
            if (tile != null && tile.getTextureRegion() != null) {
                Texture texture = tile.getTextureRegion().getTexture();
                if (texture != null && !processedTextures.contains(texture)) {
                    texture.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
                    processedTextures.add(texture);
                }
            } else if (tile == null && i > 1000) {
                // Если подряд много null тайлов, прекращаем поиск
                break;
            }
        }
    }

    /**
     * Вспомогательный метод для загрузки текстуры или создания плейсхолдера.
     */
    private Texture loadTexture(String path, Color placeholderColor) {
        FileHandle file = Gdx.files.internal(path);
        if (file.exists()) {
            return new Texture(file);
        } else {
            Gdx.app.error("Asset Loader", "Texture not found at: " + path + ". Creating placeholder.");
            return createPlaceholderTexture(placeholderColor, 1, 1);
        }
    }

    /**
     * Создает текстуру-плейсхолдер заданного цвета.
     */
    private Texture createPlaceholderTexture(Color color, int width, int height) {
        com.badlogic.gdx.graphics.Pixmap pixmap = new com.badlogic.gdx.graphics.Pixmap(width, height, com.badlogic.gdx.graphics.Pixmap.Format.RGBA8888);
        pixmap.setColor(color);
        pixmap.fill();
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }

    // spawn resolution moved to SpawnSystem
    private void updateTriggerState() {
        combatSystem.updateFrameCounter(frameCounter);
        combatSystem.updateTriggerState(playerBody);
    }
    private void updateCombat(float delta) {
        combatSystem.updateFrameCounter(frameCounter);
        boolean playerIsAttacking = currentAction == Action.ATTACK;
        boolean playerIsDashing = dashTimer > 0; // Иммунитет к урону во время деша
        CombatSystem.DamageResult dmg = combatSystem.update(
            delta,
            playerBody,
            playerIsAttacking,
            attackTimer,
            ATTACK_DURATION_FIXED,
            attackDirection,
            playerDamage,
            Constants.PLAYER_KNOCKBACK_STRENGTH,
            playerIsDashing
        );
        if (dmg.hpDelta != 0) {
            currentHealth = Math.max(0, Math.min(maxHealth, currentHealth + dmg.hpDelta));
            playerState.setCurrentHealth(currentHealth); // Сохраняем в PlayerState
            damageEffectTimer = DAMAGE_EFFECT_DURATION;
            
            // Воспроизводим звук получения урона, если урон отрицательный (игрок получил урон)
            if (dmg.hpDelta < 0) {
                if (damageSound != null) {
                    float volume = MainMenuScreen.getMusicVolume();
                    long soundId = damageSound.play(volume);
                    Gdx.app.log("GameScreen", "Damage sound played with volume: " + volume + ", soundId: " + soundId);
                } else {
                    Gdx.app.error("GameScreen", "Damage sound is null! Cannot play sound.");
                }
            }
            
            if (dmg.knockback != null) {
                playerBody.setLinearVelocity(dmg.knockback);
                playerKnockbackTimer = PLAYER_KNOCKBACK_DURATION;
            }
        }
        
        // Воспроизводим звук удара мечом, если был нанесен удар по зомби
        if (dmg.hitZombie) {
            if (swordSound != null) {
                float volume = MainMenuScreen.getMusicVolume();
                long soundId = swordSound.play(volume);
                Gdx.app.log("GameScreen", "Sword sound played with volume: " + volume + ", soundId: " + soundId);
            } else {
                Gdx.app.error("GameScreen", "Sword sound is null! Cannot play sound.");
            }
        }

        // Проверяем убитых зомби и выдаем награды
        Array<Vector2> killedZombies = combatSystem.getKilledZombiesThisFrame();

        if (killedZombies.size > 0) {
            Gdx.app.log("GameScreen", "Found " + killedZombies.size + " killed zombies this frame - processing rewards...");
        }

        // Создаем копию массива, чтобы не было проблем с изменением во время итерации
        Array<Vector2> killedZombiesCopy = new Array<>(killedZombies);

        for (Vector2 zombiePos : killedZombiesCopy) {
            Gdx.app.log("GameScreen", "=== Processing killed zombie at: " + zombiePos + " on map: " + currentMapFileName + " ===");

            // ВСЕГДА выдаем опыт и монеты при убийстве зомби (на любой карте)
            // Опыт за убийство зомби
            float expGain = 2f;
            currentExp += expGain;
            playerState.addExp(expGain); // Сохраняем в PlayerState
            playerState.setCurrentExp(currentExp); // Синхронизируем
            Gdx.app.log("GameScreen", "EXP gained: " + expGain + ", Total: " + currentExp);

            // Проверка повышения уровня
            while (currentExp >= nextLevelExp) {
                currentExp -= nextLevelExp;
                playerLevel++;
                nextLevelExp = 10f * playerLevel; // Увеличиваем требуемый опыт
                maxHealth += 50f; // Увеличиваем максимальное здоровье
                currentHealth = maxHealth; // Восстанавливаем здоровье

                // Сохраняем в PlayerState
                playerState.setPlayerLevel(playerLevel);
                playerState.setCurrentExp(currentExp);
                playerState.setNextLevelExp(nextLevelExp);
                playerState.setMaxHealth(maxHealth);
                playerState.setCurrentHealth(currentHealth);

                Gdx.app.log("GameScreen", "Level up! New level: " + playerLevel);
            }

            // ВСЕГДА выпадают монеты (1-3 монеты)
            int coinsAmount = 1 + MathUtils.random(2);
            Gdx.app.log("GameScreen", "Adding " + coinsAmount + " coins at position: " + zombiePos);
            coinSystem.addCoins(coinsAmount, zombiePos);
            playerState.addCoins(coinsAmount); // Сохраняем в PlayerState

            // ВСЕГДА выпадает предмет при убийстве зомби
            Item droppedItem = generateRandomItem();
            if (droppedItem != null) {
                Gdx.app.log("GameScreen", "Dropping item: " + droppedItem.getName() + " at position: " + zombiePos);
                itemDropSystem.addItem(droppedItem, zombiePos);
            } else {
                Gdx.app.log("GameScreen", "ERROR: No item dropped (this should not happen!)");
            }

            // Обновляем прогресс квестов на любой карте
            Gdx.app.log("GameScreen", "Zombie killed, updating quests...");
            questSystem.onZombieKilled();
        }

        // Очищаем список убитых зомби после обработки
        if (killedZombiesCopy.size > 0) {
            combatSystem.clearKilledZombies();
        }

        // Проверяем, все ли зомби убиты на кладбище (завершение квеста)
        // ВАЖНО: Проверяем ПОСЛЕ очистки убитых зомби, чтобы зомби успели удалиться из списка
        if ("leftchorch.tmx".equals(currentMapFileName) && combatSystem.isCombatStarted()) {
            int zombieCount = combatSystem.getZombieCount();
            boolean allKilled = combatSystem.areAllZombiesKilled();

            if (frameCounter % 60 == 0) {
                Gdx.app.log("GameScreen", "Cemetery combat check - Zombies: " + zombieCount + ", All killed: " + allKilled);
            }

            if (allKilled && zombieCount == 0) {
                // Все зомби убиты - запускаем эффект завершения квеста (только один раз)
                if (!questFlashTriggered && questCompleteFlashTimer <= 0) {
                    questCompleteFlashTimer = QUEST_COMPLETE_FLASH_DURATION;
                    questFlashTriggered = true; // Помечаем, что вспышка уже была запущена
                    Gdx.app.log("GameScreen", "*** *** *** All zombies killed! Quest completed! *** *** ***");

                    // Завершаем квест "Catch the Marauders" если он активен
                    boolean maraudersQuestWasActive = false;
                    for (Quest quest : questSystem.getActiveQuests()) {
                        if (quest.getTitle().equals("Catch the Marauders")) {
                            // Убеждаемся, что квест выполнен
                            if (quest.getStatus() == Quest.QuestStatus.IN_PROGRESS) {
                                while (quest.getCurrentKills() < quest.getTargetKills()) {
                                    quest.addKill();
                                }
                                maraudersQuestWasActive = true;
                                Gdx.app.log("GameScreen", "Quest 'Catch the Marauders' completed! Status: " + quest.getStatus());
                            } else if (quest.getStatus() == Quest.QuestStatus.COMPLETED) {
                                // Квест уже завершен
                                maraudersQuestWasActive = true;
                                Gdx.app.log("GameScreen", "Quest 'Catch the Marauders' was already completed");
                            }
                        }
                    }

                    // Автоматически создаем квест "Go to Guild" после завершения "Catch the Marauders"
                    if (maraudersQuestWasActive) {
                        // Проверяем, нет ли уже такого квеста
                        boolean hasGoToGuildQuest = false;
                        for (Quest q : questSystem.getActiveQuests()) {
                            if (q.getTitle().equals("Go to Guild") || q.getTitle().equals("Return to Guild")) {
                                hasGoToGuildQuest = true;
                                break;
                            }
                        }

                        if (!hasGoToGuildQuest) {
                            Quest goToGuildQuest = new Quest("quest_go_to_guild", "Go to Guild",
                                "Return to the guild and talk to the people there.", 0);
                            goToGuildQuest.takeQuest(); // Сразу берем квест
                            questSystem.addQuest(goToGuildQuest);
                            Gdx.app.log("GameScreen", "Automatically created and activated quest: Go to Guild");
                        }
                    }

                    // Завершаем бой, чтобы можно было выйти с кладбища
                    if (combatSystem.isCombatStarted()) {
                        combatSystem.endCombat();
                        Gdx.app.log("GameScreen", "Combat ended - player can now leave cemetery");
                    }

                    // Воспроизводим звук рога (если есть файл)
                    try {
                        com.badlogic.gdx.audio.Sound hornSound = Gdx.audio.newSound(Gdx.files.internal("horn.ogg"));
                        if (hornSound != null) {
                            hornSound.play();
                            Gdx.app.log("GameScreen", "Horn sound played");
                        }
                    } catch (Exception e) {
                        Gdx.app.log("GameScreen", "Could not play horn sound: " + e.getMessage());
                    }
                }
            } else {
                // Если зомби еще есть, сбрасываем флаг (на случай если бой начался заново)
                if (zombieCount > 0) {
                    questFlashTriggered = false;
                }
            }
        }
    }

    /**
     * Создает квест для NPC в зависимости от его имени и сюжета
     */
    private Quest createQuestForNPC(String npcName, String questId, String currentMap) {
        // Определяем квест по имени NPC и карте
        if (npcName != null) {
            String nameLower = npcName.toLowerCase();
            String mapLower = currentMap != null ? currentMap.toLowerCase() : "";

            // Квест для гильдии (gildia) - квест на убийство 5 зомби
            if (mapLower.contains("gildia") || nameLower.contains("gildia") ||
                nameLower.contains("гильдия") || nameLower.contains("guild")) {
                Quest quest = new Quest(questId, "Catch the Marauders",
                    "Complete our task and we will tell you where they are. Marauders have been frequenting the cemetery. Go and catch them.", 5);
                quest.setTargetKills(5);
                Gdx.app.log("GameScreen", "Created guild quest: Catch the Marauders");
                return quest;
            }

            // NPC на карте hostels (рядом с кроватью) - говорит про гильдию
            if (mapLower.contains("hostel") || mapLower.contains("hostels")) {
                // Если это не гильдия, то это NPC рядом с кроватью
                if (!nameLower.contains("gildia") && !nameLower.contains("гильдия") && !nameLower.contains("guild")) {
                    Quest quest = new Quest(questId, "Find Your Team",
                        "Your teammates went to the guild. Go to the guild and find them there.", 0);
                    Gdx.app.log("GameScreen", "Created hostel quest (go to guild) for NPC: " + npcName);
                    return quest;
                }
            }

            // Квест для полковника (polkovnik)
            if (nameLower.contains("polkovnik") || nameLower.contains("полковник") || nameLower.contains("colonel")) {
                Quest quest = new Quest(questId, "Find Your Team",
                    "Find our guys. They seem to have gone to the guild. Go and see where they might be.", 0);
                Gdx.app.log("GameScreen", "Created polkovnik quest: Find Your Team");
                return quest;
            }
            // Квест для повара
            else if (nameLower.contains("povar") || nameLower.contains("повар") || nameLower.contains("cook")) {
                return new Quest(questId, "Help the Cook",
                    "The cook needs ingredients for the team's dinner. Collect 5 units of food.", 5);
            }
        }

        // Квест по умолчанию для других карт
        if (currentMap != null && currentMap.toLowerCase().contains("hostel")) {
            // На карте hostels - квест пойти в гильдию
            Gdx.app.log("GameScreen", "Created default hostel quest for NPC: " + npcName);
            return new Quest(questId, "Find Your Team",
                "Your teammates went to the guild. Go to the guild and find them there.", 0);
        }

        // Квест по умолчанию для других карт
        Gdx.app.log("GameScreen", "Created default quest for NPC: " + npcName);
        return new Quest(questId, "Guild Quest",
            "Complete the guild quest: kill 5 zombies at the cemetery.", 5);
    }

    /**
     * Получает диалог для NPC в зависимости от его имени и квеста
     * Теперь поддерживает реплики как от NPC, так и от игрока
     */
    private java.util.List<DialogueLine> getDialogueForNPC(NPC npc) {
        java.util.List<DialogueLine> dialogueLines = new java.util.ArrayList<>();
        String npcName = npc.getName().toLowerCase();
        Quest quest = npc.getQuest();

        // Проверяем, есть ли квест уже в активных квестах
        Quest activeQuest = null;
        if (quest != null) {
            for (Quest q : questSystem.getActiveQuests()) {
                if (q.getTitle().equals(quest.getTitle())) {
                    activeQuest = q;
                    break;
                }
            }
        }

        // Диалог для полковника
        if (npcName.contains("polkovnik") || npcName.contains("полковник") || npcName.contains("colonel")) {
            // Проверяем, есть ли квест "Tell the colonel what happened"
            boolean hasTellQuest = false;
            Quest tellQuest = null;
            for (Quest q : questSystem.getActiveQuests()) {
                if (q.getTitle().equals("Tell the colonel what happened")) {
                    hasTellQuest = true;
                    tellQuest = q;
                    break;
                }
            }

            // Если мы на liftsea и квест активен, полковник должен говорить фразы про liftsea
            if ("liftsea.tmx".equals(currentMapFileName) && hasTellQuest && tellQuest != null && tellQuest.getStatus() == Quest.QuestStatus.IN_PROGRESS) {
                // На liftsea полковник говорит фразы про странную жизнь людей
                // Если рыба еще не появилась, показываем первый диалог
                if (fishBody == null && !fishCombatStarted) {
                    dialogueLines.add(new DialogueLine("I've been walking around and noticed that people here live very strangely.", DialogueLine.Speaker.NPC));
                    dialogueLines.add(new DialogueLine("There's no light on the streets at night. This is somehow suspicious.", DialogueLine.Speaker.NPC));
                    dialogueLines.add(new DialogueLine("What did you find out?", DialogueLine.Speaker.NPC));
                    // Добавляем реплику игрока
                    dialogueLines.add(new DialogueLine("I found out that there's something strange happening here. People are afraid to go out at night.", DialogueLine.Speaker.PLAYER));
                    // Устанавливаем флаг для второго диалога
                    pendingColonelDialogueResponse = true;
                } else {
                    // Рыба уже появилась или бой начался - показываем другой диалог
                    dialogueLines.add(new DialogueLine("Be careful! The fish is dangerous!", DialogueLine.Speaker.NPC));
                    return dialogueLines;
                }
                return dialogueLines;
            } else if (hasTellQuest && tellQuest != null && tellQuest.getStatus() == Quest.QuestStatus.IN_PROGRESS) {
                // Квест "Tell the colonel what happened" активен, но мы НЕ на liftsea - начинаем диалог и телепортацию
                dialogueLines.add(new DialogueLine("Let's go to the pier, let's sit there.", DialogueLine.Speaker.NPC));
                // Телепортация будет инициирована после завершения диалога
                return dialogueLines;
            } else if (activeQuest != null && activeQuest.getStatus() == Quest.QuestStatus.IN_PROGRESS) {
                // Квест уже взят - говорим идти работать
                dialogueLines.add(new DialogueLine("What are you standing around for? Go work!", DialogueLine.Speaker.NPC));
                return dialogueLines;
            } else {
                // Первый разговор
                dialogueLines.add(new DialogueLine("Hello, soldier!", DialogueLine.Speaker.NPC));
                dialogueLines.add(new DialogueLine("Find our guys. They seem to have gone to the guild.", DialogueLine.Speaker.NPC));
                dialogueLines.add(new DialogueLine("Go and see where they might be.", DialogueLine.Speaker.NPC));
                // Добавляем реплику игрока
                dialogueLines.add(new DialogueLine("I'll find them, sir!", DialogueLine.Speaker.PLAYER));
                return dialogueLines;
            }
        }

        // Диалог для NPC в гильдии
        if (quest != null && quest.getTitle().equals("Catch the Marauders")) {
            if (activeQuest != null && activeQuest.getStatus() == Quest.QuestStatus.COMPLETED) {
                // После выполнения квеста
                dialogueLines.add(new DialogueLine("There were zombies?!", DialogueLine.Speaker.NPC));
                dialogueLines.add(new DialogueLine("Well, it's good that everything is over.", DialogueLine.Speaker.NPC));
                dialogueLines.add(new DialogueLine("Here's your reward.", DialogueLine.Speaker.NPC));
                dialogueLines.add(new DialogueLine("Your friends went to the king...", DialogueLine.Speaker.NPC));
                dialogueLines.add(new DialogueLine("(whispering) The king is not very kind to us.", DialogueLine.Speaker.NPC));
                // Добавляем реплику игрока
                dialogueLines.add(new DialogueLine("Thank you for the information. I'll go find them.", DialogueLine.Speaker.PLAYER));
                return dialogueLines;
            } else if (activeQuest != null && activeQuest.getStatus() == Quest.QuestStatus.IN_PROGRESS) {
                // Квест уже взят - говорим идти работать
                dialogueLines.add(new DialogueLine("What are you standing around for? Go work!", DialogueLine.Speaker.NPC));
                return dialogueLines;
            } else {
                // Первый разговор
                dialogueLines.add(new DialogueLine("Hello, traveler!", DialogueLine.Speaker.NPC));
                dialogueLines.add(new DialogueLine("You haven't seen a group of guys, have you?", DialogueLine.Speaker.NPC));
                dialogueLines.add(new DialogueLine("Complete our task and we will tell you where they are.", DialogueLine.Speaker.NPC));
                dialogueLines.add(new DialogueLine("Marauders have been frequenting the cemetery. Go and catch them.", DialogueLine.Speaker.NPC));
                // Добавляем реплику игрока
                dialogueLines.add(new DialogueLine("I'll help you with that. What do you need me to do?", DialogueLine.Speaker.PLAYER));
                return dialogueLines;
            }
        }

        // Стандартный диалог
        if (activeQuest != null && activeQuest.getStatus() == Quest.QuestStatus.IN_PROGRESS) {
            // Квест уже взят - говорим идти работать
            dialogueLines.add(new DialogueLine("What are you standing around for? Go work!", DialogueLine.Speaker.NPC));
            return dialogueLines;
        } else if (activeQuest != null && activeQuest.getStatus() == Quest.QuestStatus.COMPLETED) {
            // Квест выполнен - можно сдать
            dialogueLines.add(new DialogueLine("You've completed the quest! Here's your reward.", DialogueLine.Speaker.NPC));
            // Добавляем реплику игрока
            dialogueLines.add(new DialogueLine("Thank you!", DialogueLine.Speaker.PLAYER));
            return dialogueLines;
        } else {
            // Первый разговор - выдаем квест
            dialogueLines.add(new DialogueLine("Hello! I am " + npc.getName() + ".", DialogueLine.Speaker.NPC));
            dialogueLines.add(new DialogueLine("I have a quest for you.", DialogueLine.Speaker.NPC));
            if (quest != null && quest.getTargetKills() > 0) {
                dialogueLines.add(new DialogueLine("Kill " + quest.getTargetKills() + " zombies and return to me.", DialogueLine.Speaker.NPC));
            } else {
                dialogueLines.add(new DialogueLine("Complete the quest and return to me.", DialogueLine.Speaker.NPC));
            }
            // Добавляем реплику игрока
            dialogueLines.add(new DialogueLine("I'll do my best!", DialogueLine.Speaker.PLAYER));
            return dialogueLines;
        }
    }

    /**
     * Генерирует случайный предмет для выпадения
     */
    private Item generateRandomItem() {
        // Список возможных предметов для выпадения
        Item[] possibleItems = {
            new Item(101, "Small Potion", Item.ItemType.CONSUMABLE),
            new Item(102, "Iron Ore", Item.ItemType.MATERIAL),
            new Item(103, "Zombie Bone", Item.ItemType.MATERIAL),
            new Item(104, "Health Potion", Item.ItemType.CONSUMABLE),
            new Item(105, "Rusty Sword", Item.ItemType.SWORD)
        };

        // 100% шанс выпадения предмета (для тестирования, можно изменить на 70%)
        int chance = MathUtils.random(100);
        Gdx.app.log("GameScreen", "Item drop chance roll: " + chance);
        if (chance < 100) { // Всегда выпадает
            Item selectedItem = possibleItems[MathUtils.random(possibleItems.length - 1)];
            Gdx.app.log("GameScreen", "Selected item: " + selectedItem.getName());
            return selectedItem;
        }
        return null;
    }

    /**
     * Проверяет, находится ли зомби в конусе атаки игрока (треугольник).
     */


    /**
     * Проверяет, находится ли игрок в конусе атаки зомби (треугольник).
     */


    /**
     * Определяет, какие слои карты должны быть рендерены до (background) и после (foreground) игрока.
     */
    // layer rendering indices moved to LayerSetup

    /**
     * Загружает все спрайт-листы.
     */
    private void loadAnimations() {
        float[] outSize = new float[] { playerWidth, playerHeight };
        animations = AnimationLoader.load(this::loadTexture, PPM, getAdaptivePlayerScale(), outSize);
        if (playerWidth == 0 || playerHeight == 0) {
            playerWidth = outSize[0];
            playerHeight = outSize[1];
        }
    }

    /**
     * Создает динамическое тело Box2D для персонажа в заданной позиции.
     * АПТИМИЗАЦИЯ: Использование setAsOrientedBox для точного хитбокса.
     */


    /**
     * Создает статические тела Box2D из слоя объектов Tiled Map.
     */


    /**
     * Загружает NPC с карты и создает квесты.
     */
    private void loadNPCs() {
        // Пробуем найти слой npcs или NPS (на карте hostels слой называется NPS)
        MapLayer npcLayer = map.getLayers().get("npcs");
        if (npcLayer == null) {
            npcLayer = map.getLayers().get("NPS");
        }
        if (npcLayer == null) return;

        for (MapObject object : npcLayer.getObjects()) {
            if (object instanceof RectangleMapObject) {
                Rectangle rect = ((RectangleMapObject) object).getRectangle();
                Vector2 npcPos = new Vector2(
                    (rect.x + rect.width / 2) / PPM,
                    (rect.y + rect.height / 2) / PPM
                );

                String npcName = object.getName();
                if (npcName == null) npcName = "NPC";

                Gdx.app.log("GameScreen", "Loading NPC: " + npcName + " on map: " + currentMapFileName);

                // Создаем квест для NPC в зависимости от имени и карты
                String questId = "quest_" + npcName;
                Quest quest = createQuestForNPC(npcName, questId, currentMapFileName);

                // Загружаем спрайт для NPC на основе его имени
                TextureRegion npcSprite = loadNPCSprite(npcName);

                NPC npc = new NPC(world, npcPos, "npc_" + npcName, npcName, quest, npcSprite);
                // Устанавливаем размер спрайта (примерно как у игрока)
                npc.setSpriteSize((SPRITE_WIDTH_PIXELS / PPM) * getAdaptivePlayerScale(), (SPRITE_HEIGHT_PIXELS / PPM) * getAdaptivePlayerScale());
                questSystem.addNPC(npc);
            }
        }
    }

    /**
     * Загружает спрайт для NPC на основе его имени
     * Каждый NPC получает уникальный спрайт
     * 
     * ============================================
     * ИНСТРУКЦИЯ: ГДЕ ВСТАВИТЬ СКИНЫ ДЛЯ NPC
     * ============================================
     * 
     * Чтобы добавить скин для конкретного NPC, добавьте новый блок if/else if в этом методе.
     * 
     * Пример:
     * 
     * } else if (npcNameLower.contains("polkovnik") || npcNameLower.contains("полковник")) {
     *     // Скин для полковника
     *     npcTexture = loadTexture("polkovnik.png", new Color(1f, 1f, 1f, 1f));
     *     tileX = 0; tileY = 0; // Координаты тайла в спрайт-листе (если используется тайл-лист)
     * 
     * } else if (npcNameLower.contains("gildia") || npcNameLower.contains("гильдия")) {
     *     // Скин для NPC в гильдии
     *     npcTexture = loadTexture("guild_npc.png", new Color(1f, 1f, 1f, 1f));
     *     tileX = 0; tileY = 0;
     * 
     * Параметры:
     * - npcNameLower.contains("имя") - проверка имени NPC (регистр не важен)
     * - loadTexture("имя_файла.png", Color) - загрузка текстуры из папки assets/
     * - tileX, tileY - координаты тайла в спрайт-листе (если используется тайл-лист)
     *   Если у вас отдельный файл для каждого NPC, используйте tileX = 0, tileY = 0
     * 
     * Файлы текстур должны находиться в папке: assets/
     */
    private TextureRegion loadNPCSprite(String npcName) {
        if (npcName == null) npcName = "NPC";
        String npcNameLower = npcName.toLowerCase();

        Texture npcTexture = null;
        int tileX = 0, tileY = 0;
        int tileSize = 16; // Размер тайла в пикселях

        // ============================================
        // ВСТАВЬТЕ СКИНЫ ДЛЯ ВАШИХ NPC ЗДЕСЬ:
        // ============================================
        
        // Пример: Скин для полковника
        if (npcNameLower.contains("polkovnik") || npcNameLower.contains("полковник") || npcNameLower.contains("colonel")) {
            // ЗАМЕНИТЕ "rogues.png" на имя вашего файла скина для полковника
            // Например: "polkovnik.png" или "colonel_sprite.png"
            npcTexture = loadTexture("rogues.png", new Color(0.5f, 0.3f, 0.2f, 1f));
            tileX = 0; tileY = 0; // Координаты тайла (если используется тайл-лист)
        }
        // Пример: Скин для NPC в гильдии
        else if (npcNameLower.contains("gildia") || npcNameLower.contains("гильдия") || npcNameLower.contains("guild")) {
            // ЗАМЕНИТЕ "rogues.png" на имя вашего файла скина для NPC в гильдии
            npcTexture = loadTexture("rogues.png", new Color(0.4f, 0.4f, 0.6f, 1f));
            tileX = 0; tileY = 0;
        }
        // Добавьте здесь другие NPC по аналогии:
        // else if (npcNameLower.contains("имя_вашего_npc")) {
        //     npcTexture = loadTexture("имя_файла_скина.png", new Color(1f, 1f, 1f, 1f));
        //     tileX = 0; tileY = 0;
        // }
        
        // ============================================
        // Существующие примеры (можно оставить или изменить):
        // ============================================
        else if (npcNameLower.contains("rogue") || npcNameLower.contains("thief") || npcNameLower.contains("bandit")) {
            npcTexture = loadTexture("rogues.png", new Color(0.5f, 0.3f, 0.2f, 1f));
            tileX = 0; tileY = 0; // Первый тайл из rogues.png
        } else if (npcNameLower.contains("monster") || npcNameLower.contains("beast")) {
            npcTexture = loadTexture("monsters.png", new Color(0.8f, 0.2f, 0.2f, 1f));
            tileX = 0; tileY = 0;
        } else if (npcNameLower.contains("animal") || npcNameLower.contains("pet")) {
            npcTexture = loadTexture("animals.png", new Color(0.2f, 0.6f, 0.2f, 1f));
            tileX = 0; tileY = 0;
        } else if (npcNameLower.contains("knight") || npcNameLower.contains("warrior")) {
            npcTexture = loadTexture("knight_win.png", new Color(0.3f, 0.3f, 0.8f, 1f));
            tileX = 0; tileY = 0;
        } else {
            // По умолчанию используем rogues.png или создаем плейсхолдер
            npcTexture = loadTexture("rogues.png", new Color(0.4f, 0.4f, 0.6f, 1f));
            tileX = 0; tileY = 0;
        }

        // Если текстура загружена, создаем TextureRegion
        if (npcTexture != null) {
            // Если текстура меньше тайла, используем всю текстуру
            if (npcTexture.getWidth() < tileSize || npcTexture.getHeight() < tileSize) {
                return new TextureRegion(npcTexture);
            }
            // Иначе вырезаем тайл
            return new TextureRegion(npcTexture, tileX * tileSize, tileY * tileSize, tileSize, tileSize);
        }

        return null; // Если не удалось загрузить, вернем null (будет использован fallback круг)
    }

    /**
     * Загружает зоны телепортации из слоев карты.
     */
    private void loadTeleportZones() {
        teleportZones = new Array<>();

        // Зоны для карты hostels
        if ("hostels.tmx".equals(currentMapFileName)) {
            MapLayer tpLayer = map.getLayers().get("tp");
            if (tpLayer != null) {
                for (MapObject object : tpLayer.getObjects()) {
                    if (object instanceof RectangleMapObject) {
                        Rectangle rect = ((RectangleMapObject) object).getRectangle();
                        Rectangle worldRect = new Rectangle(
                            rect.x / PPM, rect.y / PPM,
                            rect.width / PPM, rect.height / PPM
                        );
                        teleportZones.add(new TeleportZone(worldRect, "mapmidl2.tmx", false, "tp"));
                    }
                }
            }
        }

        // Зоны для карты gildia (телепорт обратно на mapmidl2)
        if ("gildia.tmx".equals(currentMapFileName)) {
            MapLayer tpLayer = map.getLayers().get("tp");
            if (tpLayer != null) {
                Gdx.app.log("TeleportDebug", "Loading teleport zone from gildia to mapmidl2");
                for (MapObject object : tpLayer.getObjects()) {
                    if (object instanceof RectangleMapObject) {
                        Rectangle rect = ((RectangleMapObject) object).getRectangle();
                        Rectangle worldRect = new Rectangle(
                            rect.x / PPM, rect.y / PPM,
                            rect.width / PPM, rect.height / PPM
                        );
                        teleportZones.add(new TeleportZone(worldRect, "mapmidl2.tmx", false, "tp"));
                        Gdx.app.log("TeleportDebug", "Added teleport zone from gildia to mapmidl2");
                    }
                }
            }
        }

        // Зоны для карты market (телепорт обратно на mapmidl2)
        if ("market.tmx".equals(currentMapFileName)) {
            MapLayer tpLayer = map.getLayers().get("tp");
            if (tpLayer != null) {
                Gdx.app.log("TeleportDebug", "Loading teleport zone from market to mapmidl2");
                for (MapObject object : tpLayer.getObjects()) {
                    if (object instanceof RectangleMapObject) {
                        Rectangle rect = ((RectangleMapObject) object).getRectangle();
                        Rectangle worldRect = new Rectangle(
                            rect.x / PPM, rect.y / PPM,
                            rect.width / PPM, rect.height / PPM
                        );
                        teleportZones.add(new TeleportZone(worldRect, "mapmidl2.tmx", false, "tp"));
                        Gdx.app.log("TeleportDebug", "Added teleport zone from market to mapmidl2");
                    }
                }
            }
        }

        // Зоны для карты mapmidl2 (требуют подтверждения)
        if ("mapmidl2.tmx".equals(currentMapFileName)) {
            String[] confirmationZones = {"tpgildia", "tpmarket", "tphostel"};
            for (String zoneName : confirmationZones) {
                MapLayer layer = map.getLayers().get(zoneName);
                if (layer != null) {
                    Gdx.app.log("TeleportDebug", "Loading confirmation zone: " + zoneName);
                    for (MapObject object : layer.getObjects()) {
                        if (object instanceof RectangleMapObject) {
                            Rectangle rect = ((RectangleMapObject) object).getRectangle();
                            Rectangle worldRect = new Rectangle(
                                rect.x / PPM, rect.y / PPM,
                                rect.width / PPM, rect.height / PPM
                            );
                            // Определяем целевую карту по имени зоны
                            String targetMap = "mapmidl2.tmx"; // По умолчанию
                            if (zoneName.equals("tpgildia")) {
                                targetMap = "gildia.tmx";
                            } else if (zoneName.equals("tpmarket")) {
                                targetMap = "market.tmx";
                            } else if (zoneName.equals("tphostel")) {
                                targetMap = "hostels.tmx";
                            }
                            TeleportZone zone = new TeleportZone(worldRect, targetMap, true, zoneName);
                            teleportZones.add(zone);
                            Gdx.app.log("TeleportDebug", "Added confirmation zone: " + zoneName + " -> " + targetMap + ", requiresConfirmation: " + zone.requiresConfirmation);
                        }
                    }
                } else {
                    Gdx.app.log("TeleportDebug", "Layer not found: " + zoneName);
                }
            }
        }

        // Старые зоны телепортации (tpleft, tpright и т.д.) - работают на всех картах
        // На mapmidl2 они работают параллельно с зонами с подтверждением
        String[] tpLayers = {"tpleft", "tpright", "tpdownone", "tpdowntwo", "tple", "tplesea", "tpback", "tprg"};
        for (String layerName : tpLayers) {
            MapLayer layer = map.getLayers().get(layerName);
            if (layer == null) {
                continue;
            }

            com.badlogic.gdx.maps.MapObjects objects = layer.getObjects();
            if (objects == null) continue;

            String targetMap;

            // Определение целевой карты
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

            for (MapObject object : objects) {
                if (object instanceof RectangleMapObject) {
                    Rectangle rect = ((RectangleMapObject) object).getRectangle();
                    Rectangle worldRect = new Rectangle(
                        rect.x / PPM, rect.y / PPM,
                        rect.width / PPM, rect.height / PPM
                    );
                    // Старые зоны не требуют подтверждения (кроме зон с подтверждением, которые уже загружены выше)
                    teleportZones.add(new TeleportZone(worldRect, targetMap, false, layerName));
                    Gdx.app.log("TeleportDebug", "Added teleport zone: " + layerName + " -> " + targetMap);
                }
            }
        }
    }

    /**
     * Загружает специальные объекты для карты liftsea (полковник, рыба, зона cfish)
     */
    private void loadLiftseaSpecialObjects() {
        // Ищем спавн-точки для полковника, рыбы и зону cfish
        MapLayer spawnLayer = map.getLayers().get("spawn");
        if (spawnLayer == null) {
            spawnLayer = map.getLayers().get("start");
            Gdx.app.log("GameScreen", "spawn layer not found, trying start layer");
        } else {
            Gdx.app.log("GameScreen", "Found spawn layer with " + spawnLayer.getObjects().getCount() + " objects");
        }

        Vector2 colonelSpawnPos = null;
        cfishZone = null; // Сбрасываем зону cfish

        if (spawnLayer != null) {
            Gdx.app.log("GameScreen", "Searching for cfish in spawn layer...");
            for (MapObject object : spawnLayer.getObjects()) {
                if (object instanceof RectangleMapObject) {
                    String objName = object.getName();
                    Gdx.app.log("GameScreen", "Found object in spawn layer: name=" + objName + ", type=" + object.getClass().getSimpleName());
                    if (objName != null) {
                        Rectangle rect = ((RectangleMapObject) object).getRectangle();
                        Vector2 pos = new Vector2((rect.x + rect.width / 2) / PPM, (rect.y + rect.height / 2) / PPM);

                        if (objName.equals("polkovniksp")) {
                            colonelSpawnPos = pos;
                            Gdx.app.log("GameScreen", "Found colonel spawn: polkovniksp at " + pos);
                        } else if (objName.equals("cfish")) {
                            // Загружаем зону cfish (красный кружок для подтверждения спавна рыбы)
                            cfishZone = new Rectangle(
                                rect.x / PPM, rect.y / PPM,
                                rect.width / PPM, rect.height / PPM
                            );
                            Gdx.app.log("GameScreen", "*** FOUND cfish zone in spawn layer: " + cfishZone + " ***");
                        }
                    }
                }
            }
        } else {
            Gdx.app.error("GameScreen", "spawn and start layers not found!");
        }

        // Если не нашли cfish в spawn, ищем в других слоях
        if (cfishZone == null) {
            for (int i = 0; i < map.getLayers().getCount(); i++) {
                MapLayer layer = map.getLayers().get(i);
                for (MapObject object : layer.getObjects()) {
                    if (object instanceof RectangleMapObject) {
                        String objName = object.getName();
                        if (objName != null && objName.equals("cfish")) {
                            Rectangle rect = ((RectangleMapObject) object).getRectangle();
                            cfishZone = new Rectangle(
                                rect.x / PPM, rect.y / PPM,
                                rect.width / PPM, rect.height / PPM
                            );
                            Gdx.app.log("GameScreen", "Found cfish zone in layer " + layer.getName() + ": " + cfishZone);
                            break;
                        }
                    }
                }
                if (cfishZone != null) break;
            }
        }

        // Создаем полковника на его спавн-точке, если есть квест "Tell the colonel what happened"
        if (colonelSpawnPos != null) {
            // Проверяем, есть ли квест "Tell the colonel what happened"
            boolean hasTellQuest = false;
            Quest tellQuest = null;
            for (Quest q : questSystem.getActiveQuests()) {
                if (q.getTitle().equals("Tell the colonel what happened")) {
                    hasTellQuest = true;
                    tellQuest = q;
                    break;
                }
            }

            if (hasTellQuest) {
                // Создаем полковника на карте liftsea
                // НЕ устанавливаем квест полковнику, чтобы он не телепортировал при взаимодействии
                NPC colonel = new NPC(world, colonelSpawnPos, "npc_polkovnik_liftsea", "polkovnik", null);
                questSystem.addNPC(colonel);
                colonelNPC = colonel;
                Gdx.app.log("GameScreen", "Created colonel on liftsea at " + colonelSpawnPos + ", previous map: " + mapToPassAsPrevious);

                // Автоматически начинаем диалог с полковником только если мы только что телепортировались
                // Проверяем, что мы пришли с другой карты (не первый запуск и не с liftsea)
                boolean shouldStartDialogue = false;
                if (mapToPassAsPrevious != null && !mapToPassAsPrevious.equals("liftsea.tmx")) {
                    shouldStartDialogue = true;
                } else if (mapToPassAsPrevious == null) {
                    // Первый запуск - не начинаем диалог автоматически
                    shouldStartDialogue = false;
                }

                if (shouldStartDialogue) {
                    java.util.List<DialogueLine> dialogueLines = new java.util.ArrayList<>();
                    dialogueLines.add(new DialogueLine("I've been walking around and noticed that people here live very strangely.", DialogueLine.Speaker.NPC));
                    dialogueLines.add(new DialogueLine("There's no light on the streets at night. This is somehow suspicious.", DialogueLine.Speaker.NPC));
                    dialogueLines.add(new DialogueLine("What did you find out?", DialogueLine.Speaker.NPC));
                    dialogueLines.add(new DialogueLine("I found out that there's something strange happening here. People are afraid to go out at night.", DialogueLine.Speaker.PLAYER));
                    dialogueSystem.startDialogueWithLines(colonel, dialogueLines);
                    // Устанавливаем флаг, что диалог начался автоматически
                    pendingColonelDialogueResponse = true;
                    Gdx.app.log("GameScreen", "Started automatic dialogue with colonel on liftsea");
                } else {
                    Gdx.app.log("GameScreen", "Skipping automatic dialogue - previous map: " + mapToPassAsPrevious);
                }
            }
        }
    }

    /**
     * Загружает зоны действия (deistvie) с карты кладбища и создает физические стены
     */
    private void loadActionZones() {
        actionZones.clear();
        // Удаляем старые тела коллизий
        for (Body body : actionZoneBodies) {
            world.destroyBody(body);
        }
        actionZoneBodies.clear();

        // Загружаем зоны действия только для карты кладбища
        if (!"leftchorch.tmx".equals(currentMapFileName)) {
            return;
        }

        MapLayer deistvieLayer = map.getLayers().get("deistvie");
        if (deistvieLayer == null) {
            Gdx.app.log("GameScreen", "deistvie layer not found on leftchorch.tmx");
            return;
        }

        Gdx.app.log("GameScreen", "Loading deistvie zones from leftchorch.tmx");
        for (MapObject object : deistvieLayer.getObjects()) {
            if (object instanceof RectangleMapObject) {
                Rectangle rect = ((RectangleMapObject) object).getRectangle();
                Rectangle worldRect = new Rectangle(
                    rect.x / PPM, rect.y / PPM,
                    rect.width / PPM, rect.height / PPM
                );
                actionZones.add(new ActionZone(worldRect, "I don't need to go there yet"));
                Gdx.app.log("GameScreen", "Added deistvie zone: " + worldRect);
            }
        }

        // Проверяем, нужно ли создать стены сразу (если у игрока нет квеста)
        checkActionZones();
    }

    /**
     * Создает рыбу на карте liftsea
     */
    private void createFish(Vector2 position) {
        Gdx.app.log("FishSpawn", "=== ATTEMPTING TO CREATE FISH ===");
        Gdx.app.log("FishSpawn", "Spawn position: " + position);
        Gdx.app.log("FishSpawn", "Current fishBody: " + fishBody);
        Gdx.app.log("FishSpawn", "fishCombatStarted: " + fishCombatStarted);

        if (fishBody != null) {
            Gdx.app.log("FishSpawn", "Destroying existing fish body");
            world.destroyBody(fishBody);
            fishBody = null;
        }

        // Проверяем коллизии в точке спавна перед созданием
        Vector2 spawnCheckPos = position.cpy();
        Gdx.app.log("FishSpawn", "Checking collisions at spawn position: " + spawnCheckPos);

        // Если спавн слишком близко к NPC, смещаем его
        if (colonelNPC != null) {
            Vector2 colonelPos = colonelNPC.getPosition();
            float distanceToColonel = spawnCheckPos.dst(colonelPos);
            Gdx.app.log("FishSpawn", "Distance to colonel: " + distanceToColonel);

            if (distanceToColonel < 2.5f) {
                // Смещаем спавн подальше от NPC (в сторону от него)
                Vector2 direction = spawnCheckPos.cpy().sub(colonelPos).nor();
                spawnCheckPos = colonelPos.cpy().add(direction.scl(3.0f));
                Gdx.app.log("FishSpawn", "Adjusted spawn position to avoid NPC: " + spawnCheckPos);
            }
        }

        fishPosition.set(spawnCheckPos);
        fishHealth = 150f;
        fishMaxHealth = 150f;
        fishCombatStarted = true;
        fishAttackedColonel = false;

        // Создаем тело рыбы (синий квадрат)
        BodyDef bodyDef = new BodyDef();
        bodyDef.type = BodyDef.BodyType.DynamicBody;
        bodyDef.position.set(spawnCheckPos);
        bodyDef.fixedRotation = true;

        try {
            fishBody = world.createBody(bodyDef);
            Gdx.app.log("FishSpawn", "Fish body created successfully");
        } catch (Exception e) {
            Gdx.app.error("FishSpawn", "ERROR creating fish body: " + e.getMessage());
            e.printStackTrace();
            return;
        }

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(1.0f, 1.0f); // Большой квадрат 2x2 метра

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 1.0f;
        fixtureDef.friction = 0.0f;
        fixtureDef.restitution = 0.0f;

        // Рыба может проходить сквозь стены с именем "s"
        // Используем особую категорию для рыбы, чтобы она не коллизила со стенами "s" и NPC
        fixtureDef.filter.categoryBits = 0x0004; // Категория для рыбы
        fixtureDef.filter.maskBits = 0x0001; // Коллизия только с игроком (0x0001), не с NPC (0x0002)

        try {
            fishBody.createFixture(fixtureDef).setUserData("fish");
            fishBody.setUserData("fish");
            Gdx.app.log("FishSpawn", "Fish fixture created successfully");

            // Даем небольшой импульс, чтобы рыба не застряла
            fishBody.applyLinearImpulse(0.1f, 0.1f, spawnCheckPos.x, spawnCheckPos.y, true);
            Gdx.app.log("FishSpawn", "Applied initial impulse to fish");
        } catch (Exception e) {
            Gdx.app.error("FishSpawn", "ERROR creating fish fixture: " + e.getMessage());
            e.printStackTrace();
            if (fishBody != null) {
                world.destroyBody(fishBody);
                fishBody = null;
            }
            return;
        }
        shape.dispose();

        Gdx.app.log("FishSpawn", "*** FISH CREATED SUCCESSFULLY at " + spawnCheckPos + " ***");
        Gdx.app.log("FishSpawn", "Fish body position: " + fishBody.getPosition());
        Gdx.app.log("FishSpawn", "Fish body type: " + fishBody.getType());
    }

    /**
     * Обновляет бой с рыбой
     */
    private void updateFishCombat(float delta) {
        if (fishBody == null || fishHealth <= 0) return;

        Vector2 playerPos = playerBody.getPosition();
        Vector2 fishPos = fishBody.getPosition();

        // Сначала рыба атакует полковника, затем движется к игроку
        if (!fishAttackedColonel && colonelNPC != null) {
            Vector2 colonelPos = colonelNPC.getPosition();
            float distanceToColonel = fishPos.dst(colonelPos);

            if (distanceToColonel > 0.5f) {
                // Рыба движется к полковнику
                Vector2 directionToColonel = colonelPos.cpy().sub(fishPos).nor();
                float fishSpeed = 3.0f; // Быстрее к полковнику
                fishBody.setLinearVelocity(directionToColonel.x * fishSpeed, directionToColonel.y * fishSpeed);
            } else {
                // Рыба рядом с полковником - атака обработается ниже
                fishBody.setLinearVelocity(0, 0);
            }
        } else {
            // Рыба движется к игроку
            Vector2 direction = playerPos.cpy().sub(fishPos).nor();
            float fishSpeed = 2.0f;
            fishBody.setLinearVelocity(direction.x * fishSpeed, direction.y * fishSpeed);
        }

        fishPosition.set(fishBody.getPosition());

        // Атака рыбы на полковника (обрабатывается в блоке выше, когда рыба рядом)
        // Дополнительная проверка на случай, если рыба уже рядом
        if (!fishAttackedColonel && colonelNPC != null) {
            Vector2 colonelPos = colonelNPC.getPosition();
            float distanceToColonel = fishPos.dst(colonelPos);

            if (distanceToColonel < 0.5f) {
                // Рыба рядом с полковником - атакуем его
                // Ищем позицию sthome в слое collision
                MapLayer collisionLayer = map.getLayers().get("collision");

                Vector2 sthomePos = null;
                if (collisionLayer != null) {
                    for (MapObject object : collisionLayer.getObjects()) {
                        if (object instanceof RectangleMapObject) {
                            String objName = object.getName();
                            if (objName != null && objName.equals("sthome")) {
                                Rectangle rect = ((RectangleMapObject) object).getRectangle();
                                sthomePos = new Vector2((rect.x + rect.width / 2) / PPM, (rect.y + rect.height / 2) / PPM);
                                Gdx.app.log("GameScreen", "Found sthome at " + sthomePos);
                                break;
                            }
                        }
                    }
                }

                if (sthomePos != null) {
                    // Отбрасываем полковника к стене
                    // Полковник - статическое тело, поэтому используем setTransform
                    colonelNPC.getBody().setTransform(sthomePos, 0);
                    fishAttackedColonel = true;
                    Gdx.app.log("GameScreen", "Fish attacked colonel, knocked back to sthome at " + sthomePos);
                } else {
                    Gdx.app.log("GameScreen", "ERROR: sthome not found in collision layer!");
                    fishAttackedColonel = true; // Все равно помечаем как атакованного, чтобы не зависнуть
                }
            }
        }

        // Проверка атаки игрока на рыбу
        if (currentAction == Action.ATTACK && attackTimer > 0) {
            float attackRange = 1.5f;
            float distance = playerPos.dst(fishPos);
            if (distance < attackRange && attackTimer > ATTACK_DURATION * 0.5f && attackTimer < ATTACK_DURATION * 0.7f) {
                // Игрок атакует рыбу
                float damage = 10f;
                fishHealth -= damage;
                if (fishHealth < 0) fishHealth = 0;
                Gdx.app.log("GameScreen", "Fish took damage: " + damage + ", Health: " + fishHealth + "/" + fishMaxHealth);

                if (fishHealth <= 0) {
                    // Рыба убита
                    world.destroyBody(fishBody);
                    fishBody = null;
                    fishCombatStarted = false;
                    Gdx.app.log("GameScreen", "Fish killed!");
                }
            }
        }
    }

    /**
     * Создает физическую стену для зоны действия
     */
    private void createActionZoneWall(Rectangle bounds) {
        BodyDef bodyDef = new BodyDef();
        bodyDef.type = BodyDef.BodyType.StaticBody;
        bodyDef.position.set(
            bounds.x + bounds.width / 2,
            bounds.y + bounds.height / 2
        );

        Body body = world.createBody(bodyDef);
        PolygonShape shape = new PolygonShape();
        shape.setAsBox(bounds.width / 2, bounds.height / 2);

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 0.0f;
        fixtureDef.friction = 0.0f;
        fixtureDef.restitution = 0.0f;

        body.createFixture(fixtureDef).setUserData("actionZone");
        actionZoneBodies.add(body);
        shape.dispose();
    }

    // combat zone loading moved to CombatSystem

    /**
     * Обновление камеры, чтобы она следовала за персонажем.
     */
    private void updateCamera() {
        // Получаем текущую позицию игрока
        Vector2 playerPos = playerBody.getPosition();

        // Новая (целевая) позиция камеры
        float targetX = playerPos.x;
        float targetY = playerPos.y;

        // Интерполяция (LERP) текущей позиции камеры к целевой
        // Используем простой линейный LERP: current = current + (target - current) * alpha
        // Где alpha = CAMERA_LERP_FACTOR * Gdx.graphics.getDeltaTime()
        float lerpFactor = CAMERA_LERP_FACTOR * Gdx.graphics.getDeltaTime();

        // Ограничиваем фактор, чтобы избежать перескоков при очень низком FPS
        lerpFactor = Math.min(lerpFactor, 1.0f);

        camera.position.x = camera.position.x + (targetX - camera.position.x) * lerpFactor;
        camera.position.y = camera.position.y + (targetY - camera.position.y) * lerpFactor;

        camera.update();
    }

    /**
     * Проверяет зоны действия (deistvie) - показывает сообщение при приближении без квеста
     */
    private void checkActionZones() {
        if (!"leftchorch.tmx".equals(currentMapFileName)) {
            // Сбрасываем сообщение если не на карте кладбища
            if (currentActionZoneMessage != null) {
                currentActionZoneMessage = null;
                actionZoneMessageTimer = 0f;
            }
            return;
        }

        // Проверяем, есть ли у игрока активный квест на кладбище или квест "Go to Guild"
        boolean hasCemeteryQuest = false;
        boolean hasGoToGuildQuest = false;
        boolean maraudersQuestCompleted = false;

        for (Quest quest : questSystem.getActiveQuests()) {
            String questTitle = quest.getTitle().toLowerCase();

            // Проверяем квест "Go to Guild"
            if (questTitle.contains("go to guild") || questTitle.contains("return to guild")) {
                hasGoToGuildQuest = true;
                Gdx.app.log("GameScreen", "Player has 'Go to Guild' quest");
            }

            // Проверяем выполненный квест "Catch the Marauders"
            if (questTitle.contains("catch the marauders") && quest.getStatus() == Quest.QuestStatus.COMPLETED) {
                maraudersQuestCompleted = true;
                Gdx.app.log("GameScreen", "Player completed 'Catch the Marauders' quest");
            }

            // Проверяем активный квест на кладбище
            if (quest.getStatus() == Quest.QuestStatus.IN_PROGRESS) {
                if (questTitle.contains("cemetery") || questTitle.contains("zombie") ||
                    questTitle.contains("marauders") || quest.getTargetKills() > 0) {
                    hasCemeteryQuest = true;
                    Gdx.app.log("GameScreen", "Player has cemetery quest: " + quest.getTitle());
                }
            }
        }

        // Также проверяем, был ли квест выполнен ранее (через questSystem)
        if (!maraudersQuestCompleted) {
            maraudersQuestCompleted = questSystem.isQuestTitleCompleted("Catch the Marauders");
            if (maraudersQuestCompleted) {
                Gdx.app.log("GameScreen", "Player completed 'Catch the Marauders' quest (from questSystem history)");
            }
        }

        // Если есть квест "Go to Guild" или "Catch the Marauders" выполнен - разрешаем проход
        boolean canPass = hasCemeteryQuest || hasGoToGuildQuest || maraudersQuestCompleted;

        // Если можно пройти - удаляем физические стены, если нет - создаем их
        if (canPass && !actionZoneBodies.isEmpty()) {
            // Удаляем стены, так как у игрока есть квест или квест выполнен
            Gdx.app.log("GameScreen", "Removing action zone walls - player can pass (has quest: " + hasCemeteryQuest +
                ", go to guild: " + hasGoToGuildQuest + ", marauders completed: " + maraudersQuestCompleted + ")");
            for (Body body : actionZoneBodies) {
                world.destroyBody(body);
            }
            actionZoneBodies.clear();
        } else if (!canPass && actionZoneBodies.isEmpty() && !actionZones.isEmpty()) {
            // Создаем стены, так как у игрока нет квеста
            Gdx.app.log("GameScreen", "Creating action zone walls - player has no quest");
            for (ActionZone zone : actionZones) {
                createActionZoneWall(zone.bounds);
            }
        }

        Vector2 playerCenter = playerBody.getPosition();
        boolean isNearZone = false;

        // Проверяем зоны действия для показа сообщения
        // Проверяем не только содержимое, но и близость к зоне (расстояние до границы)
        for (ActionZone zone : actionZones) {
            // Проверяем, находится ли игрок внутри зоны или очень близко к ней
            float distanceToZone = getDistanceToRectangle(playerCenter, zone.bounds);
            if (zone.bounds.contains(playerCenter) || distanceToZone < 0.5f) {
                isNearZone = true;

                if (!canPass) {
                    // Нет квеста - показываем сообщение (физическая стена уже блокирует проход)
                    if (currentActionZoneMessage == null) {
                        currentActionZoneMessage = "I don't need to go there yet";
                        actionZoneMessageTimer = ACTION_ZONE_MESSAGE_DURATION;
                        Gdx.app.log("GameScreen", "Player near action zone without quest, distance: " + distanceToZone);
                    }
                }
                break;
            }
        }

        // Игрок не рядом с зоной - сбрасываем сообщение
        if (!isNearZone && currentActionZoneMessage != null) {
            currentActionZoneMessage = null;
            actionZoneMessageTimer = 0f;
        }
    }

    /**
     * Вычисляет минимальное расстояние от точки до прямоугольника
     */
    private float getDistanceToRectangle(Vector2 point, Rectangle rect) {
        float closestX = MathUtils.clamp(point.x, rect.x, rect.x + rect.width);
        float closestY = MathUtils.clamp(point.y, rect.y, rect.y + rect.height);
        return point.dst(closestX, closestY);
    }

    /**
     * Рендерит полосу здоровья рыбы сверху экрана
     */
    private void renderFishHealthBar(OrthographicCamera hudCamera, ShapeRenderer shapeRenderer,
                                     SpriteBatch batch, BitmapFont font, GlyphLayout layout) {
        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();

        float barWidth = screenWidth * 0.7f; // 70% ширины экрана
        float barHeight = 50f; // Увеличиваем высоту
        float barX = (screenWidth - barWidth) / 2f;
        float barY = screenHeight - 100f; // Сверху экрана

        float healthPercent = Math.max(0f, Math.min(1f, fishHealth / fishMaxHealth));

        shapeRenderer.setProjectionMatrix(hudCamera.combined);
        batch.setProjectionMatrix(hudCamera.combined);

        // Внешний контур (толстый, золотой)
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.8f, 0.6f, 0.2f, 1.0f);
        shapeRenderer.rect(barX - 4f, barY - 4f, barWidth + 8f, barHeight + 8f);
        shapeRenderer.end();

        // Фон полосы здоровья (темно-красный с градиентом)
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.2f, 0.05f, 0.05f, 0.95f);
        shapeRenderer.rect(barX, barY, barWidth, barHeight);
        shapeRenderer.end();

        // Полоса здоровья с градиентом (от красного к оранжевому)
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        if (healthPercent > 0.5f) {
            // Зеленый-желтый для высокого здоровья
            shapeRenderer.setColor(0.2f + (1f - healthPercent) * 0.8f, 0.8f, 0.2f, 1.0f);
        } else {
            // Красный-оранжевый для низкого здоровья
            shapeRenderer.setColor(1.0f, 0.2f + healthPercent * 0.6f, 0.2f, 1.0f);
        }
        shapeRenderer.rect(barX, barY, barWidth * healthPercent, barHeight);
        shapeRenderer.end();

        // Внутренний контур (белый, тонкий)
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        Gdx.gl.glLineWidth(2.0f);
        shapeRenderer.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        shapeRenderer.rect(barX, barY, barWidth, barHeight);
        Gdx.gl.glLineWidth(1.0f);
        shapeRenderer.end();

        // Текст с ХП (крупный и жирный)
        batch.begin();
        font.getData().setScale(2.0f);
        font.setColor(Color.WHITE);
        String healthText = String.format("%.0f / %.0f", fishHealth, fishMaxHealth);
        layout.setText(font, healthText);
        float textX = barX + (barWidth - layout.width) / 2f;
        float textY = barY + barHeight / 2f + layout.height / 2f;
        font.draw(batch, healthText, textX, textY);

        // Название "FISH BOSS" над полосой
        font.getData().setScale(1.5f);
        font.setColor(0.9f, 0.9f, 0.1f, 1.0f);
        String bossName = "FISH BOSS";
        layout.setText(font, bossName);
        float nameX = barX + (barWidth - layout.width) / 2f;
        float nameY = barY + barHeight + 15f;
        font.draw(batch, bossName, nameX, nameY);

        font.getData().setScale(1.0f);
        batch.end();
    }

    /**
     * Проверяет, находится ли игрок в зоне телепортации и инициирует переход.
     */
    private void checkTeleport() {
        if (transitionState != TransitionState.NONE) return;

        // Блокируем телепортацию во время боя на кладбище, но разрешаем если все зомби убиты или квест выполнен
        if ("leftchorch.tmx".equals(currentMapFileName) && combatSystem.isCombatStarted()) {
            // Проверяем, все ли зомби убиты
            boolean allZombiesKilled = combatSystem.areAllZombiesKilled() && combatSystem.getZombieCount() == 0;

            // Проверяем, выполнен ли квест "Catch the Marauders" или есть квест "Go to Guild"
            boolean questCompleted = false;
            for (Quest quest : questSystem.getActiveQuests()) {
                if (quest.getTitle().equals("Catch the Marauders") && quest.getStatus() == Quest.QuestStatus.COMPLETED) {
                    questCompleted = true;
                    break;
                }
                if (quest.getTitle().equals("Go to Guild")) {
                    questCompleted = true;
                    break;
                }
            }

            // Если есть живые зомби и квест не выполнен - блокируем выход
            if (!allZombiesKilled && !questCompleted) {
                return;
            }

            // Если все зомби убиты или квест выполнен, завершаем бой и разрешаем выход
            if (allZombiesKilled || questCompleted) {
                combatSystem.endCombat();
                Gdx.app.log("GameScreen", "Allowing teleport from cemetery - zombies killed: " + allZombiesKilled + ", quest completed: " + questCompleted);
            }
        }

        Vector2 playerCenter = playerBody.getPosition();

        // Проверяем зоны телепортации
        for (TeleportZone zone : teleportZones) {
            if (zone.bounds.contains(playerCenter)) {
                // Проверяем, не телепортируемся ли на кладбище без квеста
                if (zone.targetMap.equals("leftchorch.tmx")) {
                    boolean hasCemeteryQuest = false;
                    boolean hasGoToGuildQuest = false;
                    boolean maraudersQuestCompleted = false;

                    // Проверяем активные квесты
                    for (Quest quest : questSystem.getActiveQuests()) {
                        String questTitle = quest.getTitle().toLowerCase();

                        // Проверяем квест "Go to Guild"
                        if (questTitle.contains("go to guild") || questTitle.contains("return to guild")) {
                            hasGoToGuildQuest = true;
                        }

                        // Проверяем выполненный квест "Catch the Marauders"
                        if (questTitle.contains("catch the marauders") && quest.getStatus() == Quest.QuestStatus.COMPLETED) {
                            maraudersQuestCompleted = true;
                        }

                        // Проверяем активный квест на кладбище
                        if (quest.getStatus() == Quest.QuestStatus.IN_PROGRESS) {
                            if (questTitle.contains("cemetery") || questTitle.contains("zombie") ||
                                questTitle.contains("marauders") || quest.getTargetKills() > 0) {
                                hasCemeteryQuest = true;
                            }
                        }
                    }

                    // Также проверяем, был ли квест выполнен ранее
                    if (!maraudersQuestCompleted) {
                        maraudersQuestCompleted = questSystem.isQuestTitleCompleted("Catch the Marauders");
                    }

                    boolean canEnterCemetery = hasCemeteryQuest || hasGoToGuildQuest || maraudersQuestCompleted;

                    if (!canEnterCemetery) {
                        // Блокируем телепорт на кладбище без квеста
                        Gdx.app.log("GameScreen", "Blocking teleport to cemetery - player has no quest");
                        if (currentActionZoneMessage == null) {
                            currentActionZoneMessage = "I don't need to go there yet";
                            actionZoneMessageTimer = ACTION_ZONE_MESSAGE_DURATION;
                        }
                        return;
                    }
                }

                if (zone.requiresConfirmation && pendingTeleportZone == null) {
                    // Показываем диалог подтверждения
                    Gdx.app.log("TeleportDebug", "Player entered confirmation zone: " + zone.zoneName + ", requiresConfirmation: " + zone.requiresConfirmation);
                    pendingTeleportZone = zone;
                    playerBody.setLinearVelocity(0, 0);
                    return;
                } else if (!zone.requiresConfirmation) {
                    // Немедленная телепортация (без подтверждения)
                    Gdx.app.log("TeleportDebug", "Immediate teleport from zone: " + zone.zoneName);
                    transitionState = TransitionState.FADE_OUT;
                    transitionTimer = 0;
                    playerBody.setLinearVelocity(0, 0);
                    targetMapName = zone.targetMap;
                    mapToPassAsPrevious = currentMapFileName;
                    pendingTeleportZone = null;
                    return;
                } else if (pendingTeleportZone == zone) {
                    // Уже в зоне с подтверждением, ждем нажатия E
                    return;
                }
            }
        }

        // Если игрок вышел из зоны, сбрасываем диалог
        if (pendingTeleportZone != null) {
            boolean stillInZone = false;
            for (TeleportZone zone : teleportZones) {
                if (zone == pendingTeleportZone && zone.bounds.contains(playerCenter)) {
                    stillInZone = true;
                    break;
                }
            }
            if (!stillInZone) {
                pendingTeleportZone = null;
            }
        }
    }

    /**
     * Проверяет, был ли нажат правый стик атаки (для подтверждения действий)
     */
    private boolean isAttackStickPressed() {
        return useVirtualJoysticks && attackJoystick != null && attackJoystick.wasJustActivated();
    }

    /**
     * Проверяет, есть ли объекты для взаимодействия (NPC, предметы, двери, бой)
     */
    private boolean hasInteractionAvailable() {
        // Проверяем приоритет: телепортация > предметы > NPC > бой
        if (pendingTeleportZone != null) {
            return true;
        }
        if (itemDropSystem.hasItemsNearby(playerBody.getPosition())) {
            return true;
        }
        if (questSystem.getCurrentInteractingNPC() != null && !questSystem.isShowQuestUI()) {
            return true;
        }
        if (combatSystem.isTriggerEntered() && !combatSystem.isCombatStarted()) {
            // Проверяем, не выполнен ли уже квест "Catch the Marauders"
            boolean maraudersQuestCompleted = false;
            for (Quest q : questSystem.getActiveQuests()) {
                if (q.getTitle().equals("Catch the Marauders") && q.getStatus() == Quest.QuestStatus.COMPLETED) {
                    maraudersQuestCompleted = true;
                    break;
                }
            }
            if (!maraudersQuestCompleted) {
                maraudersQuestCompleted = questSystem.isQuestTitleCompleted("Catch the Marauders");
            }
            if (!maraudersQuestCompleted) {
                return true;
            }
        }
        return false;
    }

    /**
     * Обработка ввода (WASD, Space, правый стик атаки для подтверждения, Mouse)
     */
    private void handleInput() {
        if (playerKnockbackTimer > 0f) return;

        // Обработка клика по кнопке паузы
        if (Gdx.input.justTouched() && pauseButtonBounds != null && !isPaused && !dialogueSystem.isDialogueActive() && !isInventoryOpen) {
            float touchX = Gdx.input.getX();
            float touchY = Gdx.graphics.getHeight() - Gdx.input.getY(); // Инвертируем Y для HUD координат
            if (pauseButtonBounds.contains(touchX, touchY)) {
                isPaused = true;
                pauseMenuSelection = 0;
                Gdx.app.log("GameScreen", "Pause button clicked!");
                return;
            }
        }

        InputController.State s = new InputController.State();
        s.transitionActive = transitionState != TransitionState.NONE;
        s.isInventoryOpen = isInventoryOpen;
        s.isDialogueActive = dialogueSystem.isDialogueActive(); // Передаем состояние диалога
        s.dashTimer = dashTimer;
        s.dashCooldownTimer = dashCooldownTimer;
        s.attackTimer = attackTimer;
        s.attackIndicatorTimer = ATTACK_INDICATOR_DURATION;
        s.lastDirection = lastDirection;
        s.attackDirection = attackDirection;
        s.currentAction = currentAction;
        s.previousAction = previousAction;
        s.direction = direction;
        s.attackAngle = attackAngle;

        // Priority: Teleport confirmation > Item pickup > NPC interaction > combat trigger > attack
        if (pendingTeleportZone != null) {
            if (isAttackStickPressed()) {
                // Подтверждаем телепортацию
                transitionState = TransitionState.FADE_OUT;
                transitionTimer = 0;
                playerBody.setLinearVelocity(0, 0);
                targetMapName = pendingTeleportZone.targetMap;
                mapToPassAsPrevious = currentMapFileName;
                pendingTeleportZone = null;
                return;
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                // Отменяем телепортацию
                pendingTeleportZone = null;
                return;
            }
        }

        // Подбор предметов
        if (itemDropSystem.hasItemsNearby(playerBody.getPosition()) && Gdx.input.isKeyJustPressed(Input.Keys.E)) {
            Item collectedItem = itemDropSystem.tryCollectItem(playerBody.getPosition());
            if (collectedItem != null) {
                // Добавляем предмет в инвентарь
                addItemToInventory(collectedItem);
                Gdx.app.log("GameScreen", "Item collected and added to inventory: " + collectedItem.getName());
            }
            return;
        }

        if (questSystem.getCurrentInteractingNPC() != null && isAttackStickPressed()) {
            if (dialogueSystem.isDialogueActive()) {
                // Если диалог активен, логика перехода обрабатывается в DialogueSystem.update()
                // Квест будет выдан автоматически после завершения диалога в update()
            } else if (questSystem.isShowQuestUI()) {
                questSystem.closeQuestUI();
            } else {
                // Начинаем диалог
                NPC npc = questSystem.getCurrentInteractingNPC();
                java.util.List<DialogueLine> dialogueLines = getDialogueForNPC(npc);
                dialogueSystem.startDialogueWithLines(npc, dialogueLines);
            }
            return;
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            if (questSystem.isShowQuestUI()) {
                questSystem.closeQuestUI();
                return;
            } else if (!dialogueSystem.isDialogueActive() && !isInventoryOpen) {
                // Открываем/закрываем меню паузы
                isPaused = !isPaused;
                pauseMenuSelection = 0; // Сбрасываем выбор
                return;
            }
        }

        // Обработка меню паузы
        if (isPaused) {
            // Обработка кликов по опциям меню
            if (Gdx.input.justTouched()) {
                float touchX = Gdx.input.getX();
                float touchY = Gdx.graphics.getHeight() - Gdx.input.getY(); // Инвертируем Y для HUD координат

                // Проверяем клики по опциям меню
                for (int i = 0; i < PAUSE_MENU_OPTIONS; i++) {
                    if (pauseMenuOptionBounds[i] != null && pauseMenuOptionBounds[i].contains(touchX, touchY)) {
                        // Клик по опции
                        if (i == 0) {
                            // Settings - пока просто закрываем паузу (настройки будут в отдельном экране)
                            isPaused = false;
                        } else if (i == 1) {
                            // Save - сохраняем состояние (уже сохранено в PlayerState)
                            Gdx.app.log("GameScreen", "Game saved!");
                            isPaused = false;
                        } else if (i == 2) {
                            // Exit to Menu
                            playerState.setCurrentHealth(currentHealth);
                            playerState.setMaxHealth(maxHealth);
                            playerState.setPlayerLevel(playerLevel);
                            playerState.setCurrentExp(currentExp);
                            playerState.setNextLevelExp(nextLevelExp);
                            playerState.setTotalCoins(coinSystem.getTotalCoins());
                            game.setScreen(new MainMenuScreen(game));
                            return;
                        }
                        return; // Блокируем остальной ввод после клика
                    }
                }
            }

            // Обработка клавиатуры (оставляем как альтернативу)
            if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) {
                pauseMenuSelection = (pauseMenuSelection - 1 + PAUSE_MENU_OPTIONS) % PAUSE_MENU_OPTIONS;
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) {
                pauseMenuSelection = (pauseMenuSelection + 1) % PAUSE_MENU_OPTIONS;
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.E)) {
                // Выбор опции
                if (pauseMenuSelection == 0) {
                    // Settings - пока просто закрываем паузу (настройки будут в отдельном экране)
                    isPaused = false;
                } else if (pauseMenuSelection == 1) {
                    // Save - сохраняем состояние (уже сохранено в PlayerState)
                    Gdx.app.log("GameScreen", "Game saved!");
                    isPaused = false;
                } else if (pauseMenuSelection == 2) {
                    // Exit to Menu
                    playerState.setCurrentHealth(currentHealth);
                    playerState.setMaxHealth(maxHealth);
                    playerState.setPlayerLevel(playerLevel);
                    playerState.setCurrentExp(currentExp);
                    playerState.setNextLevelExp(nextLevelExp);
                    playerState.setTotalCoins(coinSystem.getTotalCoins());
                    game.setScreen(new MainMenuScreen(game));
                    return;
                }
            }
            return; // Блокируем остальной ввод во время паузы
        }

        if (combatSystem.isTriggerEntered() && !combatSystem.isCombatStarted() && isAttackStickPressed()) {
            // Проверяем, не выполнен ли уже квест "Catch the Marauders"
            boolean maraudersQuestCompleted = false;
            for (Quest q : questSystem.getActiveQuests()) {
                if (q.getTitle().equals("Catch the Marauders") && q.getStatus() == Quest.QuestStatus.COMPLETED) {
                    maraudersQuestCompleted = true;
                    break;
                }
            }
            // Также проверяем, был ли квест уже выполнен ранее
            if (!maraudersQuestCompleted) {
                maraudersQuestCompleted = questSystem.isQuestTitleCompleted("Catch the Marauders");
            }

            if (!maraudersQuestCompleted) {
                Gdx.app.log("GameScreen", "Attack stick pressed - starting combat!");
                combatSystem.startCombat(playerBody.getPosition().cpy().add(2, 0));
            } else {
                Gdx.app.log("GameScreen", "Cannot start combat - 'Catch the Marauders' quest already completed");
            }
            return;
        }

        InputController.Output out = InputController.process(
            camera,
            playerBody,
            s,
            PLAYER_SPEED,
            DASH_DURATION,
            DASH_COOLDOWN,
            DASH_SPEED_MULTIPLIER,
            useVirtualJoysticks ? movementJoystick : null,
            useVirtualJoysticks ? attackJoystick : null,
            useVirtualJoysticks ? dashButton : null
        );

        // Pull back mutated state
        isInventoryOpen = s.isInventoryOpen;
        dashTimer = s.dashTimer;
        dashCooldownTimer = s.dashCooldownTimer;
        attackTimer = s.attackTimer;
        ATTACK_INDICATOR_DURATION = s.attackIndicatorTimer;
        currentAction = s.currentAction;
        previousAction = s.previousAction;
        direction = s.direction;
        attackAngle = s.attackAngle;

        if (out.earlyReturn) return;
        if (isPlayerDead) {
            // При любом нажатии на экран - возрождение
            if (Gdx.input.justTouched() || Gdx.input.isKeyJustPressed(Input.Keys.SPACE) || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
                combatSystem.respawnPlayer(playerBody);
                // Восстанавливаем здоровье и сбрасываем флаг смерти
                currentHealth = maxHealth;
                isPlayerDead = false;
                playerState.setCurrentHealth(currentHealth);
                Gdx.app.log("GameScreen", "Player respawned! Health restored to " + currentHealth);
            }
            return;
        }

        playerBody.setLinearVelocity(out.velX, out.velY);
    }
    // startCombat moved to CombatSystem

    /**
     * Возрождает игрока на точке сохранения.
     */
    // respawn moved to CombatSystem


    public void render(float delta){
        frameCounter++;

        Gdx.gl.glClearColor(0, 0, 0, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        // 1. Обновление таймеров
        stateTime += delta;
        if (dashTimer > 0) dashTimer -= delta;
        if (dashCooldownTimer > 0) dashCooldownTimer -= delta;
        if (attackTimer > 0) attackTimer -= delta;
        if (ATTACK_INDICATOR_DURATION > 0) ATTACK_INDICATOR_DURATION -= delta;
        if (damageEffectTimer > 0) damageEffectTimer -= delta;
        if (playerKnockbackTimer > 0) playerKnockbackTimer -= delta;
        if (actionZoneMessageTimer > 0) actionZoneMessageTimer -= delta;
        if (questCompleteFlashTimer > 0) questCompleteFlashTimer -= delta;

        // Меняем фильтры коллизий во время деша - проходим сквозь зомби, но не сквозь стены
        boolean isDashing = dashTimer > 0;
        if (playerBody != null && playerBody.getFixtureList().size > 0) {
            com.badlogic.gdx.physics.box2d.Fixture fixture = playerBody.getFixtureList().get(0);
            if (isDashing) {
                fixture.getFilterData().maskBits = Constants.PLAYER_DASH_MASK; // Только стены
            } else {
                fixture.getFilterData().maskBits = Constants.PLAYER_MASK; // Зомби и стены
            }
            fixture.refilter(); // Применяем изменения
        }

        // Постепенная регенерация здоровья
        if (currentHealth < maxHealth && !isPlayerDead) {
            float healthRegenRate = 5f; // HP в секунду
            float healthGain = healthRegenRate * delta;
            currentHealth = Math.min(maxHealth, currentHealth + healthGain);
            playerState.setCurrentHealth(currentHealth);
        }

        // --- ОБНОВЛЕНИЕ ВРЕМЕНИ СУТОК В ИГРЕ ---
        // ИЗМЕНЕНО: Условное обновление прогресса с разными скоростями
        float currentSpeed;
        if (dayProgress >= 0.25f && dayProgress < 0.65f) {
            currentSpeed = DAY_PROGRESS_SPEED;
        } else {
            currentSpeed = NIGHT_PROGRESS_SPEED;
        }

        // 2. Обновление системы диалогов
        dialogueSystem.update(delta, useVirtualJoysticks ? attackJoystick : null);

        // Проверяем, завершен ли диалог и нужно ли выдать квест
        if (!dialogueSystem.isDialogueActive() && dialogueSystem.getCurrentNPC() != null) {
            NPC npc = dialogueSystem.getCurrentNPC();
            if (npc != null && npc.getQuest() != null) {
                Quest quest = npc.getQuest();

                // Проверяем, есть ли квест уже в активных квестах
                boolean questAlreadyActive = false;
                for (Quest q : questSystem.getActiveQuests()) {
                    if (q.getTitle().equals(quest.getTitle())) {
                        questAlreadyActive = true;
                        break;
                    }
                }

                // Проверяем, был ли квест уже выполнен
                boolean questAlreadyCompleted = questSystem.isQuestCompleted(quest.getId()) ||
                                                questSystem.isQuestTitleCompleted(quest.getTitle());

                // Выдаем квест только если он не взят, не в активных квестах и не был выполнен
                if (quest.getStatus() == Quest.QuestStatus.NOT_TAKEN && !questAlreadyActive && !questAlreadyCompleted) {
                    // Выдаем квест автоматически после завершения диалога
                    npc.interact(questSystem);
                    Gdx.app.log("GameScreen", "Quest given automatically after dialogue: " + quest.getTitle() + ", Status: " + quest.getStatus());
                } else if (questAlreadyActive) {
                    Gdx.app.log("GameScreen", "Quest already active, not giving again: " + quest.getTitle());
                } else if (questAlreadyCompleted) {
                    Gdx.app.log("GameScreen", "Quest already completed, not giving again: " + quest.getTitle());
                }
            }

            // Проверяем, нужно ли выдать награду и создать новый квест после завершения квеста "Catch the Marauders" в гильдии
            String npcName = npc != null ? npc.getName().toLowerCase() : "";
            if (npcName.contains("gildia") || npcName.contains("гильдия") || npcName.contains("guild")) {
                // Проверяем, выполнен ли квест "Catch the Marauders"
                Quest maraudersQuest = null;
                for (Quest q : questSystem.getActiveQuests()) {
                    if (q.getTitle().equals("Catch the Marauders") && q.getStatus() == Quest.QuestStatus.COMPLETED) {
                        maraudersQuest = q;
                        break;
                    }
                }

                // Если квест выполнен, выдаем награду и создаем новый квест
                if (maraudersQuest != null) {
                    // Выдаем 100 монет за выполнение квеста
                    Vector2 npcPos = npc.getPosition();
                    coinSystem.addCoins(100, npcPos);
                    Gdx.app.log("GameScreen", "Reward given: 100 coins for completing 'Catch the Marauders'");

                    // Завершаем квест "Catch the Marauders"
                    maraudersQuest.turnIn();
                    questSystem.completeQuest(maraudersQuest.getId());

                    // Завершаем квест "Go to Guild"
                    for (Quest q : questSystem.getActiveQuests()) {
                        if (q.getTitle().equals("Go to Guild")) {
                            q.turnIn();
                            questSystem.completeQuest(q.getId());
                            Gdx.app.log("GameScreen", "Quest 'Go to Guild' completed");
                            break;
                        }
                    }

                    // Завершаем квест полковника "Find Your Team"
                    for (Quest q : questSystem.getActiveQuests()) {
                        if (q.getTitle().equals("Find Your Team")) {
                            q.turnIn();
                            questSystem.completeQuest(q.getId());
                            Gdx.app.log("GameScreen", "Quest 'Find Your Team' completed");
                            break;
                        }
                    }

                    // Создаем новый квест для полковника "Tell the colonel what happened"
                    // Проверяем, есть ли уже квест "Tell the colonel what happened"
                    boolean hasTellQuest = false;
                    for (Quest q : questSystem.getActiveQuests()) {
                        if (q.getTitle().equals("Tell the colonel what happened")) {
                            hasTellQuest = true;
                            break;
                        }
                    }

                    // Проверяем, был ли квест уже выполнен
                    boolean tellQuestCompleted = questSystem.isQuestTitleCompleted("Tell the colonel what happened");

                    if (!hasTellQuest && !tellQuestCompleted) {
                        // Создаем новый квест для полковника
                        Quest tellQuest = new Quest("quest_tell_colonel", "Tell the colonel what happened",
                            "Return to the colonel and tell him what happened.", 0);
                        tellQuest.takeQuest(); // Сразу берем квест
                        questSystem.addQuest(tellQuest);
                        Gdx.app.log("GameScreen", "Created new quest: Tell the colonel what happened");

                        // Устанавливаем квест полковнику, если он есть на текущей карте
                        for (NPC colonelNPC : questSystem.getNPCs()) {
                            String colonelName = colonelNPC.getName().toLowerCase();
                            if (colonelName.contains("polkovnik") || colonelName.contains("полковник") || colonelName.contains("colonel")) {
                                colonelNPC.setQuest(tellQuest);
                                Gdx.app.log("GameScreen", "Assigned quest to colonel NPC");
                                break;
                            }
                        }
                    }
                }
            }

            // Проверяем, нужно ли инициировать телепортацию с полковником
            // НО ТОЛЬКО ЕСЛИ МЫ НЕ НА LIFTSEA
            if (npc != null && !"liftsea.tmx".equals(currentMapFileName)) {
                String colonelName = npc.getName().toLowerCase();
                if (colonelName.contains("polkovnik") || colonelName.contains("полковник") || colonelName.contains("colonel")) {
                    // Проверяем, есть ли активный квест "Tell the colonel what happened"
                    for (Quest q : questSystem.getActiveQuests()) {
                        if (q.getTitle().equals("Tell the colonel what happened") && q.getStatus() == Quest.QuestStatus.IN_PROGRESS) {
                            // Инициируем телепортацию с полковником
                            pendingColonelTeleport = true;
                            colonelNPC = npc;
                            Gdx.app.log("GameScreen", "Colonel teleport initiated");
                            break;
                        }
                    }
                }
            }

            // Проверяем, был ли это диалог с полковником на liftsea
            if ("liftsea.tmx".equals(currentMapFileName) && npc != null) {
                // Используем уже существующую переменную npcName из строки 1763
                if ((npcName.contains("polkovnik") || npcName.contains("полковник") || npcName.contains("colonel")) && npc == colonelNPC) {
                    // Это был диалог с полковником на liftsea
                    // Не создаем рыбу здесь - это будет сделано после второго диалога
                    Gdx.app.log("GameScreen", "Colonel dialogue on liftsea completed. pendingColonelDialogueResponse: " + pendingColonelDialogueResponse);
                }
            }

            dialogueSystem.clearNPC();
        }

        // Обрабатываем телепортацию с полковником (после завершения диалога)
        if (pendingColonelTeleport && !dialogueSystem.isDialogueActive()) {
            Gdx.app.log("GameScreen", "Executing colonel teleport - dialogue inactive, pendingColonelTeleport: " + pendingColonelTeleport);
            pendingColonelTeleport = false;
            // Запускаем телепортацию на liftsea
            transitionState = TransitionState.FADE_OUT;
            transitionTimer = 0;
            playerBody.setLinearVelocity(0, 0);
            targetMapName = "liftsea.tmx";
            mapToPassAsPrevious = currentMapFileName;
            Gdx.app.log("GameScreen", "Teleporting to liftsea with colonel - transitionState: " + transitionState);
        }

        // Обрабатываем бой с рыбой на liftsea
        if ("liftsea.tmx".equals(currentMapFileName) && fishCombatStarted && fishBody != null) {
            updateFishCombat(delta);
        }

        // Проверяем завершение первого диалога с фразой "What did you find out?" и показываем зону cfish
        if ("liftsea.tmx".equals(currentMapFileName) && colonelNPC != null) {
            // Отслеживаем состояние диалога
            boolean isDialogueActive = dialogueSystem.isDialogueActive();
            NPC currentDialogueNPC = dialogueSystem.getCurrentNPC();
            boolean isColonelDialogue = (currentDialogueNPC == colonelNPC);
            
            // Обновляем флаг активности диалога с полковником
            if (isDialogueActive && isColonelDialogue) {
                wasColonelDialogueActive = true;
            }
            
            // Если диалог с полковником был активен, но теперь завершился
            if (wasColonelDialogueActive && !isDialogueActive && pendingColonelDialogueResponse) {
                // Первый диалог с "What did you find out?" только что завершился
                Gdx.app.log("FishSpawn", "=== FIRST DIALOGUE COMPLETED (What did you find out?) ===");
                Gdx.app.log("FishSpawn", "pendingColonelDialogueResponse: " + pendingColonelDialogueResponse);
                Gdx.app.log("FishSpawn", "isDialogueActive: " + isDialogueActive);
                Gdx.app.log("FishSpawn", "wasColonelDialogueActive: " + wasColonelDialogueActive);
                Gdx.app.log("FishSpawn", "secondDialogueCompleted: " + secondDialogueCompleted);
                Gdx.app.log("FishSpawn", "fishBody: " + fishBody);
                Gdx.app.log("FishSpawn", "fishCombatStarted: " + fishCombatStarted);
                Gdx.app.log("FishSpawn", "cfishZone: " + cfishZone);
                
                wasColonelDialogueActive = false;
                pendingColonelDialogueResponse = false; // Сбрасываем флаг
                
                // Показываем зону cfish сразу после фразы "What did you find out?"
                if (!secondDialogueCompleted && fishBody == null && !fishCombatStarted) {
                    // Показываем зону cfish для подтверждения
                    if (cfishZone != null) {
                        showCfishZone = true;
                        Gdx.app.log("FishSpawn", "*** Cfish zone ACTIVATED: " + cfishZone + " ***");
                    } else {
                        Gdx.app.error("FishSpawn", "ERROR: cfish zone not found! Cannot show confirmation zone.");
                        Gdx.app.error("FishSpawn", "Please check that object 'cfish' exists in 'spawn' layer on liftsea.tmx");
                    }
                } else {
                    Gdx.app.log("FishSpawn", "Cannot show cfish zone - conditions not met:");
                    if (secondDialogueCompleted) Gdx.app.log("FishSpawn", "  - secondDialogueCompleted is true");
                    if (fishBody != null) Gdx.app.log("FishSpawn", "  - fishBody is not null");
                    if (fishCombatStarted) Gdx.app.log("FishSpawn", "  - fishCombatStarted is true");
                }
            }
        }

        // Проверяем, нужно ли начать второй диалог с ответом игрока (после того, как игрок заспавнил рыбу или пропустил)
        // Второй диалог теперь не обязателен, но можно оставить для сюжета
        // if ("liftsea.tmx".equals(currentMapFileName) && !showCfishZone && !dialogueSystem.isDialogueActive() && colonelNPC != null) {
        //     // Начинаем второй диалог с ответом игрока (опционально)
        // }

        // Проверяем вход в зону cfish и подтверждение спавна рыбы
        if ("liftsea.tmx".equals(currentMapFileName) && showCfishZone && cfishZone != null && fishBody == null && !fishCombatStarted) {
            Vector2 playerCenter = playerBody.getPosition();

            // Проверяем, находится ли игрок в зоне cfish
            if (cfishZone.contains(playerCenter)) {
                if (!pendingFishSpawnConfirmation) {
                    pendingFishSpawnConfirmation = true;
                    Gdx.app.log("FishSpawn", "Player entered cfish zone, waiting for confirmation");
                }

                // Проверяем подтверждение (E или джойстик атаки)
                boolean confirmed = false;
                if (Gdx.input.isKeyJustPressed(Input.Keys.E)) {
                    confirmed = true;
                    Gdx.app.log("FishSpawn", "Fish spawn confirmed by E key");
                } else if (useVirtualJoysticks && attackJoystick != null && attackJoystick.wasJustActivated()) {
                    confirmed = true;
                    Gdx.app.log("FishSpawn", "Fish spawn confirmed by attack joystick");
                }

                if (confirmed) {
                    // Спавним рыбу в объекте spfish
                    Gdx.app.log("FishSpawn", "=== SPAWNING FISH IN spfish OBJECT ===");

                    MapLayer spawnLayer = map.getLayers().get("spawn");
                    if (spawnLayer == null) {
                        spawnLayer = map.getLayers().get("start");
                    }

                    Vector2 fishSpawnPos = null;

                    if (spawnLayer != null) {
                        for (MapObject object : spawnLayer.getObjects()) {
                            if (object instanceof RectangleMapObject) {
                                String objName = object.getName();
                                if (objName != null && objName.equals("spfish")) {
                                    Rectangle rect = ((RectangleMapObject) object).getRectangle();
                                    fishSpawnPos = new Vector2((rect.x + rect.width / 2) / PPM, (rect.y + rect.height / 2) / PPM);
                                    Gdx.app.log("FishSpawn", "*** Found spfish at " + fishSpawnPos + " ***");
                                    break;
                                }
                            }
                        }
                    }

                    // Если не нашли spfish, используем центр зоны cfish
                    if (fishSpawnPos == null) {
                        fishSpawnPos = new Vector2(cfishZone.x + cfishZone.width / 2, cfishZone.y + cfishZone.height / 2);
                        Gdx.app.log("FishSpawn", "spfish not found, using cfish center: " + fishSpawnPos);
                    }

                    // Создаем рыбу
                    createFish(fishSpawnPos);

                    // Скрываем зону cfish и помечаем диалог как завершенный
                    showCfishZone = false;
                    pendingFishSpawnConfirmation = false;
                    secondDialogueCompleted = true; // Предотвращаем повторное появление зоны

                    if (fishBody != null) {
                        Gdx.app.log("FishSpawn", "*** FISH SPAWNED SUCCESSFULLY at " + fishSpawnPos + " ***");
                    } else {
                        Gdx.app.error("FishSpawn", "*** FISH SPAWN FAILED - fishBody is null ***");
                    }
                }
            } else {
                // Игрок вышел из зоны
                if (pendingFishSpawnConfirmation) {
                    pendingFishSpawnConfirmation = false;
                    Gdx.app.log("FishSpawn", "Player left cfish zone");
                }
            }
        }

        // 3. Рендер HUD (handled later via HudRenderer)

        // 4. Рендер экрана смерти (ПЕРЕОПРЕДЕЛЯЕТ ВСЁ)
        if (isPlayerDead) {
            renderDeathScreen();
        }
        dayProgress = (dayProgress + delta * currentSpeed) % 1.0f;
        
        // --- УПРАВЛЕНИЕ НОЧНОЙ МУЗЫКОЙ ---
        updateNightMusic();
        
        // --- УПРАВЛЕНИЕ ЗВУКОМ БЕГА ---
        updateRunSound();
        
        // --- ЛОГИКА ПЕРЕХОДА: ОБНОВЛЕНИЕ ТАЙМЕРА И СМЕНА ЭКРАНА ---
        if (transitionState != TransitionState.NONE) {
            if (transitionState == TransitionState.FADE_OUT) {
                transitionTimer += delta * 0.6f; // замедляем переход
            } else if (transitionState == TransitionState.FADE_IN) {
                transitionTimer -= delta * 0.6f; // замедляем переход
            }

            // Полностью затемнен -> Смена экрана (только один раз)
            if (transitionState == TransitionState.FADE_OUT && transitionTimer >= TRANSITION_DURATION) {
                // Переключаемся на новый экран, запуская FADE_IN
                final String nextMap = targetMapName;
                final String prevMap = mapToPassAsPrevious;
                final float dp = dayProgress;
                transitionState = TransitionState.NONE; // Сбрасываем состояние, чтобы предотвратить повторную инициацию
                Gdx.app.postRunnable(() -> {
                    game.setScreen(new GameScreen(game, nextMap, TransitionState.FADE_IN, prevMap, dp));
                });
                return;
            }

            // Полностью осветлен -> Переход завершен
            if (transitionState == TransitionState.FADE_IN && transitionTimer <= 0) {
                transitionState = TransitionState.NONE;
                transitionTimer = 0;
            }
        }

        // -------------------------------------------------------------

        boolean moving = !playerBody.getLinearVelocity().isZero();
        if (attackTimer <= 0 && currentAction == Action.ATTACK) {
            currentAction = moving ?
                Action.WALK : Action.IDLE;
            stateTime = 0;
        }
        if (dashTimer <= 0 && currentAction == Action.DASH) {
            currentAction = moving ?
                Action.WALK : Action.IDLE;
            stateTime = 0;
        }

        // 2. Обновление виртуальных джойстиков (блокируем во время диалога)
        if (useVirtualJoysticks) {
            if (!dialogueSystem.isDialogueActive()) {
                attackJoystick.update(hudCamera);
                movementJoystick.update(hudCamera);
                dashButton.update(hudCamera);
            } else {
                // Во время диалога сбрасываем джойстики, чтобы они не обрабатывали ввод
                attackJoystick.reset();
                movementJoystick.reset();
            }
        }

        // 2.5. Обновление системы диалогов
        dialogueSystem.update(delta, useVirtualJoysticks ? attackJoystick : null);

        // 3. Обработка ввода, проверка телепортации и обновление физики
        handleInput();
        checkActionZones(); // Проверяем зоны действия (deistvie) - блокировка без квеста
        checkTeleport(); // Проверяем пересечение зон ТП
        questSystem.update(playerBody.getPosition()); // Обновление системы квестов

        // Обновление боя (перенесено из render для правильной работы EXP и монет)
        if (!isPaused) {
            updateCombat(delta);
        }

        if (!isPaused) {
            world.step(delta, 6, 2);
        }
        // 4. Обновление камеры мира
        updateCamera();
        // 4.5. Рендер красивого фона в пустых областях вокруг карты
        renderMapBackground(stateTime);
        // 5. Рендер Tiled Map: СЛОИ ФОНА (Под игроком)
        renderer.setView(camera);
        if (backgroundLayers != null) {
            renderer.render(backgroundLayers);
        }

        // Рендер зомби МЕЖДУ слоями карты: после фона и до персонажа/крыши
        shapeRenderer.setProjectionMatrix(camera.combined);
        game.batch.setProjectionMatrix(camera.combined);
        combatSystem.renderZombies(shapeRenderer, game.batch, zombieOverlayTexture);

        // Рендер NPC
        questSystem.renderNPCs(camera, shapeRenderer, game.batch);

        // Рендер триггера боя на кладбище (красный/золотистый круг)
        if ("leftchorch.tmx".equals(currentMapFileName) && combatSystem.hasTriggerZone()) {
            Vector2 triggerCenter = combatSystem.getTriggerCenter();
            float triggerRadius = combatSystem.getTriggerRadius();

            if (triggerCenter != null && triggerRadius > 0) {
                // Проверяем, завершен ли бой (квест выполнен)
                boolean combatCompleted = false;
                for (Quest q : questSystem.getActiveQuests()) {
                    if (q.getTitle().equals("Catch the Marauders") && q.getStatus() == Quest.QuestStatus.COMPLETED) {
                        combatCompleted = true;
                        break;
                    }
                }
                if (!combatCompleted) {
                    combatCompleted = questSystem.isQuestTitleCompleted("Catch the Marauders");
                }

                // Рисуем круг только если бой еще не начат или бой завершен
                if (!combatSystem.isCombatStarted() || combatCompleted) {
                    shapeRenderer.setProjectionMatrix(camera.combined);
                    Gdx.gl.glEnable(GL20.GL_BLEND);
                    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
                    shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

                    if (combatCompleted) {
                        // Золотистый круг после завершения боя
                        shapeRenderer.setColor(1.0f, 0.84f, 0.0f, 0.6f); // Золотистый цвет
                    } else {
                        // Красный круг до начала боя
                        shapeRenderer.setColor(1.0f, 0.0f, 0.0f, 0.6f); // Красный цвет
                    }
                    shapeRenderer.circle(triggerCenter.x, triggerCenter.y, triggerRadius, 32);
                    shapeRenderer.end();
                    Gdx.gl.glDisable(GL20.GL_BLEND);
                }
            }
        }

        // Рендер зоны cfish (красный кружок для подтверждения спавна рыбы)
        if ("liftsea.tmx".equals(currentMapFileName)) {
            // Диагностика состояния
            if (showCfishZone) {
                if (cfishZone == null) {
                    Gdx.app.error("FishSpawn", "RENDER: showCfishZone is true but cfishZone is null!");
                } else if (fishBody != null) {
                    Gdx.app.log("FishSpawn", "RENDER: showCfishZone is true but fishBody exists");
                } else if (fishCombatStarted) {
                    Gdx.app.log("FishSpawn", "RENDER: showCfishZone is true but fishCombatStarted is true");
                } else {
                    // Все условия выполнены - рендерим красный круг
                    shapeRenderer.setProjectionMatrix(camera.combined);
                    Gdx.gl.glEnable(GL20.GL_BLEND);
                    Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
                    shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

                    // Красный кружок в центре зоны cfish
                    float centerX = cfishZone.x + cfishZone.width / 2;
                    float centerY = cfishZone.y + cfishZone.height / 2;
                    float radius = Math.min(cfishZone.width, cfishZone.height) / 2;

                    // Внешний красный круг (полупрозрачный)
                    shapeRenderer.setColor(1.0f, 0.0f, 0.0f, 0.6f);
                    shapeRenderer.circle(centerX, centerY, radius, 32);

                    // Внутренний яркий красный круг
                    shapeRenderer.setColor(1.0f, 0.0f, 0.0f, 0.8f);
                    shapeRenderer.circle(centerX, centerY, radius * 0.7f, 32);

                    shapeRenderer.end();
                    Gdx.gl.glDisable(GL20.GL_BLEND);
                }
            }
        }

        // Рендер рыбы (синий квадрат)
        if (fishBody != null && fishHealth > 0) {
            shapeRenderer.setProjectionMatrix(camera.combined);
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
            shapeRenderer.setColor(0.2f, 0.4f, 0.9f, 1f); // Синий цвет
            Vector2 fishPos = fishBody.getPosition();
            float fishSize = 2.0f * getAdaptiveEntityScale(); // Адаптивный размер рыбы
            shapeRenderer.rect(fishPos.x - fishSize / 2, fishPos.y - fishSize / 2, fishSize, fishSize);
            shapeRenderer.end();
        }

        // Обновление и рендер монет
        coinSystem.update(delta, playerBody.getPosition());
        coinSystem.render(camera, shapeRenderer, game.batch);

        // Обновление и рендер выпавших предметов
        itemDropSystem.update(delta, playerBody.getPosition());
        itemDropSystem.render(camera, shapeRenderer, game.batch);


        // 6. Рендер персонажа и индикатора (Между слоями карты)
        game.batch.setProjectionMatrix(camera.combined);
        game.batch.begin();
        Vector2 pos = playerBody.getPosition();

        String animationKey = currentAction.name() + direction.name();
        Animation<TextureRegion> animation = animations.get(animationKey);
        if (animation == null) {
            animation = animations.get(Action.IDLE.name() + Direction.DOWN.name());
        }

        float currentTime = stateTime;
        if (currentAction == Action.ATTACK) {
            currentTime = ATTACK_DURATION_FIXED - attackTimer;
        }

        boolean looping = (currentAction == Action.WALK || currentAction == Action.IDLE);
        TextureRegion currentFrame = animation.getKeyFrame(currentTime, looping);

        // АПТИМИЗАЦИЯ: Корректировка Y-позиции для размещения спрайта над хитбоксом.

        // Эффект покраснения при получении урона
        if (damageEffectTimer > 0) {
            float redIntensity = damageEffectTimer / DAMAGE_EFFECT_DURATION; // От 1.0 до 0.0
            game.batch.setColor(1.0f, 1.0f - redIntensity * 0.5f, 1.0f - redIntensity * 0.5f, 1.0f);
        }

        game.batch.draw(currentFrame,
            pos.x - playerWidth / 2,
            pos.y - playerHeight / 2,
            playerWidth,
            playerHeight
        );

        // Сбрасываем цвет обратно к белому
        game.batch.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        game.batch.end();

        // 7. Рендер анимации атаки - дуга справа налево (Используем ShapeRenderer)
        if (ATTACK_INDICATOR_DURATION > 0 && transitionState == TransitionState.NONE) {
            shapeRenderer.setProjectionMatrix(camera.combined);
            // Включение смешивания для прозрачности
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

            // *** АНИМАЦИЯ УДАРА - ДУГА СПРАВА НАЛЕВО ***
            try {
                // Прогресс атаки (0.0 - начало справа, 1.0 - конец слева)
                float attackProgress = 1.0f - (ATTACK_INDICATOR_DURATION / ATTACK_INDICATOR_DURATION_FIXED);
                Vector2 playerPos = playerBody.getPosition();

                // Определяем направление удара (справа налево относительно направления персонажа)
                // Угол атаки указывает направление удара, нужно сделать дугу справа налево
                // Если attackAngle указывает в направлении атаки, то справа будет +90, слева -90

                // Радиус дуги - увеличен для более длинного удара
                float arcRadius = 1.1f; // Увеличен с 0.8 до 1.1

                // Угол дуги (от правой стороны к левой) - ИСПРАВЛЕНО: теперь правильно справа налево
                float startAngle = attackAngle - 90f; // Начинаем справа (относительно направления атаки)
                float endAngle = attackAngle + 90f;   // Заканчиваем слева (относительно направления атаки)

                // Текущий угол дуги (движется справа налево)
                // attackProgress идет от 0 (начало) к 1 (конец), поэтому идем от startAngle к endAngle
                float currentAngle = startAngle + (endAngle - startAngle) * attackProgress;

                // Позиция на дуге
                Vector2 arcPos = new Vector2(
                    playerPos.x + MathUtils.cosDeg(currentAngle) * arcRadius,
                    playerPos.y + MathUtils.sinDeg(currentAngle) * arcRadius
                );

                // Рисуем дугу удара (сектор)
                float arcWidth = 0.12f; // Ширина дуги
                float arcSweep = 30f; // Размах дуги в градусах - увеличен с 25 до 30

                // Цвет удара - яркий белый/желтый, плавно исчезает
                float alpha = 0.95f * (1.0f - attackProgress * 0.6f);

                // *** РИСУЕМ КОНТУР (ОКОНТОВКУ) УДАРА ***
                shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
                // Толщина линии контура
                Gdx.gl.glLineWidth(3.0f);
                // Цвет контура - красный/оранжевый для лучшей видимости
                shapeRenderer.setColor(1.0f, 0.3f, 0.1f, alpha * 1.0f);

                // Рисуем контур дуги (внешний и внутренний края)
                // Внешний контур (немного больше радиуса)
                shapeRenderer.arc(
                    playerPos.x,
                    playerPos.y,
                    arcRadius + arcWidth / 2,
                    currentAngle - arcSweep / 2,
                    arcSweep,
                    16
                );
                // Внутренний контур (немного меньше радиуса)
                shapeRenderer.arc(
                    playerPos.x,
                    playerPos.y,
                    arcRadius - arcWidth / 2,
                    currentAngle - arcSweep / 2,
                    arcSweep,
                    16
                );
                // Боковые линии контура
                float outerRadius = arcRadius + arcWidth / 2;
                float innerRadius = arcRadius - arcWidth / 2;
                float halfSweep = arcSweep / 2;
                Vector2 outerStart = new Vector2(
                    playerPos.x + MathUtils.cosDeg(currentAngle - halfSweep) * outerRadius,
                    playerPos.y + MathUtils.sinDeg(currentAngle - halfSweep) * outerRadius
                );
                Vector2 outerEnd = new Vector2(
                    playerPos.x + MathUtils.cosDeg(currentAngle + halfSweep) * outerRadius,
                    playerPos.y + MathUtils.sinDeg(currentAngle + halfSweep) * outerRadius
                );
                Vector2 innerStart = new Vector2(
                    playerPos.x + MathUtils.cosDeg(currentAngle - halfSweep) * innerRadius,
                    playerPos.y + MathUtils.sinDeg(currentAngle - halfSweep) * innerRadius
                );
                Vector2 innerEnd = new Vector2(
                    playerPos.x + MathUtils.cosDeg(currentAngle + halfSweep) * innerRadius,
                    playerPos.y + MathUtils.sinDeg(currentAngle + halfSweep) * innerRadius
                );
                shapeRenderer.line(outerStart.x, outerStart.y, innerStart.x, innerStart.y);
                shapeRenderer.line(outerEnd.x, outerEnd.y, innerEnd.x, innerEnd.y);
                shapeRenderer.end();
                Gdx.gl.glLineWidth(1.0f);

                // *** РИСУЕМ ЗАПОЛНЕННУЮ ДУГУ ***
                shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
                shapeRenderer.setColor(1.0f, 1.0f, 0.85f, alpha);

                // Рисуем дугу (сектор круга)
                shapeRenderer.arc(
                    playerPos.x,
                    playerPos.y,
                    arcRadius,
                    currentAngle - arcSweep / 2,
                    arcSweep,
                    16
                );

                // Добавляем яркую линию на краю дуги для эффекта размаха
                Vector2 arcEdge = new Vector2(
                    playerPos.x + MathUtils.cosDeg(currentAngle) * arcRadius,
                    playerPos.y + MathUtils.sinDeg(currentAngle) * arcRadius
                );
                shapeRenderer.setColor(1.0f, 1.0f, 0.95f, alpha * 1.2f);
                shapeRenderer.circle(arcEdge.x, arcEdge.y, arcWidth * 0.6f, 12);
            } finally {
                if (shapeRenderer.isDrawing()) {
                    shapeRenderer.end();
                }
            }
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }

        // 8. Рендер Tiled Map: СЛОИ ПЕРЕДНЕГО ПЛАНА (Над игроком)
        if (foregroundLayers != null) {
            renderer.render(foregroundLayers);
        }

        // 9. Рендер эффекта дня/ночи (накладывается поверх мира)
        TimeOverlayRenderer.render(hudCamera, shapeRenderer, dayProgress, TRANSITION_DAY_NIGHT_THRESHOLD);

        // 9.5. Рендер фонаря вокруг игрока ночью (с плавным эффектом нарастания)
        PlayerLightRenderer.render(camera, shapeRenderer, playerBody.getPosition(), dayProgress, TRANSITION_DAY_NIGHT_THRESHOLD);

        // 10. Рендер HUD (самый верхний слой)
        if (!isInventoryOpen) {
            TextureRegion playerIcon = animations.get(Action.IDLE.name() + Direction.DOWN.name()).getKeyFrame(stateTime, true);
            HudRenderer.render(
                hudCamera,
                game.batch,
                shapeRenderer,
                font,
                layout,
                playerIcon,
                stateTime,
                currentHealth,
                maxHealth,
                currentExp,
                nextLevelExp,
                playerLevel,
                dashCooldownTimer,
                dayProgress
            );
            // Рендер монет в HUD
            coinSystem.renderHUD(hudCamera, game.batch, font, layout);

            // Рендер кнопки паузы (правый верхний угол) - только если диалог не активен
            if (!dialogueSystem.isDialogueActive()) {
                renderPauseButton();
            }
        }

        // 10.5. Рендер системы диалогов (поверх всего, но джойстики скрыты)
        if (dialogueSystem.isDialogueActive()) {
            dialogueSystem.render(hudCamera, game.batch, shapeRenderer, font, layout);
        }

        // 10.5.5. Рендер красивого динамичного чёрного периметра вокруг карты
        renderMapBorder(stateTime);

        // 10.6. Рендер виртуальных джойстиков (только если диалог не активен)
        if (useVirtualJoysticks && !dialogueSystem.isDialogueActive()) {
            shapeRenderer.setProjectionMatrix(hudCamera.combined);
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

            // Рисуем заливку джойстиков и кнопки
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
            movementJoystick.render(shapeRenderer);
            // Джойстик атаки - синий, если есть взаимодействие
            if (hasInteractionAvailable()) {
                attackJoystick.render(shapeRenderer, new Color(0.2f, 0.4f, 0.9f, 0.6f)); // Синий цвет
            } else {
                attackJoystick.render(shapeRenderer);
            }
            dashButton.render(shapeRenderer);
            shapeRenderer.end();

            // Рисуем контуры джойстиков и кнопки
            shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
            movementJoystick.renderOutline(shapeRenderer);
            attackJoystick.renderOutline(shapeRenderer);
            dashButton.renderOutline(shapeRenderer);
            shapeRenderer.end();

            // Рисуем иконки на джойстиках
            game.batch.setProjectionMatrix(hudCamera.combined);
            game.batch.begin();

            // Иконка на ручке джойстика движения (движется вместе с ручкой)
            movementJoystick.renderIcon(game.batch);

            // Иконка на ручке джойстика атаки (движется вместе с ручкой)
            attackJoystick.renderIcon(game.batch);

            // Иконка на кнопке деша (в центре)
            dashButton.renderIcon(game.batch);

            game.batch.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }

        // 11. Рендер UI взаимодействия (самый верхний слой)
        drawInteractionUI();

        // Рендер диалога подтверждения телепортации (убран - подтверждение через правый стик атаки)

        // Рендер активных квестов
        if (!isInventoryOpen) {
            questSystem.renderActiveQuests(hudCamera, game.batch, font, layout);
        }

        // Рендер ХП рыбы (большой таск бар сверху экрана)
        if (fishBody != null && fishHealth > 0 && fishCombatStarted) {
            renderFishHealthBar(hudCamera, shapeRenderer, game.batch, font, layout);
        }

        // Рендер UI квестов
        questSystem.renderQuestUI(hudCamera, game.batch, shapeRenderer, font, layout);

        // Рендер сообщения зоны действия (deistvie)
        if (currentActionZoneMessage != null && actionZoneMessageTimer > 0) {
            InteractionUIRenderer.renderText(hudCamera, shapeRenderer, game.batch, font, layout,
                currentActionZoneMessage, Color.ORANGE);
        }

        // Удалено дублированное рисование оверлея (перенесено в renderTimeOverlay())
        // --- НОВОЕ: Рендер инвентаря ---
        if (isInventoryOpen) {
            InventoryUI.render(hudCamera, game.batch, shapeRenderer, font, inventory, inventoryBackground, slotTexture, lockTexture, itemPlaceholderTexture);
        }

        // 10. Рендер эффекта затемнения/осветления (самый последний слой)
        drawTransitionOverlay(delta);

        // 11. Рендер белой вспышки при завершении квеста (по бокам, сверху и снизу экрана)
        if (questCompleteFlashTimer > 0) {
            float flashProgress = questCompleteFlashTimer / QUEST_COMPLETE_FLASH_DURATION;
            float flashAlpha = 0f;

            // Плавное появление и исчезновение вспышки
            if (flashProgress > 0.5f) {
                // Исчезновение (вторая половина)
                flashAlpha = (flashProgress - 0.5f) * 2.0f; // От 0 до 1
            } else {
                // Появление (первая половина)
                flashAlpha = 1.0f - (flashProgress * 2.0f); // От 1 до 0
            }

            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

            shapeRenderer.setProjectionMatrix(hudCamera.combined);
            if (shapeRenderer.isDrawing()) {
                shapeRenderer.end();
            }
            try {
                shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
                // Менее яркая вспышка (0.3 вместо 0.8) по бокам, сверху и снизу
                float screenWidth = Gdx.graphics.getWidth();
                float screenHeight = Gdx.graphics.getHeight();
                float sideWidth = screenWidth * 0.15f; // 15% ширины экрана с каждой стороны
                float sideHeight = screenHeight * 0.15f; // 15% высоты экрана сверху и снизу

                shapeRenderer.setColor(1.0f, 1.0f, 1.0f, flashAlpha * 0.3f);
                // Левая сторона
                shapeRenderer.rect(0, 0, sideWidth, screenHeight);
                // Правая сторона
                shapeRenderer.rect(screenWidth - sideWidth, 0, sideWidth, screenHeight);
                // Верхняя сторона (только средняя часть, без перекрытия с боковыми)
                shapeRenderer.rect(sideWidth, screenHeight - sideHeight, screenWidth - 2 * sideWidth, sideHeight);
                // Нижняя сторона (только средняя часть, без перекрытия с боковыми)
                shapeRenderer.rect(sideWidth, 0, screenWidth - 2 * sideWidth, sideHeight);
            } finally {
                if (shapeRenderer.isDrawing()) {
                    shapeRenderer.end();
                }
            }
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }

        // 12. Рендер сообщения зоны действия (deistvie)
        if (currentActionZoneMessage != null && actionZoneMessageTimer > 0) {
            InteractionUIRenderer.renderText(hudCamera, shapeRenderer, game.batch, font, layout,
                currentActionZoneMessage, Color.ORANGE);
        }

        // 13. Рендер меню паузы
        if (isPaused) {
            renderPauseMenu();
        }

        // НОВОЕ: Проверка смерти
        if (currentHealth <= 0 && !isPlayerDead) {
            isPlayerDead = true;
            Gdx.app.log("GameScreen", "Player died! Showing death screen.");
            // НЕ делаем return здесь - позволяем экрану смерти отобразиться
        }

        // Рендер экрана смерти (если игрок мертв)
        if (isPlayerDead) {
            renderDeathScreen();
            handleInput(); // Позволяем только ввод для возрождения
            return;
        }

        // --- ЛОГИКА ТРИГГЕРА "Нажмите E" ---
        updateTriggerState();

        // Сохраняем состояние игрока в PlayerState перед каждым кадром
        playerState.setCurrentHealth(currentHealth);
        playerState.setMaxHealth(maxHealth);
        playerState.setPlayerLevel(playerLevel);
        playerState.setCurrentExp(currentExp);
        playerState.setNextLevelExp(nextLevelExp);
        playerState.setTotalCoins(coinSystem.getTotalCoins());
    }


    private void drawInteractionUI() {
        // Подсказка для зоны cfish (спавн рыбы)
        if ("liftsea.tmx".equals(currentMapFileName) && showCfishZone && cfishZone != null && pendingFishSpawnConfirmation && fishBody == null) {
            Vector2 playerCenter = playerBody.getPosition();
            if (cfishZone.contains(playerCenter)) {
                float screenWidth = Gdx.graphics.getWidth();
                float screenHeight = Gdx.graphics.getHeight();
                game.batch.setProjectionMatrix(hudCamera.combined);
                game.batch.begin();
                font.setColor(1.0f, 1.0f, 1.0f, 1.0f);
                String prompt = "Press E to spawn fish boss";
                layout.setText(font, prompt);
                float promptX = (screenWidth - layout.width) / 2;
                float promptY = screenHeight * 0.3f; // Верхняя треть экрана
                font.draw(game.batch, prompt, promptX, promptY);
                game.batch.end();
            }
        }

        // Все остальные надписи "Press E" убраны - теперь используются визуальные индикаторы
    }

    /**
     * Добавляет предмет в инвентарь (в первый свободный слот)
     */
    private void addItemToInventory(Item item) {
        Array<Item> storage = inventory.getStorage();
        for (int i = 0; i < inventory.getUnlockedSlots(); i++) {
            if (storage.get(i) == null) {
                storage.set(i, item);
                Gdx.app.log("GameScreen", "Item added to inventory slot " + i + ": " + item.getName());
                return;
            }
        }
        // Если все слоты заняты, выводим сообщение
        Gdx.app.log("GameScreen", "Inventory is full! Cannot add item: " + item.getName());
    }

    /**
     * Рендерит диалог подтверждения телепортации.
     */
    private void renderTeleportConfirmation() {
        if (pendingTeleportZone == null) return;

        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();
        float padding = 20;
        float dialogWidth = 400;
        float dialogHeight = 150;
        float dialogX = (screenWidth - dialogWidth) / 2;
        float dialogY = screenHeight * 0.3f;

        // Фон диалога
        shapeRenderer.setProjectionMatrix(hudCamera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.15f, 0.12f, 0.1f, 0.95f);
        shapeRenderer.rect(dialogX, dialogY, dialogWidth, dialogHeight);
        shapeRenderer.setColor(0.4f, 0.3f, 0.15f, 1f);
        shapeRenderer.rect(dialogX, dialogY + dialogHeight - 40, dialogWidth, 40);
        shapeRenderer.end();

        // Рамка (рисуем несколько линий для эффекта толстой рамки)
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(0.6f, 0.5f, 0.3f, 1f);
        // Рисуем рамку несколько раз для эффекта толщины
        for (int i = 0; i < 3; i++) {
            float offset = i * 0.5f;
            shapeRenderer.rect(dialogX - offset, dialogY - offset, dialogWidth + offset * 2, dialogHeight + offset * 2);
        }
        shapeRenderer.end();

        // Текст
        game.batch.setProjectionMatrix(hudCamera.combined);
        game.batch.begin();

        font.getData().setScale(1.5f); // Размер для заголовка
        font.setColor(0.9f, 0.8f, 0.5f, 1f);
        String title = "Do you want to enter?";
        layout.setText(font, title);
        float titleX = dialogX + (dialogWidth - layout.width) / 2;
        font.draw(game.batch, title, titleX, dialogY + dialogHeight - padding);

        font.getData().setScale(1.2f); // Размер для подсказки
        font.setColor(Color.WHITE);
        String prompt = "Press ESC to cancel";
        layout.setText(font, prompt);
        float promptX = dialogX + (dialogWidth - layout.width) / 2;
        font.draw(game.batch, prompt, promptX, dialogY + padding + 20);

        game.batch.end();
        font.getData().setScale(1.0f); // Возвращаем базовый масштаб
    }

    /**
     * Отрисовывает экран смерти.
     */
    private void renderDeathScreen() {
        // 1. Полное затемнение
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.setProjectionMatrix(hudCamera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(new Color(0, 0, 0, 1.0f)); // Полностью черный
        shapeRenderer.rect(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        // 2. Надпись "YOU DIED" большими буквами по центру
        game.batch.setProjectionMatrix(hudCamera.combined);
        game.batch.begin();
        font.getData().setScale(4.0f); // Большой размер для заголовка смерти

        String title = "YOU DIED";
        layout.setText(font, title);
        float xTitle = (Gdx.graphics.getWidth() - layout.width) / 2;
        float yTitle = Gdx.graphics.getHeight() / 2; // По центру по вертикали
        font.setColor(Color.RED);
        font.draw(game.batch, title, xTitle, yTitle);

        font.getData().setScale(1.0f); // Возвращаем базовый масштаб

        game.batch.end();
        font.getData().setScale(1.0f); // Возвращаем базовый масштаб
    }

    // --- НОВЫЙ МЕТОД: Рендер инвентаря ---




    /**
     * Рисует интерфейс (HUD) с данными игрока.
     */

    /**
     * Рисует меню паузы
     */
    private void renderPauseMenu() {
        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();

        // Затемнение фона
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.setProjectionMatrix(hudCamera.combined);
        if (shapeRenderer.isDrawing()) {
            shapeRenderer.end();
        }
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0, 0, 0, 0.7f);
        shapeRenderer.rect(0, 0, screenWidth, screenHeight);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        // Рендер текста меню
        game.batch.setProjectionMatrix(hudCamera.combined);
        game.batch.begin();
        font.setColor(Color.WHITE);
        font.getData().setScale(2.0f);

        float centerX = screenWidth / 2f;
        float startY = screenHeight / 2f + 80f;
        float lineHeight = 60f;

        String[] options = {"Settings", "Save", "Exit to Menu"};
        for (int i = 0; i < options.length; i++) {
            String text = options[i];
            if (i == pauseMenuSelection) {
                text = "> " + text + " <";
                font.setColor(Color.YELLOW);
            } else {
                font.setColor(Color.WHITE);
            }

            layout.setText(font, text);
            float x = centerX - layout.width / 2f;
            float y = startY - i * lineHeight;
            font.draw(game.batch, text, x, y);

            // Сохраняем позицию опции для обработки кликов
            if (pauseMenuOptionBounds[i] == null) {
                pauseMenuOptionBounds[i] = new Rectangle();
            }
            pauseMenuOptionBounds[i].set(x - 20, y - layout.height - 5, layout.width + 40, layout.height + 10);
        }

        font.getData().setScale(1.0f); // Возвращаем размер шрифта
        game.batch.end();
    }

    /**
     * Рендерит кнопку паузы в правом верхнем углу экрана
     */
    private void renderPauseButton() {
        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();
        float buttonSize = 120f; // Увеличенный размер кнопки (было 60f)
        float padding = 30f; // Отступ
        float buttonX = screenWidth - buttonSize - padding - 400f; // Левее, чтобы не закрывать элементы
        float buttonY = screenHeight - buttonSize - padding;

        // Рисуем текстуру кнопки паузы (option.png)
        if (pauseButtonTexture != null) {
            game.batch.setProjectionMatrix(hudCamera.combined);
            game.batch.begin();
            game.batch.draw(pauseButtonTexture, buttonX, buttonY, buttonSize, buttonSize);
            game.batch.end();
        } else {
            // Fallback: рисуем простую кнопку, если текстура не загружена
            shapeRenderer.setProjectionMatrix(hudCamera.combined);
            if (shapeRenderer.isDrawing()) {
                shapeRenderer.end();
            }
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
            shapeRenderer.setColor(0.2f, 0.2f, 0.2f, 0.8f);
            shapeRenderer.rect(buttonX - 5, buttonY - 5, buttonSize + 10, buttonSize + 10);
            shapeRenderer.end();
        }

        // Сохраняем позицию кнопки для обработки кликов (в координатах HUD камеры)
        if (pauseButtonBounds == null) {
            pauseButtonBounds = new Rectangle();
        }
        pauseButtonBounds.set(buttonX, buttonY, buttonSize, buttonSize);
    }

    /**
     * Рендерит красивый динамичный фон в пустых областях вокруг карты
     */
    private void renderMapBackground(float stateTime) {
        if (map == null) return;
        
        // Получаем размеры карты
        Integer mapWidthTiles = map.getProperties().get("width", Integer.class);
        Integer mapHeightTiles = map.getProperties().get("height", Integer.class);
        Integer tileWidth = map.getProperties().get("tilewidth", Integer.class);
        Integer tileHeight = map.getProperties().get("tileheight", Integer.class);
        
        if (mapWidthTiles == null || mapHeightTiles == null || tileWidth == null || tileHeight == null) {
            return;
        }
        
        // Размеры карты в единицах мира
        float mapWidth = (mapWidthTiles * tileWidth) / PPM;
        float mapHeight = (mapHeightTiles * tileHeight) / PPM;
        
        // Границы карты
        float mapLeft = 0;
        float mapRight = mapWidth;
        float mapBottom = 0;
        float mapTop = mapHeight;
        
        // Границы видимой области камеры
        float viewportWidth = camera.viewportWidth;
        float viewportHeight = camera.viewportHeight;
        float viewLeft = camera.position.x - viewportWidth / 2f;
        float viewRight = camera.position.x + viewportWidth / 2f;
        float viewBottom = camera.position.y - viewportHeight / 2f;
        float viewTop = camera.position.y + viewportHeight / 2f;
        
        // Определяем, нужно ли рендерить фон (если камера выходит за пределы карты)
        boolean needLeft = viewLeft < mapLeft;
        boolean needRight = viewRight > mapRight;
        boolean needBottom = viewBottom < mapBottom;
        boolean needTop = viewTop > mapTop;
        
        if (!needLeft && !needRight && !needBottom && !needTop) {
            return; // Камера полностью внутри карты, фон не нужен
        }
        
        // Динамические параметры для красивого фона
        float time1 = stateTime * 0.5f;
        float time2 = stateTime * 0.7f;
        float pulse1 = 0.5f + 0.3f * MathUtils.sin(time1);
        float pulse2 = 0.4f + 0.4f * MathUtils.sin(time2);
        
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        
        // Левая область (если камера выходит за левый край карты)
        if (needLeft) {
            float leftWidth = mapLeft - viewLeft;
            // Красивый градиентный фон с динамикой
            for (int i = 0; i < 30; i++) {
                float progress = i / 30f;
                float alpha = (0.3f + pulse1 * 0.2f) * (1.0f - progress * 0.7f);
                // Тёмно-серый с лёгким оттенком в зависимости от времени суток
                float dayFactor = MathUtils.clamp((dayProgress - 0.25f) / 0.5f, 0f, 1f);
                float r = 0.05f + dayFactor * 0.1f;
                float g = 0.05f + dayFactor * 0.1f;
                float b = 0.08f + dayFactor * 0.15f;
                shapeRenderer.setColor(r, g, b, alpha);
                shapeRenderer.rect(viewLeft + leftWidth * progress, viewBottom, 
                    leftWidth * 0.05f, viewTop - viewBottom);
            }
        }
        
        // Правая область (если камера выходит за правый край карты)
        if (needRight) {
            float rightWidth = viewRight - mapRight;
            for (int i = 0; i < 30; i++) {
                float progress = i / 30f;
                float alpha = (0.3f + pulse1 * 0.2f) * (1.0f - progress * 0.7f);
                float dayFactor = MathUtils.clamp((dayProgress - 0.25f) / 0.5f, 0f, 1f);
                float r = 0.05f + dayFactor * 0.1f;
                float g = 0.05f + dayFactor * 0.1f;
                float b = 0.08f + dayFactor * 0.15f;
                shapeRenderer.setColor(r, g, b, alpha);
                shapeRenderer.rect(mapRight + rightWidth * progress, viewBottom, 
                    rightWidth * 0.05f, viewTop - viewBottom);
            }
        }
        
        // Нижняя область (если камера выходит за нижний край карты)
        if (needBottom) {
            float bottomHeight = mapBottom - viewBottom;
            for (int i = 0; i < 30; i++) {
                float progress = i / 30f;
                float alpha = (0.3f + pulse2 * 0.2f) * (1.0f - progress * 0.7f);
                float dayFactor = MathUtils.clamp((dayProgress - 0.25f) / 0.5f, 0f, 1f);
                float r = 0.05f + dayFactor * 0.1f;
                float g = 0.05f + dayFactor * 0.1f;
                float b = 0.08f + dayFactor * 0.15f;
                shapeRenderer.setColor(r, g, b, alpha);
                shapeRenderer.rect(Math.max(viewLeft, mapLeft), viewBottom + bottomHeight * progress, 
                    Math.min(viewRight, mapRight) - Math.max(viewLeft, mapLeft), bottomHeight * 0.05f);
            }
        }
        
        // Верхняя область (если камера выходит за верхний край карты)
        if (needTop) {
            float topHeight = viewTop - mapTop;
            for (int i = 0; i < 30; i++) {
                float progress = i / 30f;
                float alpha = (0.3f + pulse2 * 0.2f) * (1.0f - progress * 0.7f);
                float dayFactor = MathUtils.clamp((dayProgress - 0.25f) / 0.5f, 0f, 1f);
                float r = 0.05f + dayFactor * 0.1f;
                float g = 0.05f + dayFactor * 0.1f;
                float b = 0.08f + dayFactor * 0.15f;
                shapeRenderer.setColor(r, g, b, alpha);
                shapeRenderer.rect(Math.max(viewLeft, mapLeft), mapTop + topHeight * progress, 
                    Math.min(viewRight, mapRight) - Math.max(viewLeft, mapLeft), topHeight * 0.05f);
            }
        }
        
        // Углы (если камера выходит за углы карты)
        if (needLeft && needBottom) {
            float cornerSize = Math.min(mapLeft - viewLeft, mapBottom - viewBottom);
            for (int i = 0; i < 20; i++) {
                float progress = i / 20f;
                float alpha = (0.25f + pulse1 * 0.15f) * (1.0f - progress);
                float dayFactor = MathUtils.clamp((dayProgress - 0.25f) / 0.5f, 0f, 1f);
                float r = 0.05f + dayFactor * 0.1f;
                float g = 0.05f + dayFactor * 0.1f;
                float b = 0.08f + dayFactor * 0.15f;
                shapeRenderer.setColor(r, g, b, alpha);
                shapeRenderer.circle(mapLeft, mapBottom, cornerSize * (1f - progress), 16);
            }
        }
        
        if (needRight && needBottom) {
            float cornerSize = Math.min(viewRight - mapRight, mapBottom - viewBottom);
            for (int i = 0; i < 20; i++) {
                float progress = i / 20f;
                float alpha = (0.25f + pulse1 * 0.15f) * (1.0f - progress);
                float dayFactor = MathUtils.clamp((dayProgress - 0.25f) / 0.5f, 0f, 1f);
                float r = 0.05f + dayFactor * 0.1f;
                float g = 0.05f + dayFactor * 0.1f;
                float b = 0.08f + dayFactor * 0.15f;
                shapeRenderer.setColor(r, g, b, alpha);
                shapeRenderer.circle(mapRight, mapBottom, cornerSize * (1f - progress), 16);
            }
        }
        
        if (needLeft && needTop) {
            float cornerSize = Math.min(mapLeft - viewLeft, viewTop - mapTop);
            for (int i = 0; i < 20; i++) {
                float progress = i / 20f;
                float alpha = (0.25f + pulse1 * 0.15f) * (1.0f - progress);
                float dayFactor = MathUtils.clamp((dayProgress - 0.25f) / 0.5f, 0f, 1f);
                float r = 0.05f + dayFactor * 0.1f;
                float g = 0.05f + dayFactor * 0.1f;
                float b = 0.08f + dayFactor * 0.15f;
                shapeRenderer.setColor(r, g, b, alpha);
                shapeRenderer.circle(mapLeft, mapTop, cornerSize * (1f - progress), 16);
            }
        }
        
        if (needRight && needTop) {
            float cornerSize = Math.min(viewRight - mapRight, viewTop - mapTop);
            for (int i = 0; i < 20; i++) {
                float progress = i / 20f;
                float alpha = (0.25f + pulse1 * 0.15f) * (1.0f - progress);
                float dayFactor = MathUtils.clamp((dayProgress - 0.25f) / 0.5f, 0f, 1f);
                float r = 0.05f + dayFactor * 0.1f;
                float g = 0.05f + dayFactor * 0.1f;
                float b = 0.08f + dayFactor * 0.15f;
                shapeRenderer.setColor(r, g, b, alpha);
                shapeRenderer.circle(mapRight, mapTop, cornerSize * (1f - progress), 16);
            }
        }
        
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }
    
    /**
     * Рендерит красивый динамичный чёрный периметр вокруг видимой области карты
     */
    private void renderMapBorder(float stateTime) {
        // Получаем границы видимой области камеры
        float viewportWidth = camera.viewportWidth;
        float viewportHeight = camera.viewportHeight;
        float left = camera.position.x - viewportWidth / 2f;
        float right = camera.position.x + viewportWidth / 2f;
        float bottom = camera.position.y - viewportHeight / 2f;
        float top = camera.position.y + viewportHeight / 2f;
        
        // Толщина периметра (динамичная - пульсирует)
        float pulse = 0.5f + 0.3f * MathUtils.sin(stateTime * 2f); // Пульсация от 0.2 до 0.8
        float borderThickness = 0.15f * pulse; // Толщина в единицах мира
        
        // Интенсивность свечения (динамичная)
        float glowIntensity = 0.7f + 0.3f * MathUtils.sin(stateTime * 1.5f); // От 0.4 до 1.0
        
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.setProjectionMatrix(camera.combined);
        
        // Рисуем периметр с градиентом и свечением
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        
        // Верхняя граница
        for (int i = 0; i < 20; i++) {
            float progress = i / 20f;
            float alpha = glowIntensity * (1.0f - progress * 0.5f); // Градиент прозрачности
            shapeRenderer.setColor(0f, 0f, 0f, alpha);
            shapeRenderer.rect(left, top - borderThickness * (1f - progress), 
                right - left, borderThickness * 0.1f);
        }
        
        // Нижняя граница
        for (int i = 0; i < 20; i++) {
            float progress = i / 20f;
            float alpha = glowIntensity * (1.0f - progress * 0.5f);
            shapeRenderer.setColor(0f, 0f, 0f, alpha);
            shapeRenderer.rect(left, bottom + borderThickness * progress, 
                right - left, borderThickness * 0.1f);
        }
        
        // Левая граница
        for (int i = 0; i < 20; i++) {
            float progress = i / 20f;
            float alpha = glowIntensity * (1.0f - progress * 0.5f);
            shapeRenderer.setColor(0f, 0f, 0f, alpha);
            shapeRenderer.rect(left + borderThickness * progress, bottom, 
                borderThickness * 0.1f, top - bottom);
        }
        
        // Правая граница
        for (int i = 0; i < 20; i++) {
            float progress = i / 20f;
            float alpha = glowIntensity * (1.0f - progress * 0.5f);
            shapeRenderer.setColor(0f, 0f, 0f, alpha);
            shapeRenderer.rect(right - borderThickness * (1f - progress), bottom, 
                borderThickness * 0.1f, top - bottom);
        }
        
        // Основной периметр (толстые линии)
        shapeRenderer.setColor(0f, 0f, 0f, glowIntensity * 0.9f);
        
        // Верх
        shapeRenderer.rect(left, top - borderThickness, right - left, borderThickness);
        // Низ
        shapeRenderer.rect(left, bottom, right - left, borderThickness);
        // Лево
        shapeRenderer.rect(left, bottom, borderThickness, top - bottom);
        // Право
        shapeRenderer.rect(right - borderThickness, bottom, borderThickness, top - bottom);
        
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    // Прямоугольник для кнопки паузы
    private Rectangle pauseButtonBounds = null;
    // Прямоугольники для опций меню паузы
    private Rectangle[] pauseMenuOptionBounds = new Rectangle[PAUSE_MENU_OPTIONS];

    /**
     * Рисует наложение для эффекта перехода (затемнение/осветление).
     */
    private void drawTransitionOverlay(float delta) {
        if (transitionState == TransitionState.NONE) return;
        boolean fadeOut = transitionState == TransitionState.FADE_OUT;
        TransitionOverlayRenderer.render(hudCamera, shapeRenderer, transitionTimer, TRANSITION_DURATION, fadeOut);
    }

    @Override
    public void resize(int width, int height) {
        // Обновление Viewport'ов
        camera.viewportWidth = (width / PPM) * getAdaptiveCameraZoomFactor();
        camera.viewportHeight = (height / PPM) * getAdaptiveCameraZoomFactor();
        camera.update();

        hudCamera.setToOrtho(false, width, height);
        hudViewport.update(width, height, true);

        // Обновляем позиции джойстиков при изменении размера экрана
        if (movementJoystick != null && attackJoystick != null && dashButton != null) {
            float joystickRadius = 180f; // Увеличен с 120f до 180f
            float knobRadius = 70f; // Увеличен с 45f до 70f
            float leftJoystickX = joystickRadius + 40f;
            float rightJoystickX = width - joystickRadius - 40f;
            float joystickY = joystickRadius + 40f;

            movementJoystick.setCenter(leftJoystickX, joystickY);
            attackJoystick.setCenter(rightJoystickX, joystickY);

            // Обновляем позицию кнопки деша
            float dashButtonRadius = 75f; // Увеличен с 50f до 75f
            float dashButtonY = joystickY + joystickRadius + dashButtonRadius + 20f;
            dashButton.setCenter(rightJoystickX, dashButtonY);
        }
    }

    /**
     * Обновляет воспроизведение звука бега при быстром движении (dash)
     */
    private void updateRunSound() {
        if (runSound == null) {
            Gdx.app.log("GameScreen", "Run sound is null!");
            return;
        }
        
        // Проверяем, активен ли dash (быстрое движение)
        boolean isRunning = dashTimer > 0;
        
        if (isRunning && !wasRunning) {
            // Начинаем воспроизведение звука бега
            if (runSoundId == -1) {
                float volume = MainMenuScreen.getMusicVolume();
                if (volume > 0) {
                    runSoundId = runSound.loop(volume);
                    Gdx.app.log("GameScreen", "Run sound started with volume: " + volume + ", soundId: " + runSoundId);
                } else {
                    Gdx.app.log("GameScreen", "Run sound not started - volume is 0");
                }
            }
            wasRunning = true;
        } else if (!isRunning && wasRunning) {
            // Останавливаем звук бега
            if (runSoundId != -1) {
                runSound.stop(runSoundId);
                Gdx.app.log("GameScreen", "Run sound stopped, soundId was: " + runSoundId);
                runSoundId = -1;
            }
            wasRunning = false;
        } else if (isRunning && runSoundId != -1) {
            // Обновляем громкость звука бега, если он уже играет
            float volume = MainMenuScreen.getMusicVolume();
            runSound.setVolume(runSoundId, volume);
        }
    }

    /**
     * Обновляет воспроизведение ночной музыки в зависимости от карты и времени суток
     */
    private void updateNightMusic() {
        if (nightMusic == null) return;
        
        // Проверяем, находится ли игрок на карте, где должна играть ночная музыка
        boolean isNightMusicMap = false;
        for (String mapName : NIGHT_MUSIC_MAPS) {
            if (currentMapFileName.equals(mapName)) {
                isNightMusicMap = true;
                break;
            }
        }
        
        // Определяем, ночь ли сейчас (dayProgress < 0.25 или > 0.75)
        boolean isNight = dayProgress < 0.25f || dayProgress > 0.75f;
        
        // Если мы на нужной карте и ночь
        if (isNightMusicMap && isNight) {
            if (!nightMusic.isPlaying()) {
                // Загружаем громкость из настроек
                float volume = MainMenuScreen.getMusicVolume();
                nightMusic.setVolume(volume);
                nightMusic.play();
                Gdx.app.log("GameScreen", "Night music started on map: " + currentMapFileName);
            } else {
                // Обновляем громкость, если она изменилась в настройках
                float volume = MainMenuScreen.getMusicVolume();
                nightMusic.setVolume(volume);
            }
            wasNight = true;
        } else {
            // Если не ночь или не на нужной карте - останавливаем музыку
            if (nightMusic.isPlaying()) {
                nightMusic.stop();
                Gdx.app.log("GameScreen", "Night music stopped (day or wrong map)");
            }
            wasNight = false;
        }
    }

    @Override
    public void dispose() {
        // Останавливаем и освобождаем ночную музыку
        if (nightMusic != null) {
            if (nightMusic.isPlaying()) {
                nightMusic.stop();
            }
            nightMusic.dispose();
            nightMusic = null;
        }
        
        // Останавливаем и освобождаем звуковые эффекты
        if (runSound != null) {
            if (runSoundId != -1) {
                runSound.stop(runSoundId);
                runSoundId = -1;
            }
            runSound.dispose();
            runSound = null;
        }
        if (damageSound != null) {
            damageSound.dispose();
            damageSound = null;
        }
        if (swordSound != null) {
            swordSound.dispose();
            swordSound = null;
        }
        
        map.dispose();
        renderer.dispose();
        world.dispose();
        debugRenderer.dispose();
        shapeRenderer.dispose();
        font.dispose();

        // --- НОВОЕ: Освобождение ресурсов инвентаря ---
        if (inventoryBackground != null) inventoryBackground.dispose();
        if (slotTexture != null) slotTexture.dispose();
        if (lockTexture != null) lockTexture.dispose();
        if (itemPlaceholderTexture != null) itemPlaceholderTexture.dispose();
        if (zombieOverlayTexture != null) zombieOverlayTexture.dispose();
        if (pauseButtonTexture != null) pauseButtonTexture.dispose();

        // Освобождение ресурсов анимации (текстур)
        for (Animation<TextureRegion> anim : animations.values()) {
            TextureRegion[] frames = anim.getKeyFrames();
            // Освобождаем только если это текстура, созданная в loadAnimations
            if (frames.length > 0 && frames[0] != null) {
                com.badlogic.gdx.graphics.Texture texture = frames[0].getTexture();
                if (texture != null) {
                    texture.dispose();
                }
            }
        }
    }
}
