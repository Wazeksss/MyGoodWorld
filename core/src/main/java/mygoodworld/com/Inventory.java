package mygoodworld.com;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.Array;

import mygoodworld.com.Item.ItemType;

public class Inventory {
    // Слоты для экипировки
    private Item helmet;
    private Item sword;
    private Item backpack;

    // Слот для хранения предметов
    private Array<Item> storage;

    // Константы размеров хранилища
    private static final int BASE_SLOTS = 5;
    private static final int TIER2_SLOTS = 10;
    private static final int TIER3_SLOTS = 20;

    // Уровень рюкзака
    // 1: открыты BASE_SLOTS (5)
    // 2: открыты BASE_SLOTS + TIER2_SLOTS (15)
    // 3: открыты BASE_SLOTS + TIER2_SLOTS + TIER3_SLOTS (35)
    private int backpackLevel = 1;

    public Inventory() {
        // Инициализация массива максимальным размером
        storage = new Array<>(BASE_SLOTS + TIER2_SLOTS + TIER3_SLOTS);
        storage.setSize(BASE_SLOTS + TIER2_SLOTS + TIER3_SLOTS);

        // Тестовые предметы для демонстрации
        storage.set(0, new Item(101, "Small Potion", ItemType.CONSUMABLE));
        storage.set(1, new Item(102, "Iron Ore", ItemType.MATERIAL));

        // Заполняем остальные слоты null
        for (int i = 0; i < storage.size; i++) {
            if (storage.get(i) == null) {
                storage.set(i, null);
            }
        }

        // Тестовая экипировка
        this.sword = new Item(201, "Iron Sword", ItemType.SWORD);
    }

    /**
     * Возвращает общее количество слотов, доступных в хранилище (независимо от блокировки).
     */
    public int getMaxSlots() {
        return BASE_SLOTS + TIER2_SLOTS + TIER3_SLOTS;
    }

    /**
     * Возвращает количество разблокированных слотов на основе уровня рюкзака.
     */
    public int getUnlockedSlots() {
        if (backpackLevel >= 3) {
            return BASE_SLOTS + TIER2_SLOTS + TIER3_SLOTS; // 35
        } else if (backpackLevel >= 2) {
            return BASE_SLOTS + TIER2_SLOTS; // 15
        } else {
            return BASE_SLOTS; // 5
        }
    }

    /**
     * Разблокирует следующий уровень хранилища.
     */
    public void unlockNextTier() {
        if (backpackLevel < 3) {
            backpackLevel++;
            Gdx.app.log("Inventory", "Backpack level increased to: " + backpackLevel);
        }
    }

    public int getBackpackLevel() {
        return backpackLevel;
    }

    public Item getEquipment(ItemType type) {
        switch (type) {
            case HELMET: return helmet;
            case SWORD: return sword;
            case BACKPACK: return backpack;
            default: return null;
        }
    }

    public Array<Item> getStorage() {
        return storage;
    }

    public int getBaseSlots() {
        return BASE_SLOTS;
    }
}
