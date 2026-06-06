package mygoodworld.com;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.input.GestureDetector;
import com.badlogic.gdx.input.GestureDetector.GestureListener;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton.TextButtonStyle;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Logger;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.Preferences;

public class MainMenuScreen extends ScreenAdapter implements GestureListener {

    private final Logger log = new Logger("MainMenuScreen", Logger.DEBUG);
    private final MyGame game;
    private final Batch batch;
    private final Camera camera;
    private Stage stage;
    private Skin skin;
    private BitmapFont font;
    private ShapeRenderer shapeRenderer;

    private float dayProgress = 0.50f;
    private final float daySpeed = 0.005f;
    private static final float ORB_SIZE = 200f;

    // Константы для привязки dayProgress к X-позиции
    private static final float PROGRESS_RANGE = 1.2f;
    private static final float START_PROGRESS_OFFSET = -0.1f;

    private Texture sunTexture;
    private Texture backgroundTexture;
    private Texture optionsBackgroundTexture;
    private Vector2 orbCenter = new Vector2();
    private boolean isDragging = false;

    // UI элементы
    private Table menuTable; // Это старое, скрытое меню
    private Table optionsTable;
    private float musicVolume = 0.5f;
    private Preferences preferences;

    private Label progressLabel;
    private Label timeLabel;

    // --- ПЕРЕМЕННЫЕ ДЛЯ МЕНЮ НА ДОЩЕЧКАХ ---
    private Texture signTexture;
    private Table signTable;

    private float signWidth;
    private float signHeight;

    // Переменные для анимации знака
    private float signX;
    private float signY;
    private float targetSignY;
    private final float ANIMATION_SPEED = 1000;

    // --- КОНСТАНТЫ АДАПТИВНОСТИ ---
    private static final float SIGN_LEFT_OFFSET_PERCENT = 0.05f;
    private static final float SIGN_WIDTH_PERCENT = 0.25f;
    private static final float SIGN_ASPECT_RATIO = 2.0f;
    private static final float SIGN_LIFT_AMOUNT = 100f;

    // --- КОНСТАНТЫ ДЛЯ ПОЗИЦИОНИРОВАНИЯ КНОПОК НА ЗНАКЕ (ОТНОСИТЕЛЬНЫЕ) ---
    private static final float BUTTON_PAD_TOP_RATIO = 0.36f;
    private static final float BUTTON_HEIGHT_1_RATIO = 0.083f;
    private static final float BUTTON_PAD_BOTTOM_1_RATIO = 0.041f;
    private static final float BUTTON_HEIGHT_2_RATIO = 0.2f;
    private static final float BUTTON_PAD_BOTTOM_2_RATIO = 0.125f;
    private static final float BUTTON_HEIGHT_3_RATIO = 0.008f;

    // Флаг для отслеживания видимости меню
    private boolean signMenuVisible = true;

    // *** НОВАЯ ПЕРЕМЕННАЯ: Для надписи "My Good World" ***
    private Label titleLabel;
    private static final float TITLE_TOP_PADDING_PERCENT = 0.1f; // Отступ сверху для заголовка
    private static final float TITLE_FONT_SCALE = 4.0f; // Размер шрифта заголовка

