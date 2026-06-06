package mygoodworld.com;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Application.ApplicationType;

/**
 * Константы для Box2D и общих настроек
 */
public final class Constants {





    // Pixels Per Meter. Определяет, сколько пикселей соответствует одному метру в Box2D.
    // 32 пикселя = 1 метр.
    public static final float PPM = 32.0f;


    // Масштаб игры
    public static final float PLAYER_SCALE = 0.5f; // Еще уменьшенный размер персонажа (было 0.6f)
    public static final float CAMERA_ZOOM_FACTOR = 1.0f; // Камера дальше (1.0 = нормальный зум, камера в 2 раза дальше чем было)

    // Скорость персонажа в метрах в секунду (для Box2D)
    public static final float PLAYER_SPEED = 4.0f;

    // Имя слоя объектов в Tiled, который содержит коллизии (стены, препятствия и т.д.)
    // Новые константы для рывка
    public static final float DASH_SPEED_MULTIPLIER = 6.0f; // Во сколько раз быстрее рывок (5x)
    public static final float DASH_DURATION = 0.15f; // Длительность рывка в секундах
    public static final float DASH_COOLDOWN = 0.6f;
    // В файле Constants.java, добавьте в секцию, где определены PLAYER_SPEED, PPM и т.п.

    // --- БОЕВЫЕ ХАРАКТЕРИСТИКИ ---
    public static final float PLAYER_DAMAGE = 2.0f; // Урон игрока (по запросу)

    // --- ХАРАКТЕРИСТИКИ ЗОМБИ ---
    public static final float ZOMBIE_SPEED = PLAYER_SPEED * 0.8f; // Медленнее игрока (3.2 m/s)
    public static final float ZOMBIE_DAMAGE = 10.0f; // Урон зомби (по запросу)
    public static final float ZOMBIE_HP = 5.0f; // Здоровье зомби
    public static final float ZOMBIE_ATTACK_RANGE = 1.0f; // Уменьшен радиус удара зомби
    public static final float ZOMBIE_COLLISION_RADIUS = 0.5f; // Уменьшен размер коллизии относительно игрока
    public static final float ZOMBIE_VISUAL_SCALE = 0.25f; // Зомби в 2 раза меньше (в 4 раза меньше относительно базового размера игрока)

    public static final String COLLISION_LAYER_NAME = "сollision";
    
    // Фильтры коллизий Box2D
    public static final short PLAYER_CATEGORY = 0x0001;
    public static final short ZOMBIE_CATEGORY = 0x0002;
    public static final short WALL_CATEGORY = 0x0004;
    public static final short FISH_CATEGORY = 0x0004; // Рыба использует ту же категорию, что и обычные стены
    public static final short WALL_S_CATEGORY = 0x0008; // Стены "s" - коллидируют с игроком, но не с рыбой
    public static final short PLAYER_MASK = ZOMBIE_CATEGORY | WALL_CATEGORY | WALL_S_CATEGORY; // Обычно коллидирует с зомби, стенами и стенами "s"
    public static final short PLAYER_DASH_MASK = WALL_CATEGORY | WALL_S_CATEGORY; // Во время деша только со стенами
    public static final short ZOMBIE_MASK = PLAYER_CATEGORY; // Зомби коллидирует только с игроком
    public static final short WALL_MASK = PLAYER_CATEGORY; // Стены коллидируют только с игроком

    // --- ФИЗИКА И МАСШТАБИРОВАНИЕ ---


    // --- НАСТРОЙКИ ХИТБОКСА (Box2D) ---
    // Ширина коллизионного тела (16 пикселей = 0.5 метра, если PPM=32)
    public static final float PLAYER_COLLISION_WIDTH = 0.35f;
    // Высота коллизионного тела (12 пикселей = 0.375 метра)
    public static final float PLAYER_COLLISION_HEIGHT = 0.25f;
    // Смещение центра хитбокса по Y.
    // Если спрайт 32x32, и мы хотим, чтобы хитбокс был у ног (внизу спрайта),
    // то нужно сместить его вниз: (PLAYER_COLLISION_HEIGHT/2 - SPRITE_HEIGHT/PPM/2)
    public static final float PLAYER_COLLISION_Y_OFFSET = -0.1f;

    // --- НАСТРОЙКИ СПРАЙТОВ (Для отрисовки) ---
    // Это размеры вашего спрайта в пикселях.
    // Если ваши спрайты 32x32, замените 16 на 32.
    public static final float SPRITE_WIDTH_PIXELS = 16f;
    public static final float SPRITE_HEIGHT_PIXELS = 16f;
    // Коэффициент масштабирования спрайта при отрисовке (должен быть 1.0f или около того)

    // --- АНИМАЦИИ ---
    public static final float IDLE_FRAME_DURATION = 0.5f; // Длительность кадра бездействия

    // --- ПУТИ К ТЕКСТУРАМ (ЗАМЕНИТЕ НА СВОИ!) ---
    // ВСЕ ВАШИ ФАЙЛЫ ДОЛЖНЫ ЛЕЖАТЬ В ПАПКЕ 'assets'
    // Вам нужно будет создать 8 файлов для IDLE (по 2 на направление)
    public static final String TEXTURE_IDLE_DOWN_1 = "hero_16x16_idle_south1.png";
    public static final String TEXTURE_IDLE_DOWN_2 = "hero_16x16_idle_south2.png";
    public static final String TEXTURE_IDLE_UP_1 = "hero_16x16_idle_north1.png";
    public static final String TEXTURE_IDLE_UP_2 = "hero_16x16_idle_north2.png";
    public static final String TEXTURE_IDLE_LEFT_1 = "hero_16x16_idle_east1.png"; // Используется "east" для "left" в оригинале
    public static final String TEXTURE_IDLE_LEFT_2 = "hero_16x16_idle_east2.png";
    public static final String TEXTURE_IDLE_RIGHT_1 = "hero_16x16_idle_west1.png"; // Используется "west" для "right" в оригинале
    public static final String TEXTURE_IDLE_RIGHT_2 = "hero_16x16_idle_west2.png";

