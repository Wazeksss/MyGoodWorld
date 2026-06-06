package mygoodworld.com;

public class Item {
    public enum ItemType {
        HELMET, SWORD, BACKPACK, CONSUMABLE, MATERIAL, MISC
    }

    private String name;
    private ItemType type;
    private int id;
    // В реальной игре здесь были бы свойства (атака, защита, вес и т.д.)

    public Item(int id, String name, ItemType type) {
        this.id = id;
        this.name = name;
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public ItemType getType() {
        return type;
    }

    public int getId() {
        return id;
    }
}
