package mygoodworld.com;

/**
 * Singleton для сохранения состояния игрока между картами
 */
public class PlayerState {
    private static PlayerState instance;
    
    // Состояние игрока
    private float currentHealth = 1000f;
    private float maxHealth = 1000f;
    private int playerLevel = 1;
    private float currentExp = 0f;
    private float nextLevelExp = 10f;
    private int totalCoins = 0;
    
    private PlayerState() {
        // Приватный конструктор для singleton
    }
    
    public static PlayerState getInstance() {
        if (instance == null) {
            instance = new PlayerState();
        }
        return instance;
    }
    
    // Getters
    public float getCurrentHealth() { return currentHealth; }
    public float getMaxHealth() { return maxHealth; }
    public int getPlayerLevel() { return playerLevel; }
    public float getCurrentExp() { return currentExp; }
    public float getNextLevelExp() { return nextLevelExp; }
    public int getTotalCoins() { return totalCoins; }
    
    // Setters
    public void setCurrentHealth(float health) { 
        this.currentHealth = Math.max(0, Math.min(maxHealth, health)); 
    }
    public void setMaxHealth(float health) { 
        this.maxHealth = health;
        // Убеждаемся, что текущее здоровье не превышает максимальное
        if (currentHealth > maxHealth) {
            currentHealth = maxHealth;
        }
    }
    public void setPlayerLevel(int level) { this.playerLevel = level; }
    public void setCurrentExp(float exp) { this.currentExp = exp; }
    public void setNextLevelExp(float exp) { this.nextLevelExp = exp; }
    public void setTotalCoins(int coins) { this.totalCoins = coins; }
    
    // Методы для изменения значений
    public void addExp(float exp) {
        currentExp += exp;
    }
    
    public void addCoins(int coins) {
        totalCoins += coins;
    }
    
    public void takeDamage(float damage) {
        currentHealth = Math.max(0, currentHealth - damage);
    }
    
    public void heal(float amount) {
        currentHealth = Math.min(maxHealth, currentHealth + amount);
    }
    
    // Сброс состояния (для новой игры)
    public void reset() {
        currentHealth = 1000f;
        maxHealth = 1000f;
        playerLevel = 1;
        currentExp = 0f;
        nextLevelExp = 10f;
        totalCoins = 0;
    }
}





