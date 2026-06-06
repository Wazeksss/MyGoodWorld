package mygoodworld.com;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

public class MyGame extends Game {
    // Добавление AssetManager
    public AssetManager manager;
    public SpriteBatch batch;

    @Override
    public void create () {
        batch = new SpriteBatch();
        // Инициализация AssetManager
        manager = new AssetManager();
        Gdx.app.log("MyGame", "AssetManager инициализирован.");

        // Установка первого экрана
        setScreen(new MainMenuScreen(this));
    }

    @Override
    public void render () {
        super.render();
    }

    @Override
    public void dispose () {
        batch.dispose();
        // Обязательно освобождаем AssetManager
        manager.dispose();
        Gdx.app.log("MyGame", "AssetManager освобожден.");
    }
}