    // Плейсхолдеры для UI - можно заменить на свои иконки
    public static final String UI_SLOT_TEXTURE = "slot.png";
    public static final String UI_LOCK_TEXTURE = "close.png";
    public static final String UI_INVENTORY_BG = "menyskin.png";
    public static final String UI_ITEM_PLACEHOLDER = "menyskin.png";

    // --- ЛОГИКА ДЕЙСТВИЙ ---

    public static final float ATTACK_DURATION = 0.3f;
    public static float ATTACK_INDICATOR_DURATION = 0.2f;

    // --- ЛОГИКА ДЕНЬ/НОЧЬ ---
    public static final float DAY_DURATION_SECONDS = 4f * 60f;
    public static final float NIGHT_DURATION_SECONDS = 2f * 60f;
    public static final float DAY_PROGRESS_SPEED = 0.5f / DAY_DURATION_SECONDS;
    public static final float NIGHT_PROGRESS_SPEED = 0.5f / NIGHT_DURATION_SECONDS;


    // --- ИНВЕНТАРЬ (АДАПТИВНАЯ ВЁРСТКА) ---
    public static final float INVENTORY_WIDTH_PERCENT = 0.8f;
    // Занимаемая ширина экрана (80%)
    public static final float INVENTORY_HEIGHT_PERCENT = 0.8f;
    // Занимаемая высота экрана (80%)
    public static final float INVENTORY_BASE_PADDING = 20f;
    // Базовый отступ внутри окна (в пикселях)

    public static final int STORAGE_COLS = 8;
    // Количество колонок в сетке хранения. Влияет на размер слотов.
    public static final float EQUIP_SECTION_RATIO = 0.25f;
    // Отношение ширины секции экипировки (слева) к общей ширине инвентаря (25%)
    public static final float STORAGE_SLOT_SPACING_RATIO = 0.1f;
    // Отступ между слотами хранения: 10% от размера слота
    public static final float EQUIP_SLOT_VERTICAL_SPACING_RATIO = 0.2f;
    // Отступ между слотами экипировки: 20% от размера слота

        // Скорость персонажа в метрах в секунду (для Box2D)


    // Имя слоя объектов в Tiled, который содержит коллизии (стены, препятствия и т.д.)
    // Новые константы для рывка


    // --- БОЕВЫЕ ХАРАКТЕРИСТИКИ ИГРОКА ---

    public static final float PLAYER_MAX_HEALTH = 100f; // Максимальное здоровье игрока (предполагаем 100)
    public static final float PLAYER_KNOCKBACK_STRENGTH = 3.0f; // Сила отбрасывания игрока при получении урона

    // --- БОЕВЫЕ ХАРАКТЕРИСТИКИ ЗОМБИ (новые) ---
    public static final float ZOMBIE_MAX_HEALTH = 10f; // ХП зомби
    public static final float ZOMBIE_KNOCKBACK_STRENGTH = 3.0f; // Сила отбрасывания зомби при получении урона

    public static final float ZOMBIE_ATTACK_DURATION = 0.5f; // Длительность анимации атаки
    public static final float ZOMBIE_ATTACK_COOLDOWN = 1.5f; // Кулдаун между атаками

    // --- ЛОГИКА АНИМАЦИИ ЗОМБИ ---
    public static final float ZOMBIE_EMERGE_DURATION = 1.5f; // Время появления из-под земли

    // --- КОНСТАНТЫ СМЕРТИ И HUD ---
    public static final float DEATH_SCREEN_DURATION = 3.0f; // Время отображения экрана смерти до респавна
    public static final String HUD_PROMPT_TEXT = "Press E";

    // --- АДАПТАЦИЯ ДЛЯ МОБИЛЬНЫХ УСТРОЙСТВ ---
    // Множитель масштаба для мобильных устройств (камера ближе в 4 раза, элементы больше в 4 раза)
    private static final float MOBILE_SCALE_MULTIPLIER = 4.0f;
    
    /**
     * Проверяет, запущена ли игра на мобильном устройстве (Android или iOS)
     */
    public static boolean isMobile() {
        if (Gdx.app == null) return false;
        ApplicationType type = Gdx.app.getType();
        return type == ApplicationType.Android || type == ApplicationType.iOS;
    }
    
    /**
     * Возвращает адаптивный масштаб игрока (больше на мобильных устройствах)
     */
    public static float getAdaptivePlayerScale() {
        return isMobile() ? PLAYER_SCALE * MOBILE_SCALE_MULTIPLIER : PLAYER_SCALE;
    }
    
    /**
     * Возвращает адаптивный фактор зума камеры (ближе на мобильных устройствах)
     */
    public static float getAdaptiveCameraZoomFactor() {
        return isMobile() ? CAMERA_ZOOM_FACTOR / MOBILE_SCALE_MULTIPLIER : CAMERA_ZOOM_FACTOR;
    }
    
    /**
     * Возвращает адаптивный масштаб для зомби и других сущностей
     */
    public static float getAdaptiveEntityScale() {
        return isMobile() ? MOBILE_SCALE_MULTIPLIER : 1.0f;
    }

    private Constants() {
        // Запрет создания экземпляров
    }
}