    public MainMenuScreen(MyGame game) {
        this.game = game;
        this.batch = new SpriteBatch();
        this.shapeRenderer = new ShapeRenderer();

        stage = new Stage(new ScreenViewport(), batch);
        camera = stage.getCamera();

        updateSignDimensionsAndPosition(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        signY = Gdx.graphics.getHeight() + signHeight;

        // Загружаем настройки
        preferences = Gdx.app.getPreferences("MyGoodWorldSettings");
        musicVolume = preferences.getFloat("musicVolume", 0.5f);

        loadAssets();

        signTable = new Table(skin);

        menuTable = createMainMenuUI();
        menuTable.setVisible(false);

        // *** ИЗМЕНЕНИЕ: Создаем Label для заголовка здесь ***
        titleLabel = new Label("My Good World", skin);
        titleLabel.setFontScale(TITLE_FONT_SCALE);
        stage.addActor(titleLabel); // Добавляем на сцену
        updateTitleLabelPosition(); // Устанавливаем начальную позицию

        stage.addActor(menuTable);
        stage.addActor(signTable);

        createOptionsPanel();

        updateOrbPositionFromDayProgress();
        updateTimeLabels();
    }

    private void loadAssets() {
        try {
            skin = new Skin(Gdx.files.internal("menuskin.json"));
        } catch (Exception e) {
            log.error("Skin file not found or corrupted. Using default. Error: " + e.getMessage());
            skin = new Skin();
            font = new BitmapFont();

            LabelStyle labelStyle = new LabelStyle();
            labelStyle.font = font;
            labelStyle.fontColor = Color.WHITE;
            skin.add("default", labelStyle);

            TextButtonStyle buttonStyle = new TextButtonStyle();
            buttonStyle.font = font;
            buttonStyle.fontColor = Color.WHITE;
            skin.add("default", buttonStyle);

            Slider.SliderStyle sliderStyle = new Slider.SliderStyle();

            Texture sliderBackgroundTex = createPlaceholderTexture(new Color(0.2f, 0.2f, 0.2f, 1f), 100, 10);
            Texture sliderKnobTex = createPlaceholderTexture(Color.WHITE, 20, 20);
            Texture sliderKnobBeforeTex = createPlaceholderTexture(new Color(0.4f, 0.7f, 1.0f, 1f), 100, 10);

            sliderStyle.background = new TextureRegionDrawable(sliderBackgroundTex);
            sliderStyle.knob = new TextureRegionDrawable(sliderKnobTex);
            sliderStyle.knobBefore = new TextureRegionDrawable(sliderKnobBeforeTex);

            skin.add("default-horizontal", sliderStyle);
        }

        try {
            sunTexture = new Texture(Gdx.files.internal("sun.png"));
            backgroundTexture = new Texture(Gdx.files.internal("menyskin.png"));
            optionsBackgroundTexture = new Texture(Gdx.files.internal("menyskin.png"));
            signTexture = new Texture(Gdx.files.internal("doshiki.PNG"));
        } catch (Exception e) {
            log.debug("Texture asset not found, using placeholders/color fill. Error: " + e.getMessage());
            if (sunTexture == null) sunTexture = createPlaceholderTexture(Color.YELLOW, 1, 1);
            if (signTexture == null) signTexture = createPlaceholderTexture(Color.BROWN, (int)signWidth, (int)signHeight);
            backgroundTexture = null;
            optionsBackgroundTexture = null;
        }
    }

    private Texture createPlaceholderTexture(Color color, int width, int height) {
        com.badlogic.gdx.graphics.Pixmap pixmap = new com.badlogic.gdx.graphics.Pixmap(width, height, com.badlogic.gdx.graphics.Pixmap.Format.RGBA8888);
        pixmap.setColor(color);
        pixmap.fill();
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }

    private void rebuildSignMenuUI() {
        signTable.clearChildren();

        float padTop = signHeight * BUTTON_PAD_TOP_RATIO;
        float height1 = signHeight * BUTTON_HEIGHT_1_RATIO;
        float padBottom1 = signHeight * BUTTON_PAD_BOTTOM_1_RATIO;
        float height2 = signHeight * BUTTON_HEIGHT_2_RATIO;
        float padBottom2 = signHeight * BUTTON_PAD_BOTTOM_2_RATIO;
        float height3 = signHeight * BUTTON_HEIGHT_3_RATIO;

        TextButton newGameButton = new TextButton("NEW GAME", skin);
        TextButton optionsButton = new TextButton("OPTIONS", skin);
        TextButton exitButton = new TextButton("EXIT", skin);

        // Увеличиваем размер шрифта для кнопок на досках
        newGameButton.getStyle().font.getData().setScale(3.0f);
        optionsButton.getStyle().font.getData().setScale(3.0f);
        exitButton.getStyle().font.getData().setScale(3.0f);

        if (skin.has("default", TextButton.TextButtonStyle.class)) {
            newGameButton.getStyle().up = null;
            optionsButton.getStyle().up = null;
            exitButton.getStyle().up = null;
        }

        signTable.add().height(padTop).row();

        signTable.add(newGameButton).height(height1).padBottom(padBottom1).width(signWidth * 0.9f).align(Align.center).row();

        signTable.add(optionsButton).height(height2).padBottom(padBottom2).width(signWidth * 0.9f).align(Align.center).row();

        signTable.add(exitButton).height(height3).width(signWidth * 0.9f).align(Align.center).row();

        newGameButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                game.setScreen(new GameScreen(game, "hostels.tmx", GameScreen.TransitionState.FADE_IN, "START", dayProgress));
            }
        });

        optionsButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                optionsTable.setVisible(true);
                signTable.setVisible(false);
                signMenuVisible = false;
                titleLabel.setVisible(false); // Скрываем заголовок при открытии опций
            }
        });

        exitButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                Gdx.app.exit();
            }
        });

        signTable.setVisible(signMenuVisible);
    }

    private Table createMainMenuUI() {
        // Это старое, скрытое меню. Его содержимое не отображается.
        Table table = new Table(skin);
        table.setFillParent(true);

        // Label titleLabel = new Label("My Good World", skin); // Эту надпись мы теперь делаем отдельной
        // titleLabel.setFontScale(2.0f);
        // table.add(titleLabel).padBottom(50).row();

        TextButton startGameButton = new TextButton("Start Game", skin);
        TextButton optionsButton = new TextButton("Options", skin);
        TextButton exitButton = new TextButton("Exit", skin);

        table.add(startGameButton).width(200).height(50).pad(10).row();
        table.add(optionsButton).width(200).height(50).pad(10).row();
        table.add(exitButton).width(200).height(50).pad(10).row();

        progressLabel = new Label("", skin);
        timeLabel = new Label("", skin);
        table.add(progressLabel).padTop(20).row();
        table.add(timeLabel).row();

        startGameButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                game.setScreen(new GameScreen(game, "hostels.tmx", GameScreen.TransitionState.FADE_IN, "START", dayProgress));
            }
        });

        optionsButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                optionsTable.setVisible(true);
                menuTable.setVisible(false);
            }
        });

        exitButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                Gdx.app.exit();
            }
        });

        return table;
    }

    private void createOptionsPanel() {
        optionsTable = new Table(skin);

        // Улучшенный размер и позиционирование
        optionsTable.setSize(Gdx.graphics.getWidth() * 0.65f, Gdx.graphics.getHeight() * 0.75f);
        optionsTable.setPosition(Gdx.graphics.getWidth() / 2f - optionsTable.getWidth() / 2f,
            Gdx.graphics.getHeight() / 2f - optionsTable.getHeight() / 2f);
        optionsTable.defaults().pad(15).align(com.badlogic.gdx.utils.Align.center);

        // Заголовок с большим отступом
        Label title = new Label("SETTINGS", skin);
        title.setFontScale(2.5f);
        title.setColor(1.0f, 0.95f, 0.8f, 1.0f); // Золотистый цвет для заголовка
        optionsTable.add(title).colspan(3).padTop(40).padBottom(40).row();

        // Язык
        Label langLabel = new Label("Language:", skin);
        langLabel.setFontScale(1.3f);
        langLabel.setColor(0.9f, 0.9f, 1.0f, 1.0f); // Светло-голубой цвет
        optionsTable.add(langLabel).colspan(3).padBottom(15).row();
        
        TextButton langRu = new TextButton("Russian", skin);
        TextButton langEn = new TextButton("English", skin);
        langRu.getStyle().font.getData().setScale(1.2f);
        langEn.getStyle().font.getData().setScale(1.2f);
        // Улучшаем стиль кнопок
        if (langRu.getStyle().up != null) {
            langRu.getStyle().up = null; // Убираем стандартный фон
        }
        if (langEn.getStyle().up != null) {
            langEn.getStyle().up = null;
        }
        optionsTable.add(langRu).width(180).height(55).pad(8);
        optionsTable.add(langEn).width(180).height(55).pad(8).row();

        // Громкость музыки
        Label volumeLabel = new Label("Music Volume:", skin);
        volumeLabel.setFontScale(1.3f);
        volumeLabel.setColor(0.9f, 0.9f, 1.0f, 1.0f); // Светло-голубой цвет
        optionsTable.add(volumeLabel).colspan(3).padTop(25).padBottom(15).row();
        
        Slider volumeSlider = new Slider(0f, 1f, 0.1f, false, skin, "default-horizontal");
        volumeSlider.setValue(musicVolume);
        volumeSlider.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                musicVolume = volumeSlider.getValue();
                // Сохраняем настройку
                preferences.putFloat("musicVolume", musicVolume);
                preferences.flush();
            }
        });
        optionsTable.add(volumeSlider).width(350).height(30).colspan(3).padBottom(25).row();

        // Кнопка закрытия с улучшенным стилем
        TextButton closeButton = new TextButton("BACK", skin);
        closeButton.getStyle().font.getData().setScale(1.4f);
        closeButton.getStyle().fontColor = new Color(1.0f, 0.9f, 0.7f, 1.0f); // Золотистый цвет текста
        if (closeButton.getStyle().up != null) {
            closeButton.getStyle().up = null; // Убираем стандартный фон
        }
        optionsTable.add(closeButton).width(220).height(65).padTop(40).colspan(3).row();

        closeButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                optionsTable.setVisible(false);
                signTable.setVisible(true);
                signMenuVisible = true;
                titleLabel.setVisible(true); // Показываем заголовок при закрытии опций
            }
        });

        stage.addActor(optionsTable);
        optionsTable.setVisible(false);
    }

    // ... (Методы updateDayCycle, updateOrbPositionFromDayProgress, updateDayProgressFromOrbPosition, updateTimeLabels, getBackgroundColor без изменений)

    /**
     * Получает текущую громкость музыки из настроек
     */
    public static float getMusicVolume() {
        Preferences prefs = Gdx.app.getPreferences("MyGoodWorldSettings");
        return prefs.getFloat("musicVolume", 0.5f);
    }

    private void updateDayCycle(float delta) {
        if (!isDragging) {
            dayProgress += daySpeed * delta;
            if (dayProgress >= 1.0f) {
                dayProgress -= 1.0f;
            }
            updateOrbPositionFromDayProgress();
        }
        updateTimeLabels();
    }

    private void updateOrbPositionFromDayProgress() {
        float screenWidth = Gdx.graphics.getWidth();
        float progressRatio = dayProgress * PROGRESS_RANGE;
        float normalizedX = progressRatio + START_PROGRESS_OFFSET;

        orbCenter.x = normalizedX * screenWidth;
        orbCenter.y = Gdx.graphics.getHeight() * 0.75f;
    }

    private void updateDayProgressFromOrbPosition() {
        float screenWidth = Gdx.graphics.getWidth();

        float progressRatio = (orbCenter.x / screenWidth) - START_PROGRESS_OFFSET;
        dayProgress = progressRatio / PROGRESS_RANGE;

        dayProgress = Math.max(0.0f, Math.min(1.0f, dayProgress));
    }

    private void updateTimeLabels() {
        int hour = (int) (dayProgress * 24);
        int minute = (int) ((dayProgress * 24 - hour) * 60);
        String timeString = String.format("%02d:%02d", hour, minute);

        if (progressLabel != null && timeLabel != null) {
            progressLabel.setText("Progress: " + String.format("%.2f", dayProgress));
            timeLabel.setText("Time: " + timeString);
        }
    }

    private Color getBackgroundColor() {
        Color nightColor = new Color(0.05f, 0.05f, 0.2f, 1f);
        Color duskDawnColor = new Color(0.2f, 0.4f, 0.6f, 1f);
        Color dayColor = new Color(0.6f, 0.8f, 1.0f, 1f);

        Color targetColor;
        float p = dayProgress;

        Interpolation smooth = Interpolation.smooth;

        if (p <= 0.25f) { // Ночь (0.0) -> Рассвет (0.25)
            float progressLocal = p * 4.0f;
            targetColor = nightColor.cpy().lerp(duskDawnColor, smooth.apply(progressLocal));
        } else if (p <= 0.5f) { // Рассвет (0.25) -> День (0.5)
            float progressLocal = (p - 0.25f) * 4.0f;
            targetColor = duskDawnColor.cpy().lerp(dayColor, smooth.apply(progressLocal));
        } else if (p <= 0.75f) { // День (0.5) -> Закат (0.75)
            float progressLocal = (p - 0.5f) * 4.0f;
            targetColor = dayColor.cpy().lerp(duskDawnColor, smooth.apply(1.0f - progressLocal));
        } else { // Закат (0.75) -> Ночь (1.0)
            float progressLocal = (p - 0.75f) * 4.0f;
            targetColor = duskDawnColor.cpy().lerp(nightColor, smooth.apply(progressLocal));
        }

        return targetColor;
    }


    private void updateSignDimensionsAndPosition(float screenWidth, float screenHeight) {
        signWidth = screenWidth * SIGN_WIDTH_PERCENT;
        signHeight = signWidth * SIGN_ASPECT_RATIO;

        signX = screenWidth * SIGN_LEFT_OFFSET_PERCENT;
        targetSignY = screenHeight / 2f - signHeight / 2f + SIGN_LIFT_AMOUNT;
    }

    private void updateSignAnimation(float delta) {
        if (signTable.isVisible() && signY > targetSignY) {
            signY -= ANIMATION_SPEED * delta;
            if (signY < targetSignY) {
                signY = targetSignY;
            }
        }
        signTable.setBounds(signX, signY, signWidth, signHeight);
    }

    // *** НОВЫЙ МЕТОД: Обновляет позицию заголовка "My Good World" ***
    private void updateTitleLabelPosition() {
        if (titleLabel != null) {
            titleLabel.pack(); // Обновляем размеры Label на основе текста и шрифта
            // По центру по горизонтали, отступ сверху по вертикали
            titleLabel.setPosition(
                Gdx.graphics.getWidth() / 2f - titleLabel.getWidth() / 2f,
                Gdx.graphics.getHeight() - titleLabel.getHeight() - (Gdx.graphics.getHeight() * TITLE_TOP_PADDING_PERCENT)
            );
        }
    }


    @Override
    public void show() {
        InputMultiplexer multiplexer = new InputMultiplexer();
        multiplexer.addProcessor(new GestureDetector(this));
        multiplexer.addProcessor(stage);
        Gdx.input.setInputProcessor(multiplexer);

        rebuildSignMenuUI();
        updateTitleLabelPosition(); // Убедимся, что заголовок правильно позиционирован при показе
        titleLabel.setVisible(signMenuVisible); // Установим видимость при показе
    }

    @Override
    public void render(float delta) {
        updateSignAnimation(delta);

        if (!optionsTable.isVisible()) {
            updateDayCycle(delta);
        }
        stage.act(delta);

        Color bgColor = getBackgroundColor();

        Gdx.gl.glClearColor(bgColor.r, bgColor.g, bgColor.b, bgColor.a);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        batch.begin();

        batch.draw(
            sunTexture,
            orbCenter.x - ORB_SIZE / 2,
            orbCenter.y - ORB_SIZE / 2,
            ORB_SIZE,
            ORB_SIZE
        );

        if (backgroundTexture != null) {
            batch.setColor(bgColor);
            batch.draw(backgroundTexture, 0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            batch.setColor(Color.WHITE);
        }

        if (signTable.isVisible() && signTexture != null) {
            batch.draw(
                signTexture,
                signX,
                signY,
                signWidth,
                signHeight
            );
        }

        // Рендер красивого окна Options с фоном и рамкой
        if (optionsTable.isVisible()) {
            float optionsX = optionsTable.getX();
            float optionsY = optionsTable.getY();
            float optionsWidth = optionsTable.getWidth();
            float optionsHeight = optionsTable.getHeight();
            
            // Устанавливаем матрицу проекции для ShapeRenderer (координаты экрана)
            shapeRenderer.setProjectionMatrix(camera.combined);
            
            // Затемнение фона за окном
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
            shapeRenderer.setColor(0, 0, 0, 0.6f);
            shapeRenderer.rect(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            shapeRenderer.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
            
            // Основной фон окна (темный с прозрачностью и градиентом)
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
            // Верхняя часть (немного светлее)
            shapeRenderer.setColor(0.18f, 0.18f, 0.25f, 0.95f);
            shapeRenderer.rect(optionsX, optionsY + optionsHeight * 0.5f, optionsWidth, optionsHeight * 0.5f);
            // Нижняя часть (темнее)
            shapeRenderer.setColor(0.12f, 0.12f, 0.18f, 0.95f);
            shapeRenderer.rect(optionsX, optionsY, optionsWidth, optionsHeight * 0.5f);
            shapeRenderer.end();
            
            // Декоративная полоса сверху
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
            shapeRenderer.setColor(0.4f, 0.5f, 0.7f, 0.8f);
            shapeRenderer.rect(optionsX + 10, optionsY + optionsHeight - 50, optionsWidth - 20, 3);
            shapeRenderer.end();
            
            // Внешняя рамка (светлая)
            shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
            Gdx.gl.glLineWidth(3.0f);
            shapeRenderer.setColor(0.6f, 0.6f, 0.8f, 1.0f);
            shapeRenderer.rect(optionsX, optionsY, optionsWidth, optionsHeight);
            shapeRenderer.end();
            
            // Внутренняя рамка (более яркая)
            shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
            Gdx.gl.glLineWidth(2.0f);
            shapeRenderer.setColor(0.4f, 0.5f, 0.7f, 1.0f);
            shapeRenderer.rect(optionsX + 2, optionsY + 2, optionsWidth - 4, optionsHeight - 4);
            shapeRenderer.end();
            Gdx.gl.glLineWidth(1.0f);
            
            // Декоративные углы
            float cornerSize = 20f;
            shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
            Gdx.gl.glLineWidth(2.0f);
            shapeRenderer.setColor(0.7f, 0.7f, 0.9f, 1.0f);
            // Левый верхний угол
            shapeRenderer.line(optionsX + 5, optionsY + optionsHeight - 5, optionsX + 5, optionsY + optionsHeight - cornerSize);
            shapeRenderer.line(optionsX + 5, optionsY + optionsHeight - 5, optionsX + cornerSize, optionsY + optionsHeight - 5);
            // Правый верхний угол
            shapeRenderer.line(optionsX + optionsWidth - 5, optionsY + optionsHeight - 5, optionsX + optionsWidth - 5, optionsY + optionsHeight - cornerSize);
            shapeRenderer.line(optionsX + optionsWidth - 5, optionsY + optionsHeight - 5, optionsX + optionsWidth - cornerSize, optionsY + optionsHeight - 5);
            // Левый нижний угол
            shapeRenderer.line(optionsX + 5, optionsY + 5, optionsX + 5, optionsY + cornerSize);
            shapeRenderer.line(optionsX + 5, optionsY + 5, optionsX + cornerSize, optionsY + 5);
            // Правый нижний угол
            shapeRenderer.line(optionsX + optionsWidth - 5, optionsY + 5, optionsX + optionsWidth - 5, optionsY + cornerSize);
            shapeRenderer.line(optionsX + optionsWidth - 5, optionsY + 5, optionsX + optionsWidth - cornerSize, optionsY + 5);
            shapeRenderer.end();
            Gdx.gl.glLineWidth(1.0f);
            
            // Фоновая текстура (если есть) - рисуем в уже открытом batch
            if (optionsBackgroundTexture != null) {
                batch.setColor(1.0f, 1.0f, 1.0f, 0.3f); // Полупрозрачная текстура
                batch.draw(optionsBackgroundTexture, optionsX + 10, optionsY + 10,
                    optionsWidth - 20, optionsHeight - 20);
                batch.setColor(Color.WHITE);
            }
        }

        batch.end();

        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
        updateOrbPositionFromDayProgress();

        optionsTable.setSize(width * 0.6f, height * 0.7f);
        optionsTable.setPosition(width / 2f - optionsTable.getWidth() / 2f,
            height / 2f - optionsTable.getHeight() / 2f);

        float oldSignY = signY;
        updateSignDimensionsAndPosition(width, height);

        rebuildSignMenuUI();
        updateTitleLabelPosition(); // Обновляем позицию заголовка при ресайзе

        if (oldSignY == Gdx.graphics.getHeight() / 2f - signHeight / 2f + SIGN_LIFT_AMOUNT) {
            signY = targetSignY;
        } else if (oldSignY > targetSignY) {
            signY = Math.max(signY, targetSignY);
        }
    }

    @Override
    public void dispose() {
        if (stage != null) stage.dispose();
        if (batch != null) batch.dispose();
        if (skin != null) {
            if (skin.has("default-horizontal", Slider.SliderStyle.class)) {
                Slider.SliderStyle style = skin.get("default-horizontal", Slider.SliderStyle.class);
                if (style.background instanceof TextureRegionDrawable) ((TextureRegionDrawable) style.background).getRegion().getTexture().dispose();
                if (style.knob instanceof TextureRegionDrawable) ((TextureRegionDrawable) style.knob).getRegion().getTexture().dispose();
                if (style.knobBefore instanceof TextureRegionDrawable) ((TextureRegionDrawable) style.knobBefore).getRegion().getTexture().dispose();
            }
            if (font != null) font.dispose();
            skin.dispose();
        }
        if (sunTexture != null) sunTexture.dispose();
        if (backgroundTexture != null) backgroundTexture.dispose();
        if (optionsBackgroundTexture != null) optionsBackgroundTexture.dispose();
        if (signTexture != null) signTexture.dispose();
        if (shapeRenderer != null) shapeRenderer.dispose();
    }

    // --- Методы GestureListener ---
    @Override public boolean touchDown(float x, float y, int pointer, int button) {
        if (optionsTable.isVisible() || signY != targetSignY) return false;

        Vector2 stageCoords = stage.screenToStageCoordinates(new Vector2(x, y));
        float distSq = stageCoords.dst2(orbCenter);
        if (distSq <= (ORB_SIZE / 2) * (ORB_SIZE / 2)) {
            isDragging = true;
            return true;
        }
        return false;
    }

    @Override public boolean pan(float x, float y, float deltaX, float deltaY) {
        if (isDragging) {
            orbCenter.add(deltaX, -deltaY);

            updateDayProgressFromOrbPosition();
            updateTimeLabels();
            return true;
        }
        return false;
    }

    @Override public boolean panStop(float x, float y, int pointer, int button) {
        if (isDragging) {
            isDragging = false;
            updateDayProgressFromOrbPosition();
            updateOrbPositionFromDayProgress();
            updateTimeLabels();
            return true;
        }
        return false;
    }

    @Override public boolean tap(float x, float y, int count, int button) { return false; }
    @Override public boolean longPress(float x, float y) { return false; }
    @Override public boolean fling(float velocityX, float velocityY, int button) { return false; }
    @Override public boolean zoom(float initialDistance, float distance) { return false; }
    @Override public boolean pinch(Vector2 initialPointer1, Vector2 initialPointer2, Vector2 pointer1, Vector2 pointer2) { return false; }
    @Override public void pinchStop() { }
}
